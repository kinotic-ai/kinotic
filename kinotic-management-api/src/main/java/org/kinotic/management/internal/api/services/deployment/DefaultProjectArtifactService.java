package org.kinotic.management.internal.api.services.deployment;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.services.ObjectLockService;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.core.api.utils.ZoneUtil;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.management.api.model.deployment.MicroserviceArtifact;
import org.kinotic.management.api.model.deployment.ProjectArtifacts;
import org.kinotic.management.api.model.deployment.ProjectDependencies;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.deployment.UiArtifact;
import org.kinotic.management.api.repositories.ProjectDependenciesRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.deployment.ProjectArtifactService;
import org.kinotic.management.api.services.vulnerability.VulnerabilityScanner;
import org.springframework.stereotype.Component;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultProjectArtifactService implements ProjectArtifactService {

    // The reason becomes the deployment's failure message, shown at the top of the portal's project pages
    private static final int MAX_FAILURE_REASON_LENGTH = 4_000;

    // IPv4 address or CIDR, the form the vm-manager's EgressPolicyManager turns into a rule
    private static final Pattern ADDRESS_OR_CIDR = Pattern.compile("^((\\d{1,3})\\.){3}(\\d{1,3})(/([0-9]|[12][0-9]|3[0-2]))?$");

    // A hostname as RFC 1123 has it, with at least two labels and the last one holding a letter,
    // the form the vm-manager's EgressPolicyManager pins through the node's resolver
    private static final Pattern HOSTNAME = Pattern.compile(
            "^(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+(?=[a-z0-9-]*[a-z])[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?$",
            Pattern.CASE_INSENSITIVE);

    // Every hostname new to a node restarts its resolver for every VM on it, so a project may declare
    // only a handful
    private static final int MAX_ALLOWED_HOSTS = 32;

    // Suffixes reserved for names that only resolve inside a network (RFC 6761, RFC 6762, ICANN's .internal)
    private static final List<String> INTERNAL_NAME_SUFFIXES = List.of(".localhost", ".local", ".internal");

    // Every IPv4 range that is not the public internet (RFC 6890's special-purpose registry), and
    // Azure's WireServer, a public address where a host hands out its own identity
    private static final List<String> NON_PUBLIC_RANGES = List.of(
            "0.0.0.0/8", "10.0.0.0/8", "100.64.0.0/10", "127.0.0.0/8", "169.254.0.0/16", "172.16.0.0/12",
            "192.0.0.0/24", "192.0.2.0/24", "192.88.99.0/24", "192.168.0.0/16", "198.18.0.0/15",
            "198.51.100.0/24", "203.0.113.0/24", "224.0.0.0/3", "168.63.129.16/32");

    private final ObjectLockService locks;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final ProjectDependenciesRepository projectDependenciesRepository;
    private final WorkloadRepository workloadRepository;
    private final VulnerabilityScanner vulnerabilityScanner;
    private final SecurityContext securityContext;

    @Override
    public Future<Void> recordArtifacts(String projectId, ProjectArtifacts artifacts) {
        Validate.notBlank(projectId, "projectId is required");
        Validate.notNull(artifacts, "artifacts is required");
        Validate.notBlank(artifacts.commitSha(), "artifacts.commitSha is required");
        validate(artifacts);
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        // the SBOM lists the dependencies it was generated from, so a report of other dependencies
        // marks it outdated and the deployment generates it again; the tree and its alerts stay until
        // the next SBOM replaces them, which keeps their acknowledgements
        return oneAtATime(projectId, participant.getOrganizationId(),
                          () -> loadOwned(projectId, participant)
                                  .compose(deployment -> {
                                      boolean sameDependencies = deployment.getArtifacts() != null
                                              && Objects.equals(deployment.getArtifacts().dependencyHash(), artifacts.dependencyHash());
                                      return projectDeploymentRepository.recordArtifacts(projectId, participant.getOrganizationId(), artifacts,
                                                                                         sameDependencies && deployment.isSbomGenerated());
                                  }));
    }

    @Override
    public Future<Void> recordSbom(String projectId, String dependencyHash, ProjectDependencies dependencies) {
        Validate.notBlank(projectId, "projectId is required");
        Validate.notBlank(dependencyHash, "dependencyHash is required");
        Validate.notNull(dependencies, "dependencies is required");
        validate(dependencies);
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        String organizationId = participant.getOrganizationId();
        return oneAtATime(projectId, organizationId,
                          () -> loadOwned(projectId, participant)
                                  .compose(deployment -> {
                                      // the SBOM is recorded as the one of the dependencies the artifacts list, so it
                                      // must have been generated from those
                                      Validate.isTrue(deployment.getArtifacts() != null && dependencyHash.equals(deployment.getArtifacts().dependencyHash()),
                                                      "Dependency hash %s is not the one the sync workload of project %s last reported", dependencyHash, projectId);
                                      dependencies.setId(projectId)
                                                  .setOrganizationId(organizationId)
                                                  .setApplicationId(deployment.getApplicationId())
                                                  .setDependencyHash(dependencyHash);
                                      // visible before the scan, so an advisory scan running alongside it finds the tree
                                      return projectDependenciesRepository.saveSync(dependencies, organizationId);
                                  })
                                  .compose(saved -> projectDeploymentRepository.recordSbomGenerated(projectId, organizationId)))
                .compose(recorded -> scanProject(dependencies));
    }

    @Override
    public Future<Void> recordWorkloadFailure(String projectId, String workloadId, String reason) {
        Validate.notBlank(projectId, "projectId is required");
        Validate.notBlank(workloadId, "workloadId is required");
        Validate.notBlank(reason, "reason is required");
        Validate.isTrue(reason.length() <= MAX_FAILURE_REASON_LENGTH,
                        "reason must be at most %d characters", MAX_FAILURE_REASON_LENGTH);
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        return loadOwned(projectId, participant)
                .compose(deployment -> {
                    // a participant carries an organization and no project, so the deployment's own sync machine is
                    // what ties the caller to this project
                    Validate.isTrue(participant.getId().equals(deployment.getSyncMachineIdentityId()),
                                    "Participant %s is not the sync machine of project %s", participant.getId(), projectId);
                    Validate.isTrue(workloadId.equals(deployment.getSyncWorkloadId())
                                            || workloadId.equals(deployment.getSbomWorkloadId()),
                                    "Workload %s is not a sync or SBOM workload of the most recent deployment of project %s",
                                    workloadId, projectId);
                    return workloadRepository.recordFailureReason(workloadId, reason);
                });
    }

    // Runs the recording of a report while this node holds the project's lock, so the
    // artifacts a sync reports and the SBOM of those artifacts are recorded one after another: an
    // SBOM stored while other artifacts are being recorded would be marked as listing dependencies
    // it does not
    private <T> Future<T> oneAtATime(String projectId, String organizationId, Supplier<Future<T>> recording) {
        return locks.exclusively(AuthzGraphUtil.authzObject(organizationId, new Resource(ProjectService.RESOURCE_TYPE, projectId)), recording);
    }

    // The SBOM stands once stored; alerts a failed scan leaves behind are corrected by the next scan
    // of every project
    private Future<Void> scanProject(ProjectDependencies dependencies) {
        return vulnerabilityScanner.scanProject(dependencies)
                                   .recover(error -> {
                                       log.error("Could not scan the SBOM of project {} for vulnerabilities", dependencies.getId(), error);
                                       return Future.succeededFuture();
                                   });
    }

    /** Loads the deployment of a project of the participant's organization; another organization's is indistinguishable from none. */
    private Future<ProjectDeployment> loadOwned(String projectId, OrganizationParticipant participant) {
        return projectDeploymentRepository.findById(projectId, participant.getOrganizationId())
                .map(deployment -> DomainUtil.requireOwned(deployment, participant.getOrganizationId(), "Project deployment not found."));
    }

    // A name becomes a workload name and a hostname label, a UI's name joined with "--" into its
    // site's label, and two artifacts of one kind with one name would deploy as one, so a report
    // breaking any of these rules is refused whatever the workload found
    private static void validate(ProjectArtifacts artifacts) {
        Validate.notNull(artifacts.microservices(), "artifacts.microservices is required");
        Validate.notNull(artifacts.uis(), "artifacts.uis is required");
        Set<String> names = new HashSet<>();
        for (MicroserviceArtifact microservice : artifacts.microservices()) {
            requireArtifact(microservice.name(), microservice.dir(), names);
            Validate.notBlank(microservice.entry(), "Microservice %s has no entry", microservice.name());
            Validate.isTrue(microservice.allowedHosts().size() <= MAX_ALLOWED_HOSTS,
                            "Microservice %s declares %d allowed hosts, more than the %d a project may declare",
                            microservice.name(), microservice.allowedHosts().size(), MAX_ALLOWED_HOSTS);
            for (String host : microservice.allowedHosts()) {
                requirePublicDestination(microservice.name(), host);
            }
        }
        names.clear();
        for (UiArtifact ui : artifacts.uis()) {
            DomainUtil.validateUiName(ui.name());
            requireArtifact(ui.name(), ui.dir(), names);
        }
    }

    // A project's own config chooses what it declares, so a destination is refused unless it is on the
    // public internet: the node, its network and every other workload on it stay out of reach. A
    // CIDR is refused when any part of it is not public, which refuses 0.0.0.0/0 as well.
    private static void requirePublicDestination(String microservice, String host) {
        Validate.notBlank(host, "Microservice %s declares a blank allowed host", microservice);
        String refusal = null;
        if (ADDRESS_OR_CIDR.matcher(host).matches()) {
            long[] range = rangeOf(host);
            if (range == null) {
                refusal = "is not an IPv4 address or CIDR";
            } else {
                refusal = NON_PUBLIC_RANGES.stream()
                                           .filter(nonPublic -> {
                                               long[] other = rangeOf(nonPublic);
                                               return range[0] <= other[1] && other[0] <= range[1];
                                           })
                                           .findFirst()
                                           .map(nonPublic -> "covers " + nonPublic + ", which is not on the public internet")
                                           .orElse(null);
            }
        } else if (HOSTNAME.matcher(host).matches()) {
            String lower = host.toLowerCase(Locale.ROOT);
            if (INTERNAL_NAME_SUFFIXES.stream().anyMatch(lower::endsWith)) {
                refusal = "is a name that only resolves inside a network";
            }
        } else {
            refusal = "is neither a hostname with a domain nor an IPv4 address or CIDR";
        }
        Validate.isTrue(refusal == null, "Microservice %s declares the allowed host '%s', which %s", microservice, host, refusal);
    }

    // The first and last address of an IPv4 address or CIDR as unsigned values, or null when an
    // octet is out of range or has a leading zero: iptables reads 012 as octal 10, so 012.1.2.3
    // would pass as 12.1.2.3 here and open 10.1.2.3 on the node
    private static long[] rangeOf(String addressOrCidr) {
        int slash = addressOrCidr.indexOf('/');
        String address = slash < 0 ? addressOrCidr : addressOrCidr.substring(0, slash);
        int prefix = slash < 0 ? 32 : Integer.parseInt(addressOrCidr.substring(slash + 1));
        long value = 0;
        boolean valid = true;
        for (String octet : address.split("\\.")) {
            int parsed = Integer.parseInt(octet);
            valid &= parsed <= 255 && (octet.length() == 1 || octet.charAt(0) != '0');
            value = (value << 8) | parsed;
        }
        long size = 1L << (32 - prefix);
        long first = value & ~(size - 1) & 0xFFFFFFFFL;
        return valid ? new long[]{first, first + size - 1} : null;
    }

    private static void requireArtifact(String name, String dir, Set<String> namesOfKind) {
        ZoneUtil.validateLabel(name);
        Validate.notBlank(dir, "Artifact %s has no directory", name);
        Validate.isTrue(namesOfKind.add(name), "Two artifacts of one kind share the name '%s'", name);
    }

    // Readers resolve every position through packages, and look a package up by its URL, so a tree
    // whose positions run past its packages or that lists a package twice is refused
    private static void validate(ProjectDependencies dependencies) {
        List<String> packages = dependencies.getPackages();
        Validate.notNull(packages, "dependencies.packages is required");
        Validate.noNullElements(packages, "dependencies.packages holds null at position %d");
        for (String purl : packages) {
            Validate.isTrue(isVersionedPackageUrl(purl), "dependencies.packages holds %s, which is not a package URL with a version", purl);
        }
        Validate.isTrue(new HashSet<>(packages).size() == packages.size(), "dependencies.packages lists a package twice");
        int count = packages.size();
        requirePositions(dependencies.getDirect(), count, "direct");
        requirePositions(dependencies.getDevelopment(), count, "development");
        requirePositions(dependencies.getOptional(), count, "optional");
        Validate.notNull(dependencies.getEdges(), "dependencies.edges is required");
        for (int[] edge : dependencies.getEdges()) {
            Validate.isTrue(edge != null && edge.length == 2 && isPosition(edge[0], count) && isPosition(edge[1], count),
                            "dependencies.edges holds an edge that is not two positions in packages");
        }
    }

    // Every scan of every organization decodes the versions the trees list, so one that does not
    // decode would fail them all; the advisories spell a scope's @ encoded, so the one literal @
    // starts the version
    private static boolean isVersionedPackageUrl(String purl) {
        int lastSlash = purl.lastIndexOf('/');
        int at = purl.indexOf('@');
        boolean ret = purl.startsWith("pkg:") && lastSlash > 0 && at > lastSlash && at == purl.lastIndexOf('@')
                && at + 1 < purl.length() && "?#".indexOf(purl.charAt(at + 1)) < 0;
        if (ret) {
            try {
                URLDecoder.decode(purl, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                ret = false;
            }
        }
        return ret;
    }

    private static void requirePositions(List<Integer> positions, int count, String name) {
        Validate.notNull(positions, "dependencies.%s is required", name);
        for (Integer position : positions) {
            Validate.isTrue(position != null && isPosition(position, count), "dependencies.%s holds %s, which is not a position in packages", name, position);
        }
    }

    private static boolean isPosition(int position, int count) {
        return position >= 0 && position < count;
    }

}
