package org.kinotic.system.internal.api.services;

import io.vertx.core.Context;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.kinotic.management.api.model.Project;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.InviteService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.grind.api.model.ExclusiveJobRunningException;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.grind.api.services.JobService;
import org.kinotic.management.api.services.OrganizationDeletionJobDefinitionFactory;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.model.PendingInviteSummary;
import org.kinotic.management.api.model.deployment.UiDeployment;
import org.kinotic.management.api.repositories.UiDeploymentRepository;
import org.kinotic.system.api.services.SystemOrganizationService;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultSystemOrganizationService implements SystemOrganizationService {

    private final ApplicationRepository applicationRepository;
    private final ProjectRepository projectRepository;
    private final UiDeploymentRepository uiDeploymentRepository;
    private final ParticipantIdentityService identityService;
    private final InviteService inviteService;
    private final OrganizationService organizationService;
    private final OrganizationDeletionJobDefinitionFactory deletionJobDefinitionFactory;
    private final JobService jobService;
    private final JobRunRepository jobRunRepository;
    private final SecurityContext securityContext;
    private final Vertx vertx;

    @Override
    public Future<Page<Organization>> findOrganizations(Pageable pageable) {
        return organizationService.findAll(pageable);
    }

    @Override
    public Future<Page<Organization>> searchOrganizations(String searchText, Pageable pageable) {
        return organizationService.search(searchText, pageable);
    }

    @Override
    public Future<Organization> findOrganizationById(String organizationId) {
        return organizationService.findById(organizationId);
    }

    @Override
    public Future<Long> countOrganizations() {
        return organizationService.count();
    }

    @Override
    public Future<Page<Application>> findApplications(String organizationId, Pageable pageable) {
        return applicationRepository.findAll(organizationId, pageable);
    }

    @Override
    public Future<Page<Project>> findProjects(String organizationId, Pageable pageable) {
        return projectRepository.findAll(organizationId, pageable);
    }

    @Override
    public Future<List<UiDeployment>> findApplicationUiDeployments(String organizationId, String applicationId) {
        return uiDeploymentRepository.findAllForApplication(new ApplicationKey(organizationId, applicationId));
    }

    @Override
    public Future<List<UiDeployment>> findProjectUiDeployments(String organizationId, String projectId) {
        return uiDeploymentRepository.findAllForProject(projectId, organizationId);
    }

    @Override
    public Future<Page<OrganizationParticipantIdentity>> findMembers(String organizationId, Pageable pageable) {
        return identityService.findOrganizationUsers(organizationId, pageable);
    }

    @Override
    public Future<Page<OrganizationParticipantIdentity>> searchMembers(String searchText, String organizationId, Pageable pageable) {
        return identityService.searchOrganizationUsers(searchText, organizationId, pageable);
    }

    @Override
    public Future<Page<ApplicationParticipantIdentity>> findApplicationUsers(String organizationId,
                                                              String applicationId,
                                                              Pageable pageable) {
        return identityService.findApplicationUsers(organizationId, applicationId, pageable);
    }

    @Override
    public Future<Page<ApplicationParticipantIdentity>> searchApplicationUsers(String searchText,
                                                                String organizationId,
                                                                String applicationId,
                                                                Pageable pageable) {
        return identityService.searchApplicationUsers(searchText, organizationId, applicationId, pageable);
    }

    @Override
    public Future<Page<PendingInviteSummary>> findPendingInvites(String organizationId,
                                                                 String applicationId,
                                                                 Pageable pageable) {
        return inviteService.findPendingInvites(organizationId, applicationId, pageable)
                            .map(page -> page.map(PendingInviteSummary::from));
    }

    @Override
    public Future<JobRun> startOrganizationDelete(String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        SystemParticipant caller = securityContext.requireParticipant(SystemParticipant.class);
        return organizationService.findById(organizationId)
                                  .compose(organization -> organization == null
                                          ? Future.succeededFuture()
                                          : startDeletion(organization, actingIn(organizationId, caller)));
    }

    private Future<JobRun> startDeletion(Organization organization, OrganizationParticipant participant) {
        Context context = vertx.getOrCreateContext();
        // owned by the system, so a new organization that takes the id sees nothing of the run
        JobRunHandle handle = jobService.run(deletionJobDefinitionFactory.createOrganizationJobDefinition(organization, participant),
                                             JobOwner.system());
        String jobRunId = handle.getJobRunId();
        // the subscription is what starts the run, and its outcome is recorded on the run; a refusal reaches the
        // caller through the first event below
        handle.completion().onFailure(error -> {
            if (!(error instanceof ExclusiveJobRunningException)) {
                log.warn("Run {} deleting organization {} failed", jobRunId, organization.getId(), error);
            }
        });
        // the run and its PENDING task records are written before its first event is emitted
        return Future.fromCompletionStage(handle.getEvents().next().toFuture(), context)
                     .compose(firstEvent -> jobRunRepository.findRun(jobRunId));
    }

    // The services the tasks call authorize a participant of the organization they act on, so the system user acts
    // in the organization under its own id
    private static OrganizationParticipant actingIn(String organizationId, SystemParticipant caller) {
        return DefaultOrganizationParticipant.builder()
                                             .id(caller.getId())
                                             .organizationId(organizationId)
                                             .metadata(caller.getMetadata())
                                             .roles(caller.getRoles())
                                             .build();
    }
}
