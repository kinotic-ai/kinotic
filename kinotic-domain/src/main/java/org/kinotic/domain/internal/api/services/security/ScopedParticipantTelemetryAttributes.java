package org.kinotic.domain.internal.api.services.security;

import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.AttributesBuilder;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantTelemetryAttributes;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.utils.DomainUtil;

/**
 * The telemetry attributes of Kinotic OS's participants: the organization and the application of the participant's
 * scope, each when the scope has one. A system participant has neither.
 */
public class ScopedParticipantTelemetryAttributes implements ParticipantTelemetryAttributes {

    @Override
    public Attributes of(Participant participant) {
        AttributesBuilder ret = Attributes.builder();
        if (participant instanceof ScopedParticipant scopedParticipant) {
            ParticipantScope scope = scopedParticipant.getScope();
            if (scope.organizationId() != null) {
                ret.put(DomainUtil.ORGANIZATION_ID_ATTRIBUTE, scope.organizationId());
            }
            if (scope.applicationId() != null) {
                ret.put(DomainUtil.APPLICATION_ID_ATTRIBUTE, scope.applicationId());
            }
        }
        return ret.build();
    }
}
