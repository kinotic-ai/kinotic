package org.kinotic.domain.api.model.use;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Something a chat turn is marked with for a person reviewing conversations. A flag that is a
 * {@link #isProblem() problem} says something went wrong in the turn; any other flag describes how the turn went.
 */
@Getter
@RequiredArgsConstructor
public enum UseTurnFlagType {
    /**
     * The turn stopped because the model's answers kept reaching its output limit.
     */
    CUT_OFF(true),
    /**
     * The turn stopped because the assistant reached the most tool calls a turn makes.
     */
    STEP_LIMIT(true),
    /**
     * The turn failed.
     */
    FAILED(true),
    /**
     * An answer of the model reached its output limit, and the turn asked for it again in smaller steps.
     */
    ANSWER_CUT_OFF(true),
    /**
     * A tool call failed, timed out or named a tool the assistant was not offered, and no later call of the same
     * tool in the turn worked.
     */
    TOOL_FAILED(true),
    /**
     * The assistant reported that the user asked for something Kinotic cannot do.
     */
    MISSING_FEATURE(true),
    /**
     * The assistant reported that the user said something it built earlier is wrong, broken or not what they asked
     * for.
     */
    WRONG_RESULT(true),
    /**
     * The assistant called the same tool with the same arguments more than once.
     */
    REPEATED_CALL(false),
    /**
     * The user sent the message of the turn before again, as a user does when that turn recorded no reply or its
     * reply did not give them what they asked for. A message of one or two words counts only when the turn before
     * recorded no reply.
     */
    RETRIED(true),
    /**
     * The user's message only told the assistant to carry on, as a user does when the turn before stopped before
     * its work was done.
     */
    CONTINUED(true),
    /**
     * The turn ended without the assistant saying anything.
     */
    NO_REPLY(true);

    /**
     * Whether the flag says something went wrong in the turn. A turn that carries such a flag is a flagged turn.
     */
    private final boolean problem;
}
