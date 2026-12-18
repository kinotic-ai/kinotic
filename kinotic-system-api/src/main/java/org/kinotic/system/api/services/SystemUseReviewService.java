package org.kinotic.system.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseReviewedConversation;
import org.kinotic.domain.api.model.use.UseTurnFlagType;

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
     * @param flag           the flag a conversation must carry, or null for every conversation
     * @param pageable       the page settings to use
     * @return a page of {@link UseConversationReview}s
     */
    Future<Page<UseConversationReview>> findReviews(String organizationId, UseTurnFlagType flag, Pageable pageable);

    /**
     * Opens a conversation in which an application is built, with what was said in it, and records that the
     * calling system user opened it.
     *
     * @param organizationId the organization the conversation belongs to
     * @param conversationId the id of the conversation
     * @return the conversation with its review and the latest times it was opened; fails when the organization has
     * no such conversation
     */
    Future<UseReviewedConversation> readConversation(String organizationId, String conversationId);
}
