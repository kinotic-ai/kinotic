package org.kinotic.management.internal.api.services;

import com.github.slugify.Slugify;
import io.vertx.core.Future;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.ObjectLockService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.WatchEvent;
import org.kinotic.domain.api.model.WatchEventType;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.model.RepositoryHost;
import org.kinotic.management.api.model.deployment.ProjectDependencies;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.RepositoryConnectionStatus;
import org.kinotic.management.api.repositories.ProjectDependenciesRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.internal.api.services.AbstractApplicationScopedService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.management.api.services.ProjectRepoProvisioner;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.github.GitHubAppInstallationService;
import org.kinotic.management.internal.api.services.gitea.GiteaProjectRepoService;
import org.kinotic.management.internal.api.services.github.DefaultGitHubProjectRepoService;
import org.kinotic.management.internal.api.services.security.CallerPermissions;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

@Slf4j
@Component
public class DefaultProjectService extends AbstractApplicationScopedService<Project> implements ProjectService {

    private static final String DELETE_DESCRIPTION = "Deletes the project and everything kept for it: its deployment,"
            + " with its microservices and published UIs, its named queries, its entity definitions with all the data"
            + " stored under them, its migration history, its service directory entries, the records and logs of its"
            + " deployment's workloads, and its earlier job runs. A repository on GitHub is kept, and one Kinotic hosts is deleted. Runs as a job listed"
            + " among the organization's job runs and completes when the job does. The data cannot be recovered.";

    final Slugify slg = Slugify.builder().build();

    private final ProjectRepository projectRepository;
    private final EntityDefinitionRepository entityDefinitionRepository;
    private final CallerPermissions permissions;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final ProjectDependenciesRepository projectDependenciesRepository;
    private final Map<RepoHostType, ProjectRepoProvisioner> repoProvisioners = new EnumMap<>(RepoHostType.class);
    private final GitHubAppInstallationService installationService;
    private final DefaultGitHubProjectRepoService gitHubProjectRepoService;
    private final Optional<GiteaProjectRepoService> giteaProjectRepoService;
    private final RelationshipService relationships;
    private final ObjectLockService locks;
    private final ApplicationRepository applicationRepository;
    private final DeleteJobRunner deleteJobRunner;

    public DefaultProjectService(ProjectRepository repository,
                                 EntityDefinitionRepository entityDefinitionRepository,
                                 CallerPermissions permissions,
                                 SecurityContext securityContext,
                                 ProjectDeploymentRepository projectDeploymentRepository,
                                 ProjectDependenciesRepository projectDependenciesRepository,
                                 List<ProjectRepoProvisioner> repoProvisioners,
                                 GitHubAppInstallationService installationService,
                                 DefaultGitHubProjectRepoService gitHubProjectRepoService,
                                 Optional<GiteaProjectRepoService> giteaProjectRepoService,
                                 RelationshipService relationships,
                                 ObjectLockService locks,
                                 ApplicationRepository applicationRepository,
                                 DeleteJobRunner deleteJobRunner) {
        super(repository, securityContext);
        this.projectRepository = repository;
        this.entityDefinitionRepository = entityDefinitionRepository;
        this.permissions = permissions;
        this.projectDeploymentRepository = projectDeploymentRepository;
        this.projectDependenciesRepository = projectDependenciesRepository;
        repoProvisioners.forEach(provisioner -> this.repoProvisioners.put(provisioner.repositoryHost().getType(), provisioner));
        Validate.validState(this.repoProvisioners.containsKey(RepoHostType.GITHUB), "No GitHub repository provisioner is registered");
        this.installationService = installationService;
        this.gitHubProjectRepoService = gitHubProjectRepoService;
        this.giteaProjectRepoService = giteaProjectRepoService;
        this.relationships = relationships;
        this.locks = locks;
        this.applicationRepository = applicationRepository;
        this.deleteJobRunner = deleteJobRunner;
    }

    // Read before the engine is asked, so a missing id never leaves a denial in the engine's caches for the
    // record's creation to outlive; the functions the gateway checked on the project read it with super.findById
    @Override
    public Future<Project> findById(String id) {
        return super.findById(id).compose(project -> project == null
                ? Future.succeededFuture(null)
                : permissions.holds(ProjectService.RESOURCE_TYPE, AuthzConstants.CAN_READ, id)
                             // a project the caller may not read is reached through an entity definition in it the caller reads
                             .compose(held -> held ? Future.succeededFuture(true) : visibleIds().map(ids -> ids == null || ids.contains(id)))
                             .map(visible -> visible ? project : null));
    }

    // What the caller may see, null for every project of the organization: the projects it reads, and those
    // containing an entity definition it reads, so a grant on an entity definition makes its project reachable
    @Override
    protected Future<Set<String>> visibleIds() {
        String organizationId = requireOrganizationId();
        return permissions.findAccessibleIds(ProjectService.RESOURCE_TYPE, AuthzConstants.CAN_READ).compose(projects -> projects == null
                ? Future.succeededFuture(null)
                : permissions.listAccessible(EntityDefinitionService.RESOURCE_TYPE, AuthzConstants.CAN_READ)
                             .compose(ids -> entityDefinitionRepository.findProjectIdsOf(ids, organizationId))
                             .compose(named -> projectRepository.findApplicationIdsById(named.keySet(), organizationId).map(stored -> {
                                 Set<String> ret = new HashSet<>(projects);
                                 // a definition names its project by an id its author chose, so the project
                                 // contains the definition only when both are in the same application
                                 stored.forEach((id, applicationId) -> {
                                     if (named.get(id).contains(applicationId)) {
                                         ret.add(id);
                                     }
                                 });
                                 return ret;
                             })));
    }

    // A caller reading every project of the application is answered by one check, without a listing
    @Override
    protected Future<Set<String>> visibleIdsWithin(String applicationId) {
        return permissions.holdsThroughout(applicationId, ProjectService.RESOURCE_TYPE, AuthzConstants.CAN_READ)
                          .compose(held -> held ? Future.succeededFuture(null) : visibleIds());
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
        return super.findById(project.getId())
                .compose(existing -> existing == null ? Future.succeededFuture(existing) : placed(project))
                .compose(placed -> {
                    Future<Project> ret;
                    if (placed != null) {
                        ret = Future.succeededFuture(placed);
                    } else {
                        // of two callers at once only the first writes the project and places it in the graph, so
                        // grants made on it since are kept. The application is checked first, so no repository is
                        // provisioned for one that is missing or being deleted
                        ret = applicationRepository.requireById(project.getApplicationId(), project.getOrganizationId())
                                .compose(application -> selectRepoProvisioner())
                                .compose(repoProvisioner -> repoProvisioner.provision(project))
                                .compose(provisioned -> written(provisioned, super::createSync))
                                .recover(ex -> AlreadyExistsException.isCause(ex)
                                        ? placed(project)
                                        : Future.failedFuture(ex));
                    }
                    return ret;
                });
    }

    // The gateway checked the caller on the application the request names, and the id is the caller's to choose,
    // so a project another application stores under that id is refused instead of returned
    private static Project requireApplicationOf(Project requested, Project stored) {
        if (stored != null && !stored.getApplicationId().equals(requested.getApplicationId())) {
            throw new IllegalArgumentException("Project for id " + stored.getId() + " already exists in another application");
        }
        return stored;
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
        return super.findById(project.getId()).compose(stored -> stored == null
                ? Future.failedFuture(new IllegalArgumentException("Project for id " + project.getId() + " does not exist; a project is created, not saved"))
                : Future.succeededFuture());
    }

    // The project stored under the requested one's id, placed in the graph, or null when none is stored. A create
    // whose placement failed left the record without its place in the graph, which the record outlives since its
    // repository exists by then; ensure is idempotent, so a project placed already keeps its grants, and the engine
    // being unreachable leaves the project as it is rather than failing the caller. The record is read while no
    // other caller creates or deletes a project of the id, so the application it is placed in is the one storing it
    private Future<Project> placed(Project requested) {
        return locks.exclusively(containment(requested).object(), () -> super.findById(requested.getId())
                .map(stored -> requireApplicationOf(requested, stored))
                .compose(stored -> stored == null
                        ? Future.succeededFuture(stored)
                        : relationships.ensure(AuthzStoreService.SYSTEM, List.of(containment(stored)))
                                       .recover(err -> {
                                           log.warn("Could not place project {} in the graph: {}", stored.getId(), err.getMessage());
                                           return Future.succeededFuture();
                                       })
                                       .map(stored)));
    }

    // Writes the project and its place in the graph under the lock of its id, which a caller chooses and the graph
    // knows by organization, whichever application it is in. A removal of what a deleted project of the id left
    // behind that cannot be made fails the create. A placement that fails leaves a project nobody can reach rather
    // than one nobody stores, since its repository exists by then
    private Future<Project> written(Project project, Function<Project, Future<Project>> write) {
        RelationshipTuple containment = containment(project);
        return locks.createExclusively(containment.object(),
                                               () -> super.findById(project.getId()),
                                               () -> relationships.removeObject(AuthzStoreService.SYSTEM, containment.object()),
                                               () -> write.apply(project)
                                                          .compose(stored -> relationships.ensure(AuthzStoreService.SYSTEM, List.of(containment)).map(stored)))
                            .recover(ex -> AlreadyExistsException.isCause(ex)
                                    ? Future.failedFuture(new AlreadyExistsException("Project for id " + project.getId() + " already exists"))
                                    : Future.failedFuture(ex));
    }

    static RelationshipTuple containment(Project project) {
        return AuthzGraphUtil.containment(AuthzGraphUtil.authzApplication(project.getOrganizationId(), project.getApplicationId()),
                                          AuthzGraphUtil.authzObject(project.getOrganizationId(), new Resource(ProjectService.RESOURCE_TYPE, project.getId())));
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
        return super.findById(project.getId()).map(stored -> {
            Validate.validState(stored == null || !stored.isDeleting(), "Project %s is being deleted", project.getId());
            if (stored != null) {
                project.setRepoHost(stored.getRepoHost());
                project.setRepoFullName(stored.getRepoFullName());
                project.setRepoId(stored.getRepoId());
                project.setRepoDefaultBranch(stored.getRepoDefaultBranch());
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
    public Future<List<Project>> findByRepoFullName(String repoFullName) {
        Validate.notBlank(repoFullName, "repoFullName must not be blank");
        return projectRepository.findByRepoFullName(repoFullName, requireOrganizationId());
    }

    // The description CrudService gives its delete says nothing of what goes with a project, and the hints are
    // restated because a method's own @McpTool is the declaration that describes it
    @McpTool(description = DELETE_DESCRIPTION, destructiveHint = true, idempotentHint = true)
    @Override
    public Future<Void> deleteById(String projectId) {
        return runDeleteJob(projectId);
    }

    @McpTool(description = DELETE_DESCRIPTION, destructiveHint = true, idempotentHint = true)
    @Override
    public Future<Void> deleteByIdSync(String projectId) {
        return runDeleteJob(projectId);
    }

    private Future<Void> runDeleteJob(String projectId) {
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        return super.findById(projectId).compose(project -> project == null
                ? Future.succeededFuture()
                : deleteJobRunner.deleteProject(project, participant));
    }

    @Override
    public Future<ProjectDeployment> findDeployment(String projectId) {
        Validate.notBlank(projectId, "projectId must not be blank");
        return projectDeploymentRepository.findById(projectId, requireOrganizationId());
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
        return super.findById(projectId).compose(project -> {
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
        return super.findById(projectId).compose(hosted -> {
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
                        : super.findById(projectId))
                .compose(moving -> repoProvisioners.get(RepoHostType.GITHUB).provision(moving));
    }

    /**
     * Saves the stored project with the repository of {@code moved}, keeping everything else that is stored.
     */
    private Future<Project> bindToRepository(String projectId, Project moved) {
        // the save replaces the stored project, so the binding goes onto the project as it is after the push,
        // which keeps what was saved meanwhile and refuses one marked for deletion
        return super.findById(projectId).compose(current -> {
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
                .compose(application -> super.findById(project.getId()))
                .compose(existing -> {
                    if (existing != null) {
                        // the create made again places the record before refusing the duplicate
                        return placed(project).compose(p -> Future.failedFuture(new IllegalArgumentException(
                                "Project for id " + project.getId() + " already exists")));
                    }
                    return selectRepoProvisioner()
                                          .compose(repoProvisioner -> repoProvisioner.provision(project))
                                          .compose(provisioned -> written(provisioned, write)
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
        // write's own organization check comes too late for; a project naming no organization is the caller's
        String organizationId = requireOrganizationId();
        if (project.getOrganizationId() == null) {
            project.setOrganizationId(organizationId);
        } else if (!organizationId.equals(project.getOrganizationId())) {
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
