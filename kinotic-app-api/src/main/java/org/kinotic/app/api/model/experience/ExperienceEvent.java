package org.kinotic.app.api.model.experience;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One event of a chat turn with the Kinotic assistant.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExperienceEvent {

    private ExperienceEventType type;

    /**
     * The reply chunk or the error message.
     */
    private String text;

    /**
     * When the event happened, in epoch milliseconds.
     */
    private long timestamp;

    public static ExperienceEvent text(String text) {
        return new ExperienceEvent(ExperienceEventType.TEXT, text, System.currentTimeMillis());
    }

    public static ExperienceEvent error(String text) {
        return new ExperienceEvent(ExperienceEventType.ERROR, text, System.currentTimeMillis());
    }
}
