import { UseTurnFlagSeverity } from '@/api/model/use/UseTurnFlagSeverity'

/**
 * Something a chat turn is marked with for a person reviewing conversations. A flag that is a problem says
 * something went wrong in the turn; any other flag describes how the turn went.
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
    /** A tool call failed, timed out or named a tool the assistant was not offered, and no later call of the same tool in the turn worked. */
    TOOL_FAILED = 'TOOL_FAILED',
    /** The assistant reported that the user asked for something Kinotic cannot do. */
    MISSING_FEATURE = 'MISSING_FEATURE',
    /** The assistant reported that the user said something it built earlier is wrong, broken or not what they asked for. */
    WRONG_RESULT = 'WRONG_RESULT',
    /** The assistant called the same tool with the same arguments more than once. Describes the turn, and is no problem. */
    REPEATED_CALL = 'REPEATED_CALL',
    /** The user sent the message of the turn before again, as a user does when that turn recorded no reply or its reply did not give them what they asked for. A message of one or two words counts only when the turn before recorded no reply. */
    RETRIED = 'RETRIED',
    /** The user's message only told the assistant to carry on, as a user does when the turn before stopped before its work was done. */
    CONTINUED = 'CONTINUED',
    /** The turn ended without the assistant saying anything. */
    NO_REPLY = 'NO_REPLY'
}

/**
 * How much each flag says went wrong in the turn that carries it.
 */
export const USE_TURN_FLAG_SEVERITIES: Readonly<Record<UseTurnFlagType, UseTurnFlagSeverity>> = {
    [UseTurnFlagType.CUT_OFF]: UseTurnFlagSeverity.UNRECOVERED,
    [UseTurnFlagType.STEP_LIMIT]: UseTurnFlagSeverity.UNRECOVERED,
    [UseTurnFlagType.FAILED]: UseTurnFlagSeverity.UNRECOVERED,
    [UseTurnFlagType.ANSWER_CUT_OFF]: UseTurnFlagSeverity.RECOVERED,
    [UseTurnFlagType.TOOL_FAILED]: UseTurnFlagSeverity.UNRECOVERED,
    [UseTurnFlagType.MISSING_FEATURE]: UseTurnFlagSeverity.UNRECOVERED,
    [UseTurnFlagType.WRONG_RESULT]: UseTurnFlagSeverity.UNRECOVERED,
    [UseTurnFlagType.REPEATED_CALL]: UseTurnFlagSeverity.NOTE,
    [UseTurnFlagType.RETRIED]: UseTurnFlagSeverity.RECOVERED,
    [UseTurnFlagType.CONTINUED]: UseTurnFlagSeverity.RECOVERED,
    [UseTurnFlagType.NO_REPLY]: UseTurnFlagSeverity.UNRECOVERED
}

/**
 * The flags that say something went wrong in a turn. A turn that carries one of them is a flagged turn.
 */
export const USE_PROBLEM_FLAGS: readonly UseTurnFlagType[] = Object.values(UseTurnFlagType)
    .filter(flag => USE_TURN_FLAG_SEVERITIES[flag] !== UseTurnFlagSeverity.NOTE)
