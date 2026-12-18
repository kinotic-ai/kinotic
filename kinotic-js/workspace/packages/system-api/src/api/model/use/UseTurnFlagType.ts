/**
 * Something about a chat turn that a person reviewing conversations should look at.
 */
export enum UseTurnFlagType {
    /** The turn stopped because the model's answers kept reaching its output limit. */
    CUT_OFF = 'CUT_OFF',
    /** The turn stopped because the assistant reached the most tool calls a turn makes. */
    STEP_LIMIT = 'STEP_LIMIT',
    /** The turn failed. */
    FAILED = 'FAILED',
    /** An answer of the model reached its output limit, and the turn asked for it again in smaller steps. */
    ANSWER_CUT_OFF = 'ANSWER_CUT_OFF',
    /** A tool call failed, timed out or named a tool the assistant was not offered. */
    TOOL_FAILED = 'TOOL_FAILED',
    /** The assistant called the same tool with the same arguments more than once. */
    REPEATED_CALL = 'REPEATED_CALL',
    /** The user sent again a message whose turn had recorded no reply. */
    RETRIED = 'RETRIED',
    /** The user's message only told the assistant to carry on. */
    CONTINUED = 'CONTINUED',
    /** The turn ended without the assistant saying anything. */
    NO_REPLY = 'NO_REPLY'
}
