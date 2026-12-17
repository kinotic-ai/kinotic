package org.kinotic.domain.api.model.use;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One event of a chat turn with Kin.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UseEvent {

    private UseEventType type;

    /**
     * The reply chunk, status line, error message or the address of a {@link UseEventType#PREVIEW}, or null for {@link UseEventType#APPROVAL_REQUIRED}
     * and {@link UseEventType#VIEW}.
     */
    private String text;

    /**
     * The action waiting for the user's decision for {@link UseEventType#APPROVAL_REQUIRED}, otherwise null.
     */
    private UseApproval approval;

    /**
     * The view the assistant built for {@link UseEventType#VIEW}, otherwise null.
     */
    private UseViewInfo view;

    /**
     * When the event happened, in epoch milliseconds.
     */
    private long timestamp;

    public static UseEvent text(String text) {
        return new UseEvent(UseEventType.TEXT, text, null, null, System.currentTimeMillis());
    }

    public static UseEvent progress(String text) {
        return new UseEvent(UseEventType.PROGRESS, text, null, null, System.currentTimeMillis());
    }

    public static UseEvent approvalRequired(UseApproval approval) {
        return new UseEvent(UseEventType.APPROVAL_REQUIRED, null, approval, null, System.currentTimeMillis());
    }

    public static UseEvent view(UseViewInfo view) {
        return new UseEvent(UseEventType.VIEW, null, null, view, System.currentTimeMillis());
    }

    public static UseEvent preview(String url) {
        return new UseEvent(UseEventType.PREVIEW, url, null, null, System.currentTimeMillis());
    }

    public static UseEvent error(String text) {
        return new UseEvent(UseEventType.ERROR, text, null, null, System.currentTimeMillis());
    }
}
