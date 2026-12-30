package org.kinotic.domain.api.ee.model.use;

import java.util.Date;

/**
 * One turn in which a {@link UseProblem} happened.
 *
 * @param organizationId the organization the turn's conversation belongs to
 * @param conversationId the id of the conversation
 * @param applicationId  the application built in the conversation
 * @param title          the conversation's title
 * @param turn           the position of the turn in the turns of the conversation's review
 * @param started        when the turn started
 * @param detail         what this turn adds to the problem: the first line of what the failing tool call answered,
 *                       or what the assistant reported the user wanted or said; null for a flag alone
 * @param recovered      whether the turn got past the problem: a later call of the same tool worked, or the flag is
 *                       one the turn went on after
 * @param latestTurn     whether the turn is the latest of its conversation
 */
public record UseProblemOccurrence(String organizationId, String conversationId, String applicationId, String title,
                                   int turn, Date started, String detail, boolean recovered, boolean latestTurn) {
}
