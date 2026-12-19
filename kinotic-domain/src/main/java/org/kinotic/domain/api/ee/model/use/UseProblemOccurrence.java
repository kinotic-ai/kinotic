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
 * @param error          what the failing tool call answered, its first line; for a problem the assistant reported,
 *                       what it reported the user wanted or said; null for any other flag
 * @param recovered      whether the turn got past the problem: a later call of the same tool worked, or the flag is
 *                       one the turn went on after
 * @param latestTurn     whether the turn is the latest of its conversation
 */
public record UseProblemOccurrence(String organizationId, String conversationId, String applicationId, String title,
                                   int turn, Date started, String error, boolean recovered, boolean latestTurn) {
}
