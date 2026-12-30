package org.kinotic.domain.api.model.use;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One tool call of a chat turn that failed, timed out or named a tool the assistant was not offered.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UseToolFailure {

    /**
     * The name of the tool that was called.
     */
    private String tool;

    /**
     * What the tool call is called for a person to read, when the tool has such a title.
     */
    private String title;

    /**
     * The first line of what the call answered, which says what went wrong.
     */
    private String error;

    /**
     * Whether a later call of the same tool in the turn worked.
     */
    private boolean recovered;

}
