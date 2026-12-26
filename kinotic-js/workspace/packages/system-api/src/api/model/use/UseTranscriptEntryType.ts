/**
 * What one entry of a turn's transcript holds.
 */
export enum UseTranscriptEntryType {
    /** What the assistant said in one answer of the model. */
    ANSWER = 'ANSWER',
    /** One tool call the assistant made. */
    TOOL_CALL = 'TOOL_CALL'
}
