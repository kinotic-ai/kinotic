package org.kinotic.domain.internal.api.services.security;

import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.AttributesBuilder;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantTelemetryAttributes;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;

/**
 * The telemetry attributes of Kinotic OS's participants: the layer of the participant's scope, the organization and
 * the application of that scope, each when the scope has one, and a delegate's {@code DelegateType}. A system
 * participant has neither scope id.
 */
@Component
public class ScopedParticipantTelemetryAttributes implements ParticipantTelemetryAttributes {

    @Override
    public Attributes of(Participant participant) {
        AttributesBuilder ret = Attributes.builder();
        if (participant instanceof ScopedParticipant scopedParticipant) {
            ParticipantScope scope = scopedParticipant.getScope();
            ret.put(DomainUtil.PARTICIPANT_SCOPE_ATTRIBUTE, layerOf(scope));
            if (scope.organizationId() != null) {
                ret.put(DomainUtil.ORGANIZATION_ID_ATTRIBUTE, scope.organizationId());
            }
            if (scope.applicationId() != null) {
                ret.put(DomainUtil.APPLICATION_ID_ATTRIBUTE, scope.applicationId());
            }
        }
        String delegateType = participant.getMetadata() != null
                ? participant.getMetadata().get(DomainUtil.DELEGATE_TYPE_METADATA_KEY) : null;
        if (delegateType != null) {
            ret.put(DomainUtil.DELEGATE_TYPE_ATTRIBUTE, delegateType);
        }
        return ret.build();
    }

    private static String layerOf(ParticipantScope scope) {
        String ret;
        if (scope.applicationId() != null) {
            ret = "application";
        } else if (scope.organizationId() != null) {
            ret = "organization";
        } else {
            ret = "system";
        }
        return ret;
    }
}
