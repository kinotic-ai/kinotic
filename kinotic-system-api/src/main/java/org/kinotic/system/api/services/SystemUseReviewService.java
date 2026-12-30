package org.kinotic.system.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.ee.model.use.UseProblemSummary;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseReviewedConversation;
import org.kinotic.domain.api.model.use.UseTranscriptEntry;
import org.kinotic.domain.api.model.use.UseTurnFlagType;

import java.util.Date;
import java.util.List;

/**
 * Lets system users review the conversations in which organizations build applications with Kin, so that the
 * builder can be improved. Published in the system zone, which only SYSTEM participants may address. No other
 * conversation with Kin can be read here.
 */
@Publish
public interface SystemUseReviewService {

    /**
     * Returns the reviews of the conversations in which applications are built, the most recently continued first.
     * Each comes with a record of its turns, without the model calls of those turns and without what was said.
     *
     * @param organizationId the organization whose conversations to return, or null for every organization's
     * @param flags          the flags of which a conversation must carry at least one; null or empty for every
     *                       conversation
     * @param pageable       the page settings to use
     * @return a page of {@link UseConversationReview}s
     */
    Future<Page<UseConversationReview>> findReviews(String organizationId, List<UseTurnFlagType> flags, Pageable pageable);

    /**
     * Returns the reviews of the conversations whose member left after one message: Kin made no commit in answer to
     * it, and the member has taken no other turn for eight hours. A turn recorded before commits were counted is
     * taken to have made none. The reviews come in the order and with the content of {@link #findReviews}.
     *
     * @param organizationId the organization whose conversations to return, or null for every organization's
     * @param pageable       the page settings to use
     * @return a page of {@link UseConversationReview}s
     */
    Future<Page<UseConversationReview>> findAbandonedReviews(String organizationId, Pageable pageable);

    /**
     * Opens a conversation in which an application is built, with what was said in it.
     *
     * @param organizationId the organization the conversation belongs to
     * @param conversationId the id of the conversation
     * @return the conversation with its review; fails when the organization has no such conversation
     */
    Future<UseReviewedConversation> readConversation(String organizationId, String conversationId);

    /**
     * Returns everything Kin said and did in one turn of a conversation in which an application is built, in full:
     * the words of each answer of the model, and each tool call with all of its arguments and all of its answer.
     *
     * @param organizationId the organization the conversation belongs to
     * @param conversationId the id of the conversation
     * @param turn           the position of the turn in the turns of the conversation's review
     * @return the turn's transcript in the order Kin said and did it; empty when none is kept for the turn, as for
     * one that ran more than about thirty days ago
     */
    Future<List<UseTranscriptEntry>> findTurnTranscript(String organizationId, String conversationId, int turn);

    /**
     * Returns what went wrong in the turns of every organization's builds that started at or after a time: each
     * flag a turn carries that is a {@link UseTurnFlagType#isProblem() problem}, each way a tool call failed, and
     * each thing a user asked for that Kinotic cannot do. A failed call is told apart by its tool and by what it
     * answered, with the names, paths, ids and numbers of the answer left out, and a missing feature by its name.
     *
     * @param since the earliest start of a turn to count
     * @return the problems, those that most turns did not get past first
     */
    Future<List<UseProblemSummary>> findProblems(Date since);
}
