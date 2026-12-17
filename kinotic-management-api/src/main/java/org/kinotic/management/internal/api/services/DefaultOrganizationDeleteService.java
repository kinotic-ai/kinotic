package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.management.api.services.OrganizationDeleteService;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DefaultOrganizationDeleteService implements OrganizationDeleteService {

    private final OrganizationService organizationService;
    private final DeleteJobRunner deleteJobRunner;
    private final SecurityContext securityContext;

    @Override
    public Future<JobRun> startDelete(String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        SystemParticipant caller = securityContext.requireParticipant(SystemParticipant.class);
        return organizationService.findById(organizationId)
                                  .compose(organization -> organization == null
                                          ? Future.succeededFuture()
                                          : deleteJobRunner.startOrganizationDelete(organization, actingIn(organizationId, caller)));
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
