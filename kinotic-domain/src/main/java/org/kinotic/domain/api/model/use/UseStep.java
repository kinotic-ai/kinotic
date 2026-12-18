package org.kinotic.domain.api.model.use;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One tool call the assistant made while answering, kept with the reply so a later turn knows what was done.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UseStep {

    /**
     * The name of the tool that was called.
     */
    private String tool;

    /**
     * The start of the arguments the tool was called with, as JSON.
     */
    private String input;

    /**
     * The start of what the tool answered, which says what went wrong when the call failed or was declined.
     */
    private String result;

    /**
     * When the call started; null for a call recorded before calls were timed.
     */
    private Date started;

    /**
     * How long the call took to answer, in milliseconds, which includes the time it waited for the user's approval.
     */
    private Long durationMs;

    /**
     * Whether the call failed, timed out or named a tool the assistant was not offered.
     */
    private boolean failed;
}
