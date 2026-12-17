package org.kinotic.system.internal.api.services.deployment;

import lombok.RequiredArgsConstructor;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.utils.HostLabelUtil;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.model.security.identity.MachineProvisionResult;
import org.kinotic.management.api.model.deployment.MicroserviceDeployment;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.ProjectRepoToken;
import org.kinotic.management.api.model.workload.VolumeMount;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadType;
import org.kinotic.system.api.config.DeploymentProperties;
import org.kinotic.system.api.config.KinoticSystemApiProperties;
import org.kinotic.system.api.config.ServerAddressProperties;
import org.kinotic.management.api.model.deployment.DeployTarget;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Builds the workloads a project runs on its node: the foreground sync and SBOM workloads of a
 * deployment run, which connect to the management server, and the long-lived runtime workload of one
 * microservice, which connects to the app server, each sized by {@link ProjectWorkloadSizes}; and the
 * secrets each start of them is issued. Each connects as the machine whose credentials its start is
 * issued.
 */
@Component
@RequiredArgsConstructor
public class ProjectWorkloadFactory {

    private final KinoticSystemApiProperties properties;
    private final KinoticDomainProperties domainProperties;

    /**
     * The sync workload of a deployment run: fetches the commit into the checkout mounted at
     * {@code /workspace}, synchronizes the project and builds its UIs.
     */
    public Workload sync(Project project,
                         DeployTarget target,
                         String cloneUrl,
                         String commitSha) {
        DeploymentProperties deployment = deployment();
        Workload workload = new Workload("project-sync-" + project.getId(), deployment.getWorkloadRunnerImage());
        workload.setId(target.syncWorkloadId());
        workload.setType(WorkloadType.PROJECT_SYNC);
        workload.setDescription("Checkout and entity sync for project " + project.getId());
        workload.getState().setParent(new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, project.getOrganizationId(), project.getId()));
        workload.setNodeId(target.nodeId());
        workload.setOrganizationId(project.getOrganizationId());
        workload.setApplicationId(project.getApplicationId());
        workload.setDetached(false);
        workload.setCpus(ProjectWorkloadSizes.SYNC_CPUS);
        workload.setMemoryMb(ProjectWorkloadSizes.SYNC_MEMORY_MB);
        workload.setDiskSizeMb(ProjectWorkloadSizes.SYNC_DISK_SIZE_MB);
        workload.setEntrypoint(List.of("bun", "src/sync.ts"));
        workload.getEnvironment().put("GIT_CLONE_URL", cloneUrl);
        workload.getEnvironment().put("GIT_REF", commitSha);
        workload.getEnvironment().put("KINOTIC_PROJECT_ID", project.getId());
        // names the workload in the failure it reports
        workload.getEnvironment().put("KINOTIC_WORKLOAD_ID", workload.getId());
        // The UIs are built against the address a browser reaches their application on, which the
        // address the workload itself dials is not
        workload.getEnvironment().put("KINOTIC_UI_SERVER_URL",
                                      HostLabelUtil.apiUrl(project.applicationKey(), domainProperties.getDomain().getAppApiBaseUrl()));
        putKinoticConnection(workload, deployment.getManagementServer());
        workload.getVolumeMounts().add(new VolumeMount().setHostPath(target.hostDir())
                                                        .setGuestPath("/workspace")
                                                        .setSizeLimitMb(ProjectWorkloadSizes.SYNC_MOUNT_LIMIT_MB));
        // The repository is fetched from its clone URL's host, github.com or a demonstration server's Gitea
        List<String> syncHosts = new ArrayList<>(deployment.getSyncAllowedHosts());
        syncHosts.add(URI.create(cloneUrl).getHost());
        workload.getNetwork().setAllowedHosts(allowedHosts(syncHosts, deployment.getManagementServer()));
        return workload;
    }

    /**
     * The SBOM workload of a deployment run: reads the dependency tree of the lockfile in the
     * checkout mounted read-only at {@code /workspace} and records it as the project's sync machine.
     */
    public Workload sbom(Project project, DeployTarget target) {
        DeploymentProperties deployment = deployment();
        Workload workload = new Workload("project-sbom-" + project.getId(), deployment.getWorkloadRunnerImage());
        workload.setId(target.sbomWorkloadId());
        workload.setType(WorkloadType.PROJECT_SBOM);
        workload.setDescription("SBOM of project " + project.getId());
        workload.getState().setParent(new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, project.getOrganizationId(), project.getId()));
        workload.setNodeId(target.nodeId());
        workload.setOrganizationId(project.getOrganizationId());
        workload.setApplicationId(project.getApplicationId());
        workload.setDetached(false);
        workload.setCpus(ProjectWorkloadSizes.RUNTIME_CPUS);
        workload.setMemoryMb(ProjectWorkloadSizes.RUNTIME_MEMORY_MB);
        workload.setDiskSizeMb(ProjectWorkloadSizes.RUNTIME_DISK_SIZE_MB);
        workload.setEntrypoint(List.of("bun", "src/generate-sbom.ts"));
        workload.getEnvironment().put("KINOTIC_PROJECT_ID", project.getId());
        // names the workload in the failure it reports
        workload.getEnvironment().put("KINOTIC_WORKLOAD_ID", workload.getId());
        putKinoticConnection(workload, deployment.getManagementServer());
        workload.getVolumeMounts().add(new VolumeMount().setHostPath(target.hostDir())
                                                        .setGuestPath("/workspace")
                                                        .setReadOnly(true));
        workload.getNetwork().setAllowedHosts(allowedHosts(List.of(), deployment.getManagementServer()));
        return workload;
    }

    /**
     * The runtime workload of one microservice: serves {@code entryPoint} from the checkout
     * mounted read-only at {@code /app} on the node holding it, belonging to the microservice's
     * deployment, and may reach the app server, the destinations the server grants every runtime
     * workload, and the public addresses of {@code declaredHosts}, the ones the microservice declared.
     */
    public Workload runtime(Project project,
                            String nodeId,
                            String hostDir,
                            MicroserviceDeployment microservice,
                            String entryPoint,
                            List<String> declaredHosts) {
        DeploymentProperties deployment = deployment();
        Workload workload = new Workload("project-runtime-" + project.getId() + "-" + microservice.getName(),
                                         deployment.getWorkloadRunnerImage());
        workload.setDescription("Microservice " + microservice.getName() + " of project " + project.getId());
        workload.setType(WorkloadType.MICROSERVICE);
        workload.getState().setParent(new WatchedParent(WatchedType.MICROSERVICE_DEPLOYMENT, microservice.getOrganizationId(), microservice.getId()));
        workload.setNodeId(nodeId);
        workload.setOrganizationId(project.getOrganizationId());
        workload.setApplicationId(project.getApplicationId());
        workload.setCpus(ProjectWorkloadSizes.RUNTIME_CPUS);
        workload.setMemoryMb(ProjectWorkloadSizes.RUNTIME_MEMORY_MB);
        workload.setDiskSizeMb(ProjectWorkloadSizes.RUNTIME_DISK_SIZE_MB);
        workload.getEnvironment().put("KINOTIC_APP_ENTRY", entryPoint);
        // The project's microservices export their traces and metrics through the node, grouped
        // under the project's name; the sync and publish workloads are steps of the run and
        // export nothing
        workload.setTelemetry(true);
        workload.getEnvironment().put("OTEL_SERVICE_NAME", project.getName());
        putKinoticConnection(workload, deployment.getAppServer());
        workload.getVolumeMounts().add(new VolumeMount().setHostPath(hostDir)
                                                        .setGuestPath("/app")
                                                        .setReadOnly(true));
        workload.getNetwork().setAllowedHosts(allowedHosts(deployment.getRuntimeAllowedHosts(), deployment.getAppServer()));
        // the project chose these, so they are kept to the public internet whatever they resolve to
        workload.getNetwork().setPublicHosts(declaredHosts);
        return workload;
    }

    /**
     * The secrets of one start of a sync workload: the repository token it fetches the commit with, and
     * the credentials of the project's sync machine.
     */
    public Map<String, String> syncSecrets(ProjectRepoToken token, MachineProvisionResult credentials) {
        Map<String, String> ret = new HashMap<>(connectionSecrets(credentials));
        ret.put("GIT_TOKEN", token.getToken());
        return ret;
    }

    /**
     * The secrets of one start of a workload that connects to Kinotic: who it connects as, which can
     * change when an org member removed the machine and the issue made another, and its secret.
     */
    public Map<String, String> connectionSecrets(MachineProvisionResult credentials) {
        return Map.of("KINOTIC_CLIENT_ID", credentials.machine().getId(),
                      "KINOTIC_CLIENT_SECRET", credentials.clientSecret());
    }

    /**
     * Configures which server the workload reaches and the organization and application it belongs to.
     * Requires the workload's {@code organizationId} and {@code applicationId} to already be set.
     */
    private static void putKinoticConnection(Workload workload, ServerAddressProperties server) {
        workload.getEnvironment().put("KINOTIC_SERVER_HOST", server.getHost());
        workload.getEnvironment().put("KINOTIC_SERVER_PORT", String.valueOf(server.getPort()));
        workload.getEnvironment().put("KINOTIC_SERVER_USE_SSL", String.valueOf(server.isUseSsl()));
        workload.getEnvironment().put("KINOTIC_ORGANIZATION_ID", workload.getOrganizationId());
        workload.getEnvironment().put("KINOTIC_APPLICATION_ID", workload.getApplicationId());
    }

    // distinct: a workload's host may be the server's, as a demonstration server's Gitea shares its host alias
    private static List<String> allowedHosts(List<String> workloadHosts, ServerAddressProperties server) {
        return Stream.concat(workloadHosts.stream(), Stream.of(server.getHost())).distinct().toList();
    }

    private DeploymentProperties deployment() {
        return properties.getSystemApi().getDeployment();
    }
}
