package org.kinotic.domain.api.model.use;

/**
 * A conversation as a reviewer opens it.
 *
 * @param review       the record of the conversation's turns
 * @param conversation what was said in the conversation
 */
public record UseReviewedConversation(UseConversationReview review, UseConversation conversation) {
}
