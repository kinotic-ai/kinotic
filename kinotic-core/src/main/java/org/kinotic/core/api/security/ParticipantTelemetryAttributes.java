package org.kinotic.core.api.security;

import io.opentelemetry.api.common.Attributes;

/**
 * Derives the telemetry attributes that identify where an authenticated {@link Participant} belongs. Each server's
 * participant model supplies one, and every service invocation a participant makes carries the attributes it derives
 * on its span.
 */
@FunctionalInterface
public interface ParticipantTelemetryAttributes {

    /**
     * Derives the span attributes for the given participant.
     *
     * @param participant the authenticated participant
     * @return the participant's attributes, empty when there are none to add
     */
    Attributes of(Participant participant);
}
