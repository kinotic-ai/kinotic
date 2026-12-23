package org.kinotic.management.internal.api.services;

import io.vertx.core.Context;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.ObjectLockService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.core.api.crud.CursorPageable;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.NamedQueriesDefinition;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.repositories.ServiceDirectoryEntryRepository;
import org.kinotic.domain.api.repositories.TenantRepository;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.ee.repositories.UseConversationRepository;
import org.kinotic.domain.api.ee.repositories.UseConversationReviewRepository;
import org.kinotic.domain.api.ee.repositories.UseTurnTranscriptRepository;
import org.kinotic.domain.api.ee.repositories.UsePreferenceRepository;
import org.kinotic.domain.api.ee.repositories.UseViewHistoryRepository;
import org.kinotic.domain.api.repositories.UseViewRepository;
import org.kinotic.domain.api.services.security.ApplicationSignUpService;
import org.kinotic.domain.api.services.security.InviteService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.services.security.PasswordConfigurationService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.grind.api.model.ExclusiveJobRunningException;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.JobRunFilter;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.model.Task;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.grind.api.services.JobService;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.repositories.AlertRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.InviteEmailTemplateService;
import org.kinotic.management.api.services.NamedQueriesDefinitionService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.management.internal.api.services.gitea.GiteaProjectRepoService;
import org.kinotic.sql.executor.MigrationExecutor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Deletes an application or a project with everything kept for it, each as a job run its organization can follow.
 * Each task of a job deletes what is left of its part, so a run started after one that failed continues where that
 * one stopped.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteJobRunner {

    // how many projects, named query definitions or entity definitions a task reads at a time
    private static final int PAGE_SIZE = 50;

    private final ApplicationRepository applicationRepository;
    private final ProjectRepository projectRepository;
    private final AlertRepository alertRepository;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final ParticipantIdentityService identityService;
    private final InviteService inviteService;
    private final ApplicationSignUpService applicationSignUpService;
    private final InviteEmailTemplateService inviteEmailTemplateService;
    private final OidcConfigurationService oidcConfigurationService;
    private final PasswordConfigurationService passwordConfigurationService;
    private final TenantRepository tenantRepository;
    private final FeatureFlagService featureFlagService;
    private final UseViewRepository useViewRepository;
    private final UseViewHistoryRepository useViewHistoryRepository;
    private final UseConversationRepository useConversationRepository;
    private final UseConversationReviewRepository useConversationReviewRepository;
    private final UseTurnTranscriptRepository useTurnTranscriptRepository;
    private final UsePreferenceRepository usePreferenceRepository;
    private final NamedQueriesDefinitionService namedQueriesDefinitionService;
    private final EntityDefinitionService entityDefinitionService;
    private final EntityDefinitionRepository entityDefinitionRepository;
    private final MigrationExecutor migrationExecutor;
    private final ServiceDirectoryEntryRepository serviceDirectoryEntryRepository;
    private final WorkloadRemovalService workloadRemovalService;
    private final ApplicationStoreProvisioner storeProvisioner;
    private final ObjectLockService locks;
    private final RelationshipService relationships;
    private final Optional<GiteaProjectRepoService> giteaProjectRepoService;
    private final JobRunRepository jobRunRepository;
    private final SecurityContext securityContext;
    private final JobService jobService;
    private final Vertx vertx;

    /**
     * Runs the job that deletes {@code application}, owned by the application. It first marks the application as
     * being deleted, so requests to make something new for it are refused, then deletes: its projects, each as
     * {@link #deleteProject} deletes one; the users, machines and delegates scoped to it; the views, conversations
     * and preferences the User Specific Experience kept for its users; its invitations, sign-ups and invitation
     * email; its sign-in providers and those of its tenants; its tenants; the named queries and the entity
     * definitions, with their data, of projects that no longer exist; its service directory entries; the records
     * and logs of the workloads that ran for it and have ended; its earlier job runs that have ended; its
     * authorization store, with every grant made on the application; and last the application itself.
     *
     * @param application the application to delete
     * @param participant the member of the application's organization who asked for the deletion, whom every
     *                    task acts as
     * @return a future completed when the run ends, failed with the run's failure, or with an
     *         {@link org.kinotic.grind.api.model.ExclusiveJobRunningException} while a run is deleting the application
     */
    public Future<Void> deleteApplication(Application application, OrganizationParticipant participant) {
        return run(applicationDeleteJob(application, participant), applicationOwner(application));
    }

    /**
     * Starts the job {@link #deleteApplication} runs, and answers once the run is recorded, while it executes.
     *
     * @param application the application to delete
     * @param participant the member of the application's organization who asked for the deletion, whom every
     *                    task acts as
     * @return a future completed with the run, or failed with an
     *         {@link ExclusiveJobRunningException} while a run is deleting the application
     */
    public Future<JobRun> startApplicationDelete(Application application, OrganizationParticipant participant) {
        Context context = vertx.getOrCreateContext();
        JobRunHandle handle = jobService.run(applicationDeleteJob(application, participant), applicationOwner(application));
        String jobRunId = handle.getJobRunId();
        // the subscription is what starts the run, and its outcome is recorded on the run; a refusal reaches the
        // caller through the first event below
        handle.completion().onFailure(error -> {
            if (!(error instanceof ExclusiveJobRunningException)) {
                log.warn("Run {} deleting application {} failed", jobRunId, application.getId(), error);
            }
        });
        // the run and its PENDING task records are written before its first event is emitted
        return Future.fromCompletionStage(handle.getEvents().next().toFuture(), context)
                     .compose(firstEvent -> jobRunRepository.findRun(jobRunId));
    }

    /**
     * Runs the job that deletes {@code project}, owned by the project's application for the project. It first marks
     * the project as being deleted, so writes for it are refused, and asks for the removal of its deployment, which
     * the deployment's worker carries out, deleting the records and logs of the deployment's workloads with it. It
     * then deletes the project's named queries, the history of the migrations applied to it, its entity definitions
     * with their data, its service directory entries, its earlier job runs that have ended, its repository when the
     * system's Gitea hosts it, and last the project itself with every grant made on it. A repository on GitHub is
     * the organization's own and stays.
     *
     * @param project     the project to delete
     * @param participant the member of the project's organization who asked for the deletion, whom every task
     *                    acts as
     * @return a future completed when the run ends, failed with the run's failure, or with an
     *         {@link org.kinotic.grind.api.model.ExclusiveJobRunningException} while a run is deleting the project
     */
    public Future<Void> deleteProject(Project project, OrganizationParticipant participant) {
        return run(projectDeleteJob(project, participant),
                   JobOwner.ofApplication(project.getOrganizationId(), project.getApplicationId(), project.getId()));
    }

    private static JobOwner applicationOwner(Application application) {
        return JobOwner.ofApplication(application.getOrganizationId(), application.getId(), null);
    }

    private Future<Void> run(JobDefinition definition, JobOwner owner) {
        Context context = vertx.getOrCreateContext();
        // the run completes on its own thread
        return Future.fromCompletionStage(jobService.run(definition, owner).completion().toCompletionStage(), context);
    }

    private JobDefinition applicationDeleteJob(Application application, OrganizationParticipant participant) {
        String organizationId = application.getOrganizationId();
        String applicationId = application.getId();
        return JobDefinition.create("Delete application " + application.getName())
                // one name for every application: the run's owner names the application, and the latest run of each
                // name outlives the retention of job runs
                .name("application-delete")
                .version("2")
                .exclusive()
                // the projects are marked with the application, so no write is taken for one whose own job, further
                // down the run, has yet to mark it
                .task(task("Close the application", "lock", participant,
                           () -> applicationRepository.markDeleting(new ApplicationKey(organizationId, applicationId))
                                                      .compose(v -> forEachPage(pageable -> projectRepository.findAllForApplication(applicationId, organizationId, pageable),
                                                                                projects -> markDeleting(projects, organizationId)))))
                .task(Tasks.fromCallable("Delete projects", () -> projectDeleteJobs(application, participant))
                           .icon("folder-git-2"))
                .task(task("Delete users, machines and delegates", "users", participant,
                           () -> identityService.deleteAllForApplication(organizationId, applicationId)))
                .task(task("Delete User Specific Experience data", "sparkles", participant,
                           () -> deleteUseData(new ApplicationKey(organizationId, applicationId))))
                .task(task("Delete invitations and sign-ups", "mail", participant,
                           () -> inviteService.deletePendingInvites(organizationId, applicationId)
                                              .compose(v -> applicationSignUpService.deletePendingSignUps(organizationId, applicationId))
                                              .compose(v -> inviteEmailTemplateService.findByApplication(applicationId))
                                              .compose(template -> template == null
                                                      ? Future.succeededFuture()
                                                      : inviteEmailTemplateService.deleteById(template.getId()))))
                .task(task("Delete sign-in providers", "key-round", participant,
                           () -> oidcConfigurationService.deleteAllForApplication(organizationId, applicationId)
                                                         .compose(v -> passwordConfigurationService.deleteAllForApplication(organizationId, applicationId))))
                .task(task("Delete feature flags", "toggle-right", participant,
                           () -> featureFlagService.deleteAllForApplication(organizationId, applicationId)))
                .task(task("Delete tenants", "building-2", participant,
                           () -> tenantRepository.deleteAllForApplication(applicationId, organizationId)))
                .task(task("Delete named queries", "file-search", participant,
                           () -> deleteNamedQueries(pageable -> namedQueriesDefinitionService.findAllForApplication(applicationId, pageable))))
                .task(task("Delete entity definitions and their data", "database", participant,
                           () -> forEachPage(pageable -> entityDefinitionRepository.findAllForApplication(applicationId, organizationId, pageable),
                                             // what is left names projects that no longer exist; their migrations acted
                                             // on this data, so the record of them goes first, while the definitions
                                             // that name them are still there to find them by
                                             definitions -> Future.all(definitions.stream()
                                                                                  .map(EntityDefinition::getProjectId)
                                                                                  .distinct()
                                                                                  .map(projectId -> deleteMigrationHistory(organizationId, projectId))
                                                                                  .toList())
                                                                  .compose(v -> deleteEntityDefinitions(definitions)))))
                .task(task("Delete service directory entries", "book-open", participant,
                           () -> serviceDirectoryEntryRepository.deleteAllForApplication(applicationId, organizationId)))
                .task(task("Delete alerts", "bell", participant,
                           () -> alertRepository.deleteAllForApplication(applicationId, organizationId)))
                .task(task("Delete workload records and logs", "scroll-text", participant,
                           () -> workloadRemovalService.deleteEndedForApplication(applicationId, organizationId)))
                .task(task("Delete earlier job runs", "history", participant,
                           () -> deleteEndedJobRuns(new JobRunFilter().setOrganizationId(organizationId).setApplicationId(applicationId))))
                // last but the record, so every task before it can still remove what it deletes from the store; a
                // store that outlived its record would be adopted by an application created under the same id
                .task(task("Delete the authorization store", "shield", participant,
                           () -> locks.exclusively(AuthzGraphUtil.authzApplication(organizationId, applicationId),
                                                   () -> storeProvisioner.release(organizationId, applicationId))))
                .task(task("Delete the application", "trash-2", participant,
                           () -> applicationRepository.deleteByIdSync(applicationId, organizationId)));
    }

    private JobDefinition projectDeleteJob(Project project, OrganizationParticipant participant) {
        String organizationId = project.getOrganizationId();
        String projectId = project.getId();
        JobDefinition ret = JobDefinition.create("Delete project " + project.getName())
                // one name for every project, as for applications
                .name("project-delete")
                .version("1")
                .exclusive()
                .task(task("Close the project", "lock", participant,
                           () -> projectRepository.markDeleting(projectId, organizationId)))
                .task(task("Remove the deployment", "rocket", participant,
                           () -> requestDeploymentRemoval(projectId, organizationId)))
                .task(task("Delete named queries", "file-search", participant,
                           () -> deleteNamedQueries(pageable -> namedQueriesDefinitionService.findAllForProject(projectId, pageable))))
                .task(task("Delete entity definitions and their data", "database", participant,
                           // the project's migrations act on this data, so the record of them goes with it. The
                           // definitions are read from the repository: the service lists those the participant may
                           // read, and one administering the project alone reads none of them
                           () -> deleteMigrationHistory(organizationId, projectId)
                                   .compose(v -> forEachPage(pageable -> entityDefinitionRepository.findAllForProject(projectId, organizationId, pageable),
                                                             this::deleteEntityDefinitions))))
                .task(task("Delete service directory entries", "book-open", participant,
                           () -> serviceDirectoryEntryRepository.deleteAllForProject(projectId, organizationId)))
                .task(task("Delete alerts", "bell", participant,
                           () -> alertRepository.deleteAllForProject(projectId, organizationId)))
                .task(task("Delete earlier job runs", "history", participant,
                           () -> deleteEndedJobRuns(new JobRunFilter().setOrganizationId(organizationId).setProjectId(projectId))));
        if (project.getRepoHost() == RepoHostType.GITEA) {
            ret.task(task("Delete the repository", "git-branch", participant, () -> deleteGiteaRepository(project)));
        }
        return ret.task(task("Delete the project", "trash-2", participant,
                             () -> deleteProjectRecord(organizationId, projectId)));
    }

    private Future<Void> deleteGiteaRepository(Project project) {
        return giteaProjectRepoService
                .map(service -> service.deleteRepository(project))
                .orElseGet(() -> Future.failedFuture(new IllegalStateException(
                        "The repository of project " + project.getId() + " is on Gitea, which this server is not configured for")));
    }

    // The project leaves the graph with every grant made on it while no caller creates a project of its id, so a
    // project created again under the id starts with none
    private Future<Void> deleteProjectRecord(String organizationId, String projectId) {
        String object = AuthzGraphUtil.authzObject(organizationId, new Resource(ProjectService.RESOURCE_TYPE, projectId));
        return locks.exclusively(object, () -> projectRepository.deleteByIdSync(projectId, organizationId)
                                                                .compose(v -> relationships.removeObject(AuthzStoreService.SYSTEM, object)));
    }

    // A run executes on a context of its own, which binds no participant, and the services the tasks call authorize
    // the bound one
    private Task<CompletableFuture<Void>> task(String description,
                                               String icon,
                                               OrganizationParticipant participant,
                                               Supplier<Future<Void>> work) {
        return Tasks.fromCallable(description, () -> securityContext.callAs(participant, () -> work.get().toCompletionStage()))
                    .icon(icon);
    }

    // Returned by its task rather than run by it, so the run executes each project's job as steps of its own
    private JobDefinition projectDeleteJobs(Application application, OrganizationParticipant participant) {
        List<Project> projects = CursorPaging.readAll(pageable -> projectRepository.findAllForApplication(application.getId(), application.getOrganizationId(), pageable),
                                                      PAGE_SIZE, Sort.by("id"))
                                             .await();
        JobDefinition ret = null;
        if (!projects.isEmpty()) {
            ret = JobDefinition.create("Delete the application's projects");
            for (Project project : projects) {
                ret.jobDefinition(projectDeleteJob(project, participant));
            }
        }
        return ret;
    }

    // The deployment's removal is intent: its worker, in the system plane, asks for the removal of the microservice
    // and UI deployments, stops the workloads, removes the machines and deletes the records with their workloads'
    // records and logs, which a job of the management plane cannot reach itself
    private Future<Void> requestDeploymentRemoval(String projectId, String organizationId) {
        return projectDeploymentRepository.findById(projectId, organizationId)
                .compose(deployment -> deployment == null
                        ? Future.succeededFuture()
                        : projectDeploymentRepository.requestDeletion(projectId, organizationId, "deletion of project " + projectId));
    }

    private <T> Future<Void> forEachPage(Function<CursorPageable, Future<Page<T>>> listing, Function<List<T>, Future<Void>> action) {
        return CursorPaging.forEachPage(listing, PAGE_SIZE, Sort.by("id"), action);
    }

    private Future<Void> markDeleting(List<Project> projects, String organizationId) {
        return Future.all(projects.stream()
                                  .map(project -> projectRepository.markDeleting(project.getId(), organizationId))
                                  .toList())
                     .mapEmpty();
    }

    private Future<Void> deleteUseData(ApplicationKey application) {
        String applicationId = application.applicationId();
        String organizationId = application.organizationId();
        // a view is a watched record, which is deleted by id once every write to it is entered in the change log
        return forEachPage(pageable -> useViewRepository.findAllForApplication(application, pageable),
                           views -> Future.all(views.stream()
                                                    .map(view -> useViewRepository.deleteByIdSync(view.getId()))
                                                    .toList())
                                          .mapEmpty())
                .compose(v -> useViewHistoryRepository.deleteAllForApplication(applicationId, organizationId))
                .compose(v -> useConversationRepository.deleteAllForApplication(applicationId, organizationId))
                .compose(v -> useConversationReviewRepository.deleteAllForApplication(applicationId, organizationId))
                .compose(v -> useTurnTranscriptRepository.deleteAllForApplication(applicationId, organizationId))
                .compose(v -> usePreferenceRepository.deleteAllForApplication(applicationId, organizationId));
    }

    // A run still executing is left, which keeps the run this task is part of
    private Future<Void> deleteEndedJobRuns(JobRunFilter filter) {
        return forEachPage(pageable -> jobRunRepository.findAllMatching(filter, pageable),
                           runs -> jobRunRepository.deleteRuns(runs.stream()
                                                                   .filter(run -> run.getStatus() != ExecutionStatus.RUNNING)
                                                                   .map(JobRun::getId)
                                                                   .toList()));
    }

    private Future<Void> deleteNamedQueries(Function<CursorPageable, Future<Page<NamedQueriesDefinition>>> listing) {
        return forEachPage(listing, definitions -> Future.all(definitions.stream()
                                                                         .map(definition -> namedQueriesDefinitionService.deleteByIdSync(definition.getId()))
                                                                         .toList())
                                                         .mapEmpty());
    }

    private Future<Void> deleteMigrationHistory(String organizationId, String projectId) {
        return KinoticUtil.toFuture(migrationExecutor.deleteProjectMigrationHistory(organizationId, projectId));
    }

    private Future<Void> deleteEntityDefinitions(List<EntityDefinition> definitions) {
        return Future.all(definitions.stream().map(this::deleteEntityDefinition).toList()).mapEmpty();
    }

    private Future<Void> deleteEntityDefinition(EntityDefinition entityDefinition) {
        String id = entityDefinition.getId();
        // unpublishing removes the index or data stream holding the definition's data, which the definition's delete requires
        Future<Void> unpublished = entityDefinition.isPublished()
                ? entityDefinitionService.unPublish(id).recover(error -> requireUnpublished(entityDefinition, error))
                : Future.succeededFuture();
        return unpublished.compose(v -> entityDefinitionService.deleteByIdSync(id));
    }

    // Another delete can reach the definition first, a project's alongside its application's, and an unpublish of
    // a definition that is gone or unpublished fails although the state this step asks for holds
    private Future<Void> requireUnpublished(EntityDefinition entityDefinition, Throwable error) {
        return entityDefinitionRepository.findById(entityDefinition.getId(), entityDefinition.getOrganizationId())
                                         .compose(current -> current == null || !current.isPublished()
                                                 ? Future.succeededFuture()
                                                 : Future.failedFuture(error));
    }
}
