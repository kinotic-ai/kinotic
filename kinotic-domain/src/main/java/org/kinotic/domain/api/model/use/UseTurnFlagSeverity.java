package org.kinotic.domain.api.model.use;

/**
 * How much a {@link UseTurnFlagType} says went wrong in the turn that carries it.
 */
public enum UseTurnFlagSeverity {
    /**
     * Nothing went wrong: the flag describes how the turn went.
     */
    NOTE,
    /**
     * Something went wrong, and the turn got past it.
     */
    RECOVERED,
    /**
     * Something went wrong, and the turn ended without getting past it.
     */
    UNRECOVERED
}
