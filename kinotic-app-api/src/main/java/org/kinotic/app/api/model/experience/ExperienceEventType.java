package org.kinotic.app.api.model.experience;

/**
 * What an {@link ExperienceEvent} reports.
 */
public enum ExperienceEventType {
    /**
     * A chunk of the assistant's reply, to append to what came before it.
     */
    TEXT,
    /**
     * The turn failed; the event's text says why.
     */
    ERROR
}
