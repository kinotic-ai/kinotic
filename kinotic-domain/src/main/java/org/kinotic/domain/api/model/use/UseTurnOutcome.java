package org.kinotic.domain.api.model.use;

/**
 * How the turn that produced a reply of the assistant ended.
 */
public enum UseTurnOutcome {
    /**
     * The assistant finished its answer.
     */
    ANSWERED,
    /**
     * The assistant wants to take an action the user has to approve, and the reply carries on once they decide.
     */
    AWAITING_APPROVAL,
    /**
     * The model's answers kept reaching its output limit, so the turn stopped with work left to do.
     */
    CUT_OFF,
    /**
     * The assistant reached the most tool calls a turn makes, so the turn stopped with work left to do.
     */
    STEP_LIMIT,
    /**
     * The turn failed, and the reply holds what the assistant had said and done until then.
     */
    FAILED
}
