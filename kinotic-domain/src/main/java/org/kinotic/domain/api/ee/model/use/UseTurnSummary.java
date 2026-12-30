package org.kinotic.domain.api.ee.model.use;

import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.domain.api.model.use.UseTurnRecord;
import java.util.Date;

/**
 * What the recorded turns of a set of conversations add up to.
 *
 * @param turns            the number of turns
 * @param flaggedTurns     the number of those turns in which something went wrong: those that carry a
 *                         {@link UseTurnFlagType} that is a {@link UseTurnFlagType#isProblem() problem}
 * @param tokens           the tokens the turns used: those of their prompts, read from the provider's cache or written
 *                         to it or neither, and those the model generated
 * @param costMicroDollars what the turns cost, in millionths of a US dollar; a turn recorded without a cost adds nothing
 * @param firstStarted     when the earliest of the turns started, or null when there are none
 */
public record UseTurnSummary(long turns, long flaggedTurns, long tokens, long costMicroDollars, Date firstStarted) {

    public static final UseTurnSummary NONE = new UseTurnSummary(0, 0, 0, 0, null);

    /**
     * @return this summary with the turn counted in
     */
    public UseTurnSummary plus(UseTurnRecord turn) {
        long used = turn.getInputTokens() + turn.getCacheReadTokens() + turn.getCacheWriteTokens() + turn.getOutputTokens();
        long cost = turn.getCostMicroDollars() != null ? turn.getCostMicroDollars() : 0;
        Date started = firstStarted == null || turn.getStarted().before(firstStarted) ? turn.getStarted() : firstStarted;
        boolean flagged = turn.getFlags().stream().anyMatch(UseTurnFlagType::isProblem);
        return new UseTurnSummary(turns + 1, flaggedTurns + (flagged ? 1 : 0), tokens + used, costMicroDollars + cost, started);
    }
}
