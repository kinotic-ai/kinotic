package org.kinotic.domain.api.model.use;

import java.util.Date;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * One thing the assistant said or did in a chat turn, in full: the words of one answer of the model, or one tool
 * call with all of its arguments and all of its answer.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseTranscriptEntry {

    private UseTranscriptEntryType type;

    /**
     * When the model was asked for the answer, or when the tool call started.
     */
    private Date started;

    /**
     * What the assistant said in the answer; null for a tool call.
     */
    private String text;

    /**
     * The name of the tool that was called; null for an answer.
     */
    private String tool;

    /**
     * What the tool call is called for a person to read, when the tool has such a title.
     */
    private String title;

    /**
     * The arguments the tool was called with, as JSON; null for an answer.
     */
    private String input;

    /**
     * What the tool answered, which says what went wrong when the call failed or was declined; null for an answer.
     */
    private String result;

    /**
     * How long the tool call took to answer, in milliseconds; null for an answer.
     */
    private Long durationMs;

    /**
     * Whether the tool call failed, timed out or named a tool the assistant was not offered.
     */
    private boolean failed;

}
