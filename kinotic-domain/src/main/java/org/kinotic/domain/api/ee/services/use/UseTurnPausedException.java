package org.kinotic.domain.api.ee.services.use;

import lombok.Getter;
import org.kinotic.domain.api.model.use.UseApproval;

/**
 * Ends a chat turn at an action the user has to approve. The turn's reply is recorded waiting on the approval, and
 * a turn started with the user's decision carries on from the action.
 */
@Getter
public class UseTurnPausedException extends RuntimeException {

    /**
     * The action that waits for the user's decision.
     */
    private final UseApproval approval;

    public UseTurnPausedException(UseApproval approval) {
        super("Waiting for the user's decision on " + approval.getTitle());
        this.approval = approval;
    }
}
