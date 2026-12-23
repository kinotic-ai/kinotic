package org.kinotic.domain.api.model.use;

/**
 * What one entry of a turn's transcript holds.
 */
public enum UseTranscriptEntryType {
    /**
     * What the assistant said in one answer of the model.
     */
    ANSWER,
    /**
     * One tool call the assistant made.
     */
    TOOL_CALL
}
