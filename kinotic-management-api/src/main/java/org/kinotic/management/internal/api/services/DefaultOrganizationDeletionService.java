package org.kinotic.management.internal.api.services;

import io.vertx.core.Context;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.grind.api.model.ExclusiveJobRunningException;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.grind.api.services.JobService;
import org.kinotic.management.api.services.OrganizationDeletionService;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultOrganizationDeletionService implements OrganizationDeletionService {

    private final OrganizationService organizationService;
    private final OrganizationDeletionJobDefinitionFactory jobDefinitionFactory;
    private final JobService jobService;
    private final JobRunRepository jobRunRepository;
    private final SecurityContext securityContext;
    private final Vertx vertx;

    @Override
    public Future<JobRun> startDelete(String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        SystemParticipant caller = securityContext.requireParticipant(SystemParticipant.class);
        return organizationService.findById(organizationId)
                                  .compose(organization -> organization == null
                                          ? Future.succeededFuture()
                                          : start(organization, actingIn(organizationId, caller)));
    }

    private Future<JobRun> start(Organization organization, OrganizationParticipant participant) {
        Context context = vertx.getOrCreateContext();
        // owned by the system, so a new organization that takes the id sees nothing of the run
        JobRunHandle handle = jobService.run(jobDefinitionFactory.createOrganizationJobDefinition(organization, participant),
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
