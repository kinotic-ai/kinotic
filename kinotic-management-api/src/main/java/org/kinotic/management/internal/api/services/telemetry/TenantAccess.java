package org.kinotic.management.internal.api.services.telemetry;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.kinotic.management.api.model.telemetry.TelemetryTenant;
import org.springframework.stereotype.Component;

/**
 * Decides which telemetry tenant a caller may read. Every organization's workload logs,
 * traces, and metrics live in a tenant named by the organization id, and the system's own
 * in {@link TelemetryTenant#SYSTEM}; an organization participant reads its own organization's
 * tenant alone, a system participant any.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantAccess {

    private final SecurityContext securityContext;

    /**
     * The participant making the current call.
     *
     * @throws IllegalStateException when the calling Vert.x context carries no participant
     */
    public Participant currentParticipant() {
        Participant participant = securityContext.currentParticipant();
        if (participant == null) {
            throw new IllegalStateException("No Participant is bound to the current Vert.x context");
        }
        return participant;
    }

    /**
     * Whether the participant may read the given organization's telemetry: a system participant reads any, an
     * organization participant its own organization's.
     *
     * @param participant    the caller
     * @param organizationId the organization whose telemetry is wanted, or null for the system's
     */
    public boolean mayRead(Participant participant, String organizationId) {
        return participant instanceof SystemParticipant
                || participant instanceof OrganizationParticipant op && op.getOrganizationId().equals(organizationId);
    }

    /**
     * The tenant holding the given organization's telemetry — the system's when it has none —
     * provided the participant may read it.
     *
     * @param participant    the caller
     * @param organizationId the organization whose telemetry is wanted, or null for the system's
     * @return the tenant to query
     * @throws AuthorizationException when the participant may not read that tenant
     */
    public String readableTenant(Participant participant, String organizationId) {
        if (!mayRead(participant, organizationId)) {
            // Log the mismatch server-side; surface only a generic message to the caller
            log.error("Possibly malicious request refused, the portal never sends it: a participant of organization {} asked for the telemetry of organization {}",
                      participant instanceof OrganizationParticipant op ? op.getOrganizationId() : null, KinoticUtil.singleLine(organizationId));
            throw new AuthorizationException("Access denied");
        }
        return TelemetryTenant.of(organizationId);
    }
}
