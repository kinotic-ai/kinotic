package org.kinotic.management.internal.api.services;

import io.vertx.core.Context;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.crud.CursorPageable;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.MetaAdClick;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.OrganizationActivity;
import org.kinotic.domain.api.model.OrganizationSignUp;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.NamedQueriesDefinition;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.FeatureFlagRepository;
import org.kinotic.domain.api.repositories.OrganizationActivityRepository;
import org.kinotic.domain.api.repositories.OrganizationActivitySnapshotRepository;
import org.kinotic.domain.api.repositories.MetaSignUpAttributionRepository;
import org.kinotic.domain.api.repositories.OrganizationSignUpRepository;
import org.kinotic.domain.api.repositories.ServiceDirectoryEntryRepository;
import org.kinotic.domain.api.repositories.TenantRepository;
import org.kinotic.domain.api.repositories.WatchEventRepository;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.services.OrganizationDnsRecordProvisioner;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.ee.repositories.UseConversationRepository;
import org.kinotic.domain.api.ee.repositories.UseBuildSpendRepository;
import org.kinotic.domain.api.ee.repositories.UseConversationReviewRepository;
import org.kinotic.domain.api.ee.repositories.UseMessageCountRepository;
import org.kinotic.domain.api.ee.repositories.UseTurnTranscriptRepository;
import org.kinotic.domain.api.ee.repositories.UsePreferenceRepository;
import org.kinotic.domain.api.ee.repositories.UseViewHistoryRepository;
import org.kinotic.domain.api.repositories.UseViewRepository;
import org.kinotic.domain.api.services.security.ApplicationSignUpService;
import org.kinotic.domain.api.services.security.InviteService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.services.security.PasswordConfigurationService;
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
import org.kinotic.management.api.services.OrganizationDeleteService;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.management.api.services.github.GitHubAppInstallationService;
import org.kinotic.management.internal.api.services.gitea.GiteaProjectRepoService;
import org.kinotic.sql.executor.MigrationExecutor;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Deletes an organization, an application or a project with everything kept for it, each as a job run its
 * organization can follow.
 * Each task of a job deletes what is left of its part, so a run started after one that failed continues where that
 * one stopped.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteJobRunner {

    // how many projects, named query definitions or entity definitions a task reads at a time
    private static final int PAGE_SIZE = 50;

    private final OrganizationService organizationService;
    private final ApplicationRepository applicationRepository;
    private final ProjectRepository projectRepository;
    private final AlertRepository alertRepository;
    private final OrganizationActivityRepository organizationActivityRepository;
    private final OrganizationSignUpRepository organizationSignUpRepository;
    private final MetaSignUpAttributionRepository metaSignUpAttributionRepository;
    private final OrganizationDnsRecordProvisioner dnsRecordProvisioner;
    private final WatchEventRepository watchEventRepository;
    private final OrganizationActivitySnapshotRepository snapshotRepository;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final ParticipantIdentityService identityService;
    private final InviteService inviteService;
    private final ApplicationSignUpService applicationSignUpService;
    private final InviteEmailTemplateService inviteEmailTemplateService;
    private final OidcConfigurationService oidcConfigurationService;
    private final PasswordConfigurationService passwordConfigurationService;
    private final TenantRepository tenantRepository;
    private final FeatureFlagService featureFlagService;
    private final FeatureFlagRepository featureFlagRepository;
    private final UseViewRepository useViewRepository;
    private final UseViewHistoryRepository useViewHistoryRepository;
    private final UseConversationRepository useConversationRepository;
    private final UseConversationReviewRepository useConversationReviewRepository;
    private final UseTurnTranscriptRepository useTurnTranscriptRepository;
    private final UsePreferenceRepository usePreferenceRepository;
    private final UseMessageCountRepository useMessageCountRepository;
    private final UseBuildSpendRepository useBuildSpendRepository;
    private final GitHubAppInstallationService gitHubAppInstallationService;
    private final NamedQueriesDefinitionService namedQueriesDefinitionService;
    private final EntityDefinitionService entityDefinitionService;
    private final MigrationExecutor migrationExecutor;
    private final ServiceDirectoryEntryRepository serviceDirectoryEntryRepository;
    private final WorkloadRemovalService workloadRemovalService;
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
     * and logs of the workloads that ran for it and have ended; its earlier job runs that have ended; and last the
     * application itself.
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
        return start(jobService.run(applicationDeleteJob(application, participant), applicationOwner(application)),
                     "application " + application.getId());
    }

    /**
     * Starts the job that deletes {@code organization}, owned by the system, and answers once the run is recorded,
     * while it executes. The run first deletes the invitations into the organization and its
     * applications, so none can be accepted, and the users, machines and delegates of the organization and of its
     * applications, ending the connections they hold. It then marks every application and its projects as being
     * deleted and deletes each application as {@link #deleteApplication} deletes one, as steps of the same run.
     * Last it deletes the organization's sign-in providers; its feature flags; the conversations with their reviews
     * and turn transcripts, the preferences, the message counts and the build spend the User Specific Experience
     * kept for its members; its Meta sign-up attribution; its GitHub link; its alerts; the organization the system's
     * Gitea keeps for its repositories, when the system hosts repositories there; its sites' DNS records; its
     * deployment history; its earlier job runs that have ended; and the organization itself, then whatever a request
     * already under way wrote under its id during the delete. The run outlives the organization as the system's
     * record of the delete. The organization's GitHub account keeps the Kinotic
     * GitHub App installed.
     * <p>
     * The system's customer insights keep the organization's activity, sign-up and daily snapshots under an id that
     * names nothing, marked as deleted and without the organization's name, its founder's name and email, or Meta's
     * id of the click that brought the founder.
     *
     * @param organization the organization to delete
     * @param participant  the participant of the organization every task acts as
     * @return a future completed with the run, or failed with an {@link ExclusiveJobRunningException} while a run
     *         is deleting the organization
     */
    public Future<JobRun> startOrganizationDelete(Organization organization, OrganizationParticipant participant) {
        // owned by the system, so a new organization that takes the id sees nothing of the run
        return start(jobService.run(organizationDeleteJob(organization, participant), JobOwner.system()),
                     "organization " + organization.getId());
    }

    /**
     * Runs the job that deletes {@code project}, owned by the project's application for the project. It first marks
     * the project as being deleted, so writes for it are refused, and asks for the removal of its deployment, which
     * the deployment's worker carries out, deleting the records and logs of the deployment's workloads with it. It
     * then deletes the project's named queries, the history of the migrations applied to it, its entity definitions
     * with their data, its service directory entries, its earlier job runs that have ended, its repository when the
     * system's Gitea hosts it, and last the project itself. A repository on GitHub is the organization's own and stays.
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

    private Future<JobRun> start(JobRunHandle handle, String subject) {
        Context context = vertx.getOrCreateContext();
        String jobRunId = handle.getJobRunId();
        // the subscription is what starts the run, and its outcome is recorded on the run; a refusal reaches the
        // caller through the first event below
        handle.completion().onFailure(error -> {
            if (!(error instanceof ExclusiveJobRunningException)) {
                log.warn("Run {} deleting {} failed", jobRunId, subject, error);
            }
        });
        // the run and its PENDING task records are written before its first event is emitted
        return Future.fromCompletionStage(handle.getEvents().next().toFuture(), context)
                     .compose(firstEvent -> jobRunRepository.findRun(jobRunId));
    }

    private Future<Void> run(JobDefinition definition, JobOwner owner) {
        Context context = vertx.getOrCreateContext();
        // the run completes on its own thread
        return Future.fromCompletionStage(jobService.run(definition, owner).completion().toCompletionStage(), context);
    }

    private JobDefinition organizationDeleteJob(Organization organization, OrganizationParticipant participant) {
        String organizationId = organization.getId();
        JobDefinition ret = JobDefinition.create("Delete organization " + organization.getName())
                // a name of each organization's own, as the run is the system's and exclusive by its name
                .name(OrganizationDeleteService.jobNameOf(organizationId))
                .version("1")
                .exclusive()
                // the invitations and identities go first, so nobody is left to accept an invitation, sign in or
                // hold a connection, and nothing new is made for the organization while the rest of the run deletes it
                .task(task("Delete invitations", "mail", participant,
                           () -> inviteService.deletePendingInvites(organizationId)))
                .task(task("Delete members, users, machines and delegates", "users", participant,
                           () -> identityService.deleteAllForOrganization(organizationId)))
                .task(task("Close the applications", "lock", participant,
                           () -> forEachPage(pageable -> applicationRepository.findAll(organizationId, pageable),
                                             applications -> Future.all(applications.stream()
                                                                                    .map(application -> closeApplication(new ApplicationKey(organizationId, application.getId())))
                                                                                    .toList())
                                                                   .mapEmpty())))
                .task(Tasks.fromCallable("Delete applications", () -> applicationDeleteJobs(organization, participant))
                           .icon("layout-grid"))
                // the members are gone, so no member is left who signs in by one of these alone
                .task(task("Delete sign-in providers", "key-round", participant,
                           () -> oidcConfigurationService.deleteAllForOrganization(organizationId)
                                                         .compose(v -> passwordConfigurationService.deleteAllForOrganization(organizationId))))
                .task(task("Delete feature flags", "toggle-right", participant,
                           () -> featureFlagRepository.deleteAllForOrganization(organizationId)))
                .task(task("Delete User Specific Experience data", "sparkles", participant,
                           () -> deleteOrganizationUseData(organizationId)))
                .task(task("Delete the Meta sign-up attribution", "megaphone", participant,
                           () -> metaSignUpAttributionRepository.deleteByIdSync(organizationId)))
                .task(task("Delete the GitHub link", "link", participant, gitHubAppInstallationService::unlink))
                .task(task("Delete alerts", "bell", participant,
                           () -> alertRepository.deleteAllForOrganization(organizationId)));
        // the projects' jobs above deleted the repositories it held
        giteaProjectRepoService.ifPresent(gitea -> ret.task(task("Delete the Gitea organization", "git-branch", participant,
                                                                 () -> gitea.deleteOrganization(organizationId))));
        return ret.task(task("Delete the sites' DNS records", "globe", participant,
                             () -> dnsRecordProvisioner.remove(organizationId)))
                  .task(task("Delete the deployment history", "history", participant,
                             () -> watchEventRepository.deleteAllUnder(organizationId)))
                  .task(task("Delete earlier job runs", "history", participant,
                             () -> deleteEndedJobRuns(new JobRunFilter().setOrganizationId(organizationId))))
                  // before the organization is deleted, so a failed run can be started again to finish it
                  .task(task("Anonymize the customer insights", "user-x", participant,
                             () -> anonymizeInsights(organizationId)))
                  .task(task("Delete the organization", "trash-2", participant,
                             () -> organizationService.deleteByIdSync(organizationId)))
                  // a write that another server, an invitation's acceptance or the activity rollup started before the
                  // organization was deleted can land after the steps above; the rollup removes its own write that
                  // lands after this step
                  .task(task("Delete what was written during the delete", "eraser", participant,
                             () -> inviteService.deletePendingInvites(organizationId)
                                     .compose(v -> identityService.deleteAllForOrganization(organizationId))
                                     .compose(v -> deleteOrganizationUseData(organizationId))
                                     .compose(v -> organizationActivityRepository.deleteByIdSync(organizationId))
                                     .compose(v -> snapshotRepository.deleteAllForOrganization(organizationId))
                                     .compose(v -> watchEventRepository.deleteAllUnder(organizationId))
                                     .compose(v -> deleteEndedJobRuns(new JobRunFilter().setOrganizationId(organizationId)))));
    }

    private Future<Void> deleteOrganizationUseData(String organizationId) {
        return useConversationRepository.deleteAllForOrganization(organizationId)
                                        .compose(v -> useConversationReviewRepository.deleteAllForOrganization(organizationId))
                                        .compose(v -> useTurnTranscriptRepository.deleteAllForOrganization(organizationId))
                                        .compose(v -> usePreferenceRepository.deleteAllForOrganization(organizationId))
                                        .compose(v -> useMessageCountRepository.deleteAllForOrganization(organizationId))
                                        .compose(v -> useBuildSpendRepository.deleteAllForOrganization(organizationId));
    }

    // The oldest organizations' ids are the slug of their name, and the system's run of the delete names the
    // organization under its id, so what the insights keep moves to an id that names nothing. The organization's own
    // records are marked with that id and stripped first, then copied and deleted, the snapshots before the records
    // that carry the mark, so a run started again after a failure moves what is left under the same id.
    private Future<Void> anonymizeInsights(String organizationId) {
        Date deleted = new Date();
        Future<OrganizationActivity> activityRead = organizationActivityRepository.findById(organizationId);
        Future<OrganizationSignUp> signUpRead = organizationSignUpRepository.findById(organizationId);
        return Future.all(activityRead, signUpRead).compose(read -> {
            OrganizationActivity activity = activityRead.result();
            OrganizationSignUp signUp = signUpRead.result();
            String marked = activity != null && activity.getAnonymizedAs() != null ? activity.getAnonymizedAs()
                    : signUp != null ? signUp.getAnonymizedAs() : null;
            String anonymousId = marked != null ? marked : "deleted-" + UUID.randomUUID();
            Future<Void> ret = Future.succeededFuture();
            if (activity != null) {
                ret = ret.compose(v -> organizationActivityRepository.saveSync(activity.setOrganizationName(null)
                                                                                       .setFounderEmail(null)
                                                                                       .setFounderName(null)
                                                                                       .setMetaAdClick(withoutClickId(activity.getMetaAdClick()))
                                                                                       .setActive(false)
                                                                                       .setDeleted(activity.getDeleted() != null ? activity.getDeleted() : deleted)
                                                                                       .setAnonymizedAs(anonymousId))
                                                                         .mapEmpty());
            }
            if (signUp != null) {
                ret = ret.compose(v -> organizationSignUpRepository.saveSync(signUp.setMetaAdClick(withoutClickId(signUp.getMetaAdClick()))
                                                                                   .setAnonymizedAs(anonymousId))
                                                                     .mapEmpty());
            }
            ret = ret.compose(v -> forEachPage(pageable -> snapshotRepository.findSince(organizationId, new Date(0), pageable),
                                               snapshots -> Future.all(snapshots.stream()
                                                                                .map(snapshot -> snapshotRepository.record(
                                                                                        // an id is <organization id>:<day>
                                                                                        snapshot.setId(anonymousId + snapshot.getId().substring(organizationId.length()))
                                                                                                .setOrganizationId(anonymousId)))
                                                                                .toList())
                                                                  .mapEmpty()))
                     .compose(v -> snapshotRepository.deleteAllForOrganization(organizationId));
            if (activity != null) {
                ret = ret.compose(v -> organizationActivityRepository.saveSync(activity.setId(anonymousId).setAnonymizedAs(null)))
                         .compose(saved -> organizationActivityRepository.deleteByIdSync(organizationId));
            }
            if (signUp != null) {
                ret = ret.compose(v -> organizationSignUpRepository.saveSync(signUp.setId(anonymousId).setAnonymizedAs(null)))
                         .compose(saved -> organizationSignUpRepository.deleteByIdSync(organizationId));
            }
            return ret;
        });
    }

    // the ad ids stay, so the organization is still counted under the ad that brought it
    private static MetaAdClick withoutClickId(MetaAdClick click) {
        return click != null ? click.setClickId(null) : null;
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
                .task(task("Close the application", "lock", participant,
                           () -> closeApplication(new ApplicationKey(organizationId, applicationId))))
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
                           () -> forEachPage(pageable -> entityDefinitionService.findAllForApplication(applicationId, pageable),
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
                           // the project's migrations act on this data, so the record of them goes with it
                           () -> deleteMigrationHistory(organizationId, projectId)
                                   .compose(v -> forEachPage(pageable -> entityDefinitionService.findAllForProject(projectId, pageable),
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
                             () -> projectRepository.deleteByIdSync(projectId, organizationId)));
    }

    private Future<Void> deleteGiteaRepository(Project project) {
        return giteaProjectRepoService
                .map(service -> service.deleteRepository(project))
                .orElseGet(() -> Future.failedFuture(new IllegalStateException(
                        "The repository of project " + project.getId() + " is on Gitea, which this server is not configured for")));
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

    // Returned by its task rather than run by it, so the run executes each application's job as steps of its own
    private JobDefinition applicationDeleteJobs(Organization organization, OrganizationParticipant participant) {
        List<Application> applications = CursorPaging.readAll(pageable -> applicationRepository.findAll(organization.getId(), pageable),
                                                              PAGE_SIZE, Sort.by("id"))
                                                     .await();
        JobDefinition ret = null;
        if (!applications.isEmpty()) {
            ret = JobDefinition.create("Delete the organization's applications");
            for (Application application : applications) {
                ret.jobDefinition(applicationDeleteJob(application, participant));
            }
        }
        return ret;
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

    // The projects are marked with the application, so no write is taken for one whose own job, further down the
    // run, has yet to mark it
    private Future<Void> closeApplication(ApplicationKey application) {
        return applicationRepository.markDeleting(application)
                                    .compose(v -> forEachPage(pageable -> projectRepository.findAllForApplication(application.applicationId(), application.organizationId(), pageable),
                                                              projects -> markDeleting(projects, application.organizationId())));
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
                ? entityDefinitionService.unPublish(id).recover(error -> requireUnpublished(id, error))
                : Future.succeededFuture();
        return unpublished.compose(v -> entityDefinitionService.deleteByIdSync(id));
    }

    // Another delete can reach the definition first, a project's alongside its application's, and an unpublish of
    // a definition that is gone or unpublished fails although the state this step asks for holds
    private Future<Void> requireUnpublished(String entityDefinitionId, Throwable error) {
        return entityDefinitionService.findById(entityDefinitionId)
                                      .compose(current -> current == null || !current.isPublished()
                                              ? Future.succeededFuture()
                                              : Future.failedFuture(error));
    }
}
