package org.kinotic.management.internal.api.services;

import com.github.slugify.Slugify;
import io.vertx.core.Context;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.json.DecodeException;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.WatchEvent;
import org.kinotic.domain.api.model.WatchEventType;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.services.JobService;
import org.kinotic.management.api.model.PackageVersion;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.model.RepositoryHost;
import org.kinotic.management.api.model.deployment.ProjectDependencies;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.RepositoryConnectionStatus;
import org.kinotic.management.api.repositories.ProjectDependenciesRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.domain.internal.api.services.AbstractApplicationScopedService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.management.api.services.ProjectRepoProvisioner;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.github.GitHubAppInstallationService;
import org.kinotic.management.internal.api.services.gitea.GiteaProjectRepoService;
import org.kinotic.management.internal.api.services.github.DefaultGitHubProjectRepoService;
import org.kinotic.management.internal.api.services.template.ProjectTemplateRenderer;
import org.kinotic.management.api.services.OrganizationDeletionJobDefinitionFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Component
public class DefaultProjectService extends AbstractApplicationScopedService<Project> implements ProjectService {

    private static final String DELETE_DESCRIPTION = "Deletes the project and everything kept for it: its deployment,"
            + " with its microservices and published UIs, its named queries, its entity definitions with all the data"
            + " stored under them, its migration history, its service directory entries, the records and logs of its"
            + " deployment's workloads, and its earlier job runs. A repository on GitHub is kept, and one Kinotic hosts is deleted. Runs as a job listed"
            + " among the organization's job runs and completes when the job does. The data cannot be recovered.";

    // a version, or a range that starts at one, as opposed to workspace:, catalog:, a tag, a file, a repository or a URL
    private static final Pattern VERSION_RANGE = Pattern.compile("[~^]?\\d[^/:]*");
    private static final List<String> PACKAGE_SECTIONS = List.of("dependencies", "devDependencies", "catalog");
    // each file is a call to the repository's host, and each package one to npm
    private static final int MAX_PACKAGE_JSON_FILES = 50;
    private static final int MAX_PACKAGES = 300;

    final Slugify slg = Slugify.builder().build();

    private final ProjectRepository projectRepository;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final ProjectDependenciesRepository projectDependenciesRepository;
    private final Map<RepoHostType, ProjectRepoProvisioner> repoProvisioners = new EnumMap<>(RepoHostType.class);
    private final Map<RepoHostType, ProjectRepoFiles> repoFiles = new EnumMap<>(RepoHostType.class);
    private final GitHubAppInstallationService installationService;
    private final DefaultGitHubProjectRepoService gitHubProjectRepoService;
    private final Optional<GiteaProjectRepoService> giteaProjectRepoService;
    private final ApplicationRepository applicationRepository;
    private final OrganizationDeletionJobDefinitionFactory jobDefinitionFactory;
    private final JobService jobService;
    private final Vertx vertx;
    private final ProjectTemplateRenderer projectTemplateRenderer;
    private final NpmRegistryClient npmRegistryClient;

    public DefaultProjectService(ProjectRepository repository,
                                 SecurityContext securityContext,
                                 ProjectDeploymentRepository projectDeploymentRepository,
                                 ProjectDependenciesRepository projectDependenciesRepository,
                                 List<ProjectRepoProvisioner> repoProvisioners,
                                 List<ProjectRepoFiles> repoFiles,
                                 GitHubAppInstallationService installationService,
                                 DefaultGitHubProjectRepoService gitHubProjectRepoService,
                                 Optional<GiteaProjectRepoService> giteaProjectRepoService,
                                 ApplicationRepository applicationRepository,
                                 OrganizationDeletionJobDefinitionFactory jobDefinitionFactory,
                                 JobService jobService,
                                 Vertx vertx,
                                 ProjectTemplateRenderer projectTemplateRenderer,
                                 NpmRegistryClient npmRegistryClient) {
        super(repository, securityContext);
        this.projectRepository = repository;
        this.projectDeploymentRepository = projectDeploymentRepository;
        this.projectDependenciesRepository = projectDependenciesRepository;
        repoProvisioners.forEach(provisioner -> this.repoProvisioners.put(provisioner.repositoryHost().getType(), provisioner));
        Validate.validState(this.repoProvisioners.containsKey(RepoHostType.GITHUB), "No GitHub repository provisioner is registered");
        repoFiles.forEach(files -> this.repoFiles.put(files.repoHost(), files));
        this.installationService = installationService;
        this.gitHubProjectRepoService = gitHubProjectRepoService;
        this.giteaProjectRepoService = giteaProjectRepoService;
        this.applicationRepository = applicationRepository;
        this.jobDefinitionFactory = jobDefinitionFactory;
        this.jobService = jobService;
        this.vertx = vertx;
        this.projectTemplateRenderer = projectTemplateRenderer;
        this.npmRegistryClient = npmRegistryClient;
    }

    @Override
    public Future<Project> create(Project project) {
        return provisionAndWrite(project, super::create);
    }

    @Override
    public Future<Project> createSync(Project project) {
        return provisionAndWrite(project, super::createSync);
    }

    @Override
    public Future<Project> createProjectIfNotExist(Project project) {
        validateAndDeriveId(project);
        return findById(project.getId())
                .compose(existing -> existing != null
                        ? Future.succeededFuture(existing)
                        : provisionAndWrite(project, super::create));
    }

    @Override
    public Future<Project> save(Project project) {
        return requireStored(project).compose(v -> super.save(project));
    }

    @Override
    public Future<Project> saveSync(Project project) {
        return requireStored(project).compose(v -> super.saveSync(project));
    }

    // A save never creates: a new project goes through create, which provisions its repository, so a member cannot
    // write a project bound to a repository of their choosing and then have that repository's credentials issued
    private Future<Void> requireStored(Project project) {
        Validate.notNull(project, "Project cannot be null");
        Validate.notNull(project.getId(), "Project id cannot be null");
        return findById(project.getId()).compose(stored -> stored == null
                ? Future.failedFuture(new IllegalArgumentException("Project for id " + project.getId() + " does not exist; a project is created, not saved"))
                : Future.succeededFuture());
    }

    @Override
    protected Future<Void> beforeSave(Project project) {
        Validate.notNull(project, "Project cannot be null");
        Validate.notNull(project.getApplicationId(), "Project applicationId cannot be null");
        Validate.notNull(project.getName(), "Project name cannot be null");
        DomainUtil.validateApplicationId(project.getApplicationId());

        if(project.getId() == null){
            project.setId(deriveId(project));
        }
        // the id names the project's checkout directory on a node, so a saved id is held to the same grammar as a created one
        DomainUtil.validateProjectId(project.getId());
        project.setUpdated(new Date());
        // The repository binding is the provisioner's: a save keeps what is stored, so a member cannot
        // point a project at another repository and have that repository's credentials issued
        // the mark is the delete job's alone, which a save neither sets nor, storing a project without it, clears
        project.setDeleting(false);
        return findById(project.getId()).map(stored -> {
            Validate.validState(stored == null || !stored.isDeleting(), "Project %s is being deleted", project.getId());
            project.setCreated(stored != null ? stored.getCreated() : project.getUpdated());
            if (stored != null) {
                project.setRepoHost(stored.getRepoHost());
                project.setRepoFullName(stored.getRepoFullName());
                project.setRepoId(stored.getRepoId());
                project.setRepoDefaultBranch(stored.getRepoDefaultBranch());
                project.setStarterCommitSha(stored.getStarterCommitSha());
                project.setRepoPrivate(stored.isRepoPrivate());
                project.setRepoConnectionStatus(stored.getRepoConnectionStatus());
            }
            return null;
        });
    }

    @Override
    public Future<RepositoryHost> getRepositoryHost() {
        return selectRepoProvisioner().map(ProjectRepoProvisioner::repositoryHost);
    }

    @Override
    public Future<List<RepositoryHost>> findRepositoryHosts() {
        return Future.succeededFuture(repoProvisioners.values().stream().map(ProjectRepoProvisioner::repositoryHost).toList());
    }

    // GitHub once the caller's organization has linked it, otherwise Gitea where this server runs one
    private Future<ProjectRepoProvisioner> selectRepoProvisioner() {
        ProjectRepoProvisioner gitea = repoProvisioners.get(RepoHostType.GITEA);
        ProjectRepoProvisioner github = repoProvisioners.get(RepoHostType.GITHUB);
        Future<ProjectRepoProvisioner> ret;
        if (gitea == null) {
            ret = Future.succeededFuture(github);
        } else {
            ret = installationService.findForCurrentOrg().map(installation -> installation != null ? github : gitea);
        }
        return ret;
    }

    @Override
    public Future<List<PackageVersion>> findPackageVersions(String projectId) {
        return findById(projectId).compose(project -> {
            Validate.notNull(project, "Project for id %s does not exist", projectId);
            Validate.validState(project.getRepoFullName() != null, "Project %s has no repository", projectId);
            ProjectRepoFiles host = repoFiles.get(project.getRepoHost());
            Validate.validState(host != null, "Project %s is hosted on %s, which this server is not configured for", projectId, project.getRepoHost());
            return host.findHead(project).compose(head -> host.findFiles(project, head).compose(tree -> {
                Validate.validState(!tree.truncated(), "The repository of project %s holds more files than its host lists, so its packages cannot be listed", projectId);
                List<String> paths = tree.paths().stream().filter(DefaultProjectService::isPackageJson).toList();
                Validate.validState(paths.size() <= MAX_PACKAGE_JSON_FILES, "Project %s has more than %d package.json files", projectId, MAX_PACKAGE_JSON_FILES);
                Map<String, Future<JsonObject>> read = new LinkedHashMap<>();
                paths.forEach(path -> read.put(path, host.findFile(project, head, path).map(content -> parsePackageJson(path, content))));
                return Future.all(List.copyOf(read.values())).map(_ -> {
                    Map<String, JsonObject> packageJsons = new LinkedHashMap<>();
                    read.forEach((path, packageJson) -> packageJsons.put(path, packageJson.result()));
                    return requestedPackages(packageJsons);
                });
            }));
        }).compose(this::withNewestVersions);
    }

    private static boolean isPackageJson(String path) {
        return (path.equals("package.json") || path.endsWith("/package.json")) && !path.contains("node_modules/");
    }

    private static JsonObject parsePackageJson(String path, String content) {
        try {
            return new JsonObject(content);
        } catch (DecodeException e) {
            throw new IllegalStateException(path + " is not valid JSON", e);
        }
    }

    // the packages the files ask for by version, those the project itself holds left out
    private static List<PackageVersion> requestedPackages(Map<String, JsonObject> packageJsons) {
        Set<Object> ownNames = packageJsons.values().stream().map(packageJson -> packageJson.getValue("name")).collect(Collectors.toSet());
        List<PackageVersion> ret = new ArrayList<>();
        packageJsons.forEach((path, packageJson) -> {
            for (String section : PACKAGE_SECTIONS) {
                if (packageJson.getValue(section) instanceof JsonObject packages) {
                    packages.forEach(entry -> {
                        if (entry.getValue() instanceof String requested
                                && VERSION_RANGE.matcher(requested).matches()
                                && !ownNames.contains(entry.getKey())) {
                            ret.add(new PackageVersion().setPath(path).setName(entry.getKey()).setRequested(requested));
                        }
                    });
                }
            }
        });
        return ret;
    }

    private Future<List<PackageVersion>> withNewestVersions(List<PackageVersion> packages) {
        Set<String> names = packages.stream().map(PackageVersion::getName).collect(Collectors.toSet());
        Validate.validState(names.size() <= MAX_PACKAGES, "The project asks for more than %d packages", MAX_PACKAGES);
        Map<String, String> shipped = projectTemplateRenderer.npmPackageVersions();
        Map<String, Future<String>> newest = new HashMap<>();
        names.forEach(name -> newest.put(name, shipped.containsKey(name) ? Future.succeededFuture(shipped.get(name))
                                                                         : npmRegistryClient.findLatestVersion(name)));
        return Future.all(List.copyOf(newest.values()))
                     .map(_ -> {
                         packages.forEach(requested -> requested.setNewest(newest.get(requested.getName()).result()));
                         List<PackageVersion> ret = new ArrayList<>(packages);
                         shipped.entrySet().stream()
                                .filter(entry -> !names.contains(entry.getKey()))
                                .sorted(Map.Entry.comparingByKey())
                                .forEach(entry -> ret.add(new PackageVersion().setName(entry.getKey()).setNewest(entry.getValue())));
                         return ret;
                     });
    }

    @Override
    public Future<List<Project>> findByRepoFullName(String repoFullName) {
        Validate.notBlank(repoFullName, "repoFullName must not be blank");
        return projectRepository.findByRepoFullName(repoFullName, requireOrganizationId());
    }

    // The description CrudService gives its delete says nothing of what goes with a project
    @McpTool(description = DELETE_DESCRIPTION)
    @Override
    public Future<Void> deleteById(String projectId) {
        return runDeleteJob(projectId);
    }

    @McpTool(description = DELETE_DESCRIPTION)
    @Override
    public Future<Void> deleteByIdSync(String projectId) {
        return runDeleteJob(projectId);
    }

    private Future<Void> runDeleteJob(String projectId) {
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        return findById(projectId).compose(project -> project == null
                ? Future.succeededFuture()
                : runDeletion(project, participant));
    }

    private Future<Void> runDeletion(Project project, OrganizationParticipant participant) {
        Context context = vertx.getOrCreateContext();
        // the run completes on its own thread
        return Future.fromCompletionStage(jobService.run(jobDefinitionFactory.createProjectJobDefinition(project, participant),
                                                         JobOwner.ofApplication(project.getOrganizationId(), project.getApplicationId(), project.getId()))
                                                    .completion()
                                                    .toCompletionStage(),
                                          context);
    }

    @Override
    public Future<ProjectDeployment> findDeployment(String projectId) {
        Validate.notBlank(projectId, "projectId must not be blank");
        return projectDeploymentRepository.findById(projectId, requireOrganizationId());
    }

    @Override
    public Future<Void> redeploy(String projectId) {
        Validate.notBlank(projectId, "projectId must not be blank");
        return Future.all(findById(projectId), findDeployment(projectId)).compose(found -> {
            Project project = found.resultAt(0);
            ProjectDeployment deployment = found.resultAt(1);
            Future<Void> ret;
            if (project == null) {
                ret = Future.failedFuture(new IllegalArgumentException("Project for id " + projectId + " does not exist"));
            } else if (project.isDeleting()) {
                ret = Future.failedFuture(new IllegalStateException("Project " + projectId + " is being deleted"));
            } else if (deployment == null || deployment.getState().getDesired() == null) {
                ret = Future.failedFuture(new IllegalStateException("Project " + projectId
                        + " has never been deployed; push a commit to its default branch first"));
            } else {
                ret = projectDeploymentRepository.renewDesired(projectId, project.getOrganizationId(), "redeploy");
            }
            return ret;
        });
    }

    @Override
    public Future<Page<WatchEvent>> findDeploymentHistory(String projectId, Pageable pageable) {
        Validate.notBlank(projectId, "projectId must not be blank");
        Validate.notNull(pageable, "pageable must not be null");
        return projectDeploymentRepository.findHistory(projectId, requireOrganizationId(), pageable);
    }

    @Override
    public Future<Page<WatchEvent>> findAllDeploymentHistory(List<WatchEventType> kinds, Pageable pageable) {
        Validate.notEmpty(kinds, "kinds must not be empty");
        Validate.notNull(pageable, "pageable must not be null");
        return projectDeploymentRepository.findAllHistory(requireOrganizationId(), kinds, pageable);
    }

    @Override
    public Future<ProjectDependencies> findDependencies(String projectId) {
        Validate.notBlank(projectId, "projectId must not be blank");
        String organizationId = requireOrganizationId();
        // the deployment says whether the stored tree lists the dependencies it last reported
        return projectDeploymentRepository.findById(projectId, organizationId)
                .compose(deployment -> deployment != null && deployment.isSbomGenerated()
                        ? projectDependenciesRepository.findById(projectId, organizationId)
                        : Future.succeededFuture());
    }

    @Override
    public Future<Project> retryRepoInitialization(String projectId) {
        Validate.notBlank(projectId, "projectId must not be blank");
        return findById(projectId).compose(project -> {
            if (project == null) {
                return Future.failedFuture(new IllegalArgumentException(
                        "Project for id " + projectId + " does not exist"));
            }
            if (project.isDeleting()) {
                return Future.failedFuture(new IllegalStateException("Project " + projectId + " is being deleted"));
            }
            if (project.getRepoConnectionStatus() != RepositoryConnectionStatus.INITIALIZATION_FAILED) {
                return Future.failedFuture(new IllegalStateException(
                        "Project " + projectId + " is not awaiting initialization retry (status "
                        + project.getRepoConnectionStatus() + ")"));
            }
            ProjectRepoProvisioner repoProvisioner = repoProvisioners.get(project.getRepoHost());
            if (repoProvisioner == null) {
                return Future.failedFuture(new IllegalStateException(
                        "Project " + projectId + " is hosted on " + project.getRepoHost()
                        + ", which this server is not configured for"));
            }
            // written to the repository: the service's save keeps the stored repository binding, which the
            // initialization retry changes
            return repoProvisioner.reinitialize(project)
                                  .compose(reinitialized -> {
                                      reinitialized.setUpdated(new Date());
                                      return projectRepository.saveSync(reinitialized, reinitialized.getOrganizationId());
                                  });
        });
    }

    @Override
    public Future<Project> moveRepositoryToGitHub(String projectId) {
        Validate.notBlank(projectId, "projectId must not be blank");
        GiteaProjectRepoService gitea = giteaProjectRepoService.orElseThrow(
                () -> new IllegalStateException("This server hosts no repositories on Gitea"));
        return findById(projectId).compose(hosted -> {
            requireMovable(hosted, projectId);
            return provisionOnGitHub(projectId)
                    // pushes are refused from here on, so a commit made during the move fails at its author
                    // and is never left behind on Gitea
                    .compose(moved -> gitea.denyPushes(hosted)
                            .compose(v -> gitHubProjectRepoService.issueWriteToken(moved))
                            // replaces the baseline commit the provisioner gave the new repository
                            .compose(token -> gitea.pushRepository(hosted, token))
                            .compose(v -> bindToRepository(projectId, moved))
                            .recover(err -> gitea.allowPushes(hosted)
                                    .onFailure(refused -> log.error(
                                            "Project {} stays on Gitea, but its repository {} still refuses pushes",
                                            projectId, hosted.getRepoFullName(), refused))
                                    // the provisioner refuses a name that exists, so the caller is told what a
                                    // second attempt needs
                                    .transform(allowed -> Future.<Project>failedFuture(new IllegalStateException(
                                            "The repository " + moved.getRepoFullName() + " was created on GitHub, but project "
                                            + projectId + " could not be moved to it and stays on Kinotic's host. Delete that"
                                            + " repository on GitHub before moving the project again. Cause: " + err.getMessage(),
                                            err)))))
                    // the project is on GitHub by now, so a delete that fails is logged for an operator and the move stands
                    .compose(saved -> gitea.deleteRepository(hosted)
                                           .recover(err -> {
                                               log.error("Project {} moved to GitHub, but deleting its Gitea repository {} failed",
                                                         projectId, hosted.getRepoFullName(), err);
                                               return Future.succeededFuture();
                                           })
                                           .map(saved));
        });
    }

    /**
     * Refuses a project whose repository cannot move to GitHub: one that is missing or being deleted, one hosted
     * elsewhere than Gitea, and one whose repository is not connected, which has nothing complete to push.
     */
    private static void requireMovable(Project hosted, String projectId) {
        if (hosted == null) {
            throw new IllegalArgumentException("Project for id " + projectId + " does not exist");
        }
        if (hosted.isDeleting()) {
            throw new IllegalStateException("Project " + projectId + " is being deleted");
        }
        if (hosted.getRepoHost() != RepoHostType.GITEA) {
            throw new IllegalStateException(
                    "The repository of project " + projectId + " is on " + hosted.getRepoHost() + ", not on Gitea");
        }
        if (hosted.getRepoConnectionStatus() != RepositoryConnectionStatus.CONNECTED) {
            throw new IllegalStateException(
                    "The repository of project " + projectId + " is " + hosted.getRepoConnectionStatus()
                    + ". Only a connected repository can move to GitHub.");
        }
    }

    /**
     * Creates the GitHub repository of the given project in the organization's linked GitHub account.
     *
     * @return the project stamped with that repository, which is not saved
     */
    private Future<Project> provisionOnGitHub(String projectId) {
        return installationService.findForCurrentOrg()
                .compose(installation -> installation == null
                        ? Future.<Project>failedFuture(new IllegalStateException(
                                "GitHub is not linked for this organization. Link GitHub before moving a repository to it."))
                        // read again: the provisioner stamps the instance it is given, and the caller's keeps
                        // naming the repository on Gitea
                        : findById(projectId))
                .compose(moving -> repoProvisioners.get(RepoHostType.GITHUB).provision(moving));
    }

    /**
     * Saves the stored project with the repository of {@code moved}, keeping everything else that is stored.
     */
    private Future<Project> bindToRepository(String projectId, Project moved) {
        // the save replaces the stored project, so the binding goes onto the project as it is after the push,
        // which keeps what was saved meanwhile and refuses one marked for deletion
        return findById(projectId).compose(current -> {
            if (current == null || current.isDeleting()) {
                throw new IllegalStateException("Project " + projectId + " is being deleted");
            }
            current.setRepoHost(moved.getRepoHost());
            current.setRepoFullName(moved.getRepoFullName());
            current.setRepoId(moved.getRepoId());
            current.setRepoDefaultBranch(moved.getRepoDefaultBranch());
            current.setRepoConnectionStatus(RepositoryConnectionStatus.CONNECTED);
            current.setUpdated(new Date());
            // written to the repository: the service's save keeps the stored repository binding
            return projectRepository.saveSync(current, current.getOrganizationId());
        });
    }

    private Future<Project> provisionAndWrite(Project project,
                                              Function<Project, Future<Project>> write) {
        validateAndDeriveId(project);
        // Fail fast on a known duplicate before provisioning a repo; the atomic write
        // catches the race where another create lands between this check and it. The application is
        // checked first, so no repository is provisioned for one that is missing or being deleted.
        return applicationRepository.requireById(project.getApplicationId(), project.getOrganizationId())
                .compose(application -> findById(project.getId()))
                .compose(existing -> {
                    if (existing != null) {
                        return Future.failedFuture(new IllegalArgumentException(
                                "Project for id " + project.getId() + " already exists"));
                    }
                    // the provisioner's to stamp, and one whose host delivers no push for the starter leaves it alone
                    project.setStarterCommitSha(null);
                    return selectRepoProvisioner()
                                          .compose(repoProvisioner -> repoProvisioner.provision(project))
                                          .compose(provisioned -> write.apply(provisioned)
                                                  .recover(ex -> AlreadyExistsException.isCause(ex)
                                                          ? Future.failedFuture(new IllegalArgumentException(
                                                                  "Project for id " + project.getId() + " already exists"))
                                                          : Future.failedFuture(ex)));
                });
    }

    private void validateAndDeriveId(Project project) {
        Validate.notNull(project, "Project cannot be null");
        Validate.notNull(project.getName(), "Project name cannot be null");
        Validate.notNull(project.getApplicationId(), "Project applicationId cannot be null");
        DomainUtil.validateApplicationId(project.getApplicationId());
        // checked before the repository is provisioned under the project's organization, which the
        // write's own organization check comes too late for
        String organizationId = requireOrganizationId();
        if (!organizationId.equals(project.getOrganizationId())) {
            throw new AuthorizationException("Cannot create a project of organization '" + project.getOrganizationId()
                                             + "' while authenticated as organization '" + organizationId + "'");
        }
        if (project.getId() == null) {
            project.setId(deriveId(project));
        }
        DomainUtil.validateProjectId(project.getId());
    }

    private String deriveId(Project project) {
        return (project.getApplicationId() + "-" + slg.slugify(project.getName())).toLowerCase();
    }

}
