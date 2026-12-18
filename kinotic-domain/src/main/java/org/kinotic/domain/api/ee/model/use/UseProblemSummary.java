package org.kinotic.domain.api.ee.model.use;

import java.util.Date;
import java.util.List;

/**
 * How often a {@link UseProblem} happened in a span of time, and where it happened last.
 *
 * @param problem            the problem
 * @param turns              the number of turns it happened in
 * @param conversations      the number of conversations those turns belong to
 * @param organizations      the number of organizations those conversations belong to
 * @param unrecoveredTurns   the number of those turns that ended without getting past it
 * @param endedConversations the number of those conversations whose latest turn ended without getting past it
 * @param lastSeen           when the latest of those turns started
 * @param occurrences        the latest of those turns, the most recent first
 */
public record UseProblemSummary(UseProblem problem, long turns, long conversations, long organizations,
                                long unrecoveredTurns, long endedConversations, Date lastSeen,
                                List<UseProblemOccurrence> occurrences) {
}
