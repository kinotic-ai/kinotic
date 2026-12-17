package org.kinotic.domain.api.ee.services.use;

import lombok.Getter;
import org.kinotic.domain.api.model.use.UseTurnOutcome;

/**
 * Ends a chat turn that reached a limit with work left to do. The message tells the user what happened and how to
 * carry on, and is recorded as the end of the turn's reply.
 */
@Getter
public class UseTurnStoppedException extends RuntimeException {

    /**
     * The limit the turn reached.
     */
    private final UseTurnOutcome outcome;

    public UseTurnStoppedException(UseTurnOutcome outcome, String message) {
        super(message);
        this.outcome = outcome;
    }
}
