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
     * The reply chunk, status line or error message, or null for {@link ExperienceEventType#APPROVAL_REQUIRED}
     * and {@link ExperienceEventType#VIEW}.
     */
    private String text;

    /**
     * The action waiting for the user's decision for {@link ExperienceEventType#APPROVAL_REQUIRED}, otherwise null.
     */
    private ExperienceApproval approval;

    /**
     * The view the assistant built for {@link ExperienceEventType#VIEW}, otherwise null.
     */
    private ExperienceViewInfo view;

    /**
     * When the event happened, in epoch milliseconds.
     */
    private long timestamp;

    public static ExperienceEvent text(String text) {
        return new ExperienceEvent(ExperienceEventType.TEXT, text, null, null, System.currentTimeMillis());
    }

    public static ExperienceEvent progress(String text) {
        return new ExperienceEvent(ExperienceEventType.PROGRESS, text, null, null, System.currentTimeMillis());
    }

    public static ExperienceEvent approvalRequired(ExperienceApproval approval) {
        return new ExperienceEvent(ExperienceEventType.APPROVAL_REQUIRED, null, approval, null, System.currentTimeMillis());
    }

    public static ExperienceEvent view(ExperienceViewInfo view) {
        return new ExperienceEvent(ExperienceEventType.VIEW, null, null, view, System.currentTimeMillis());
    }

    public static ExperienceEvent error(String text) {
        return new ExperienceEvent(ExperienceEventType.ERROR, text, null, null, System.currentTimeMillis());
    }
}
