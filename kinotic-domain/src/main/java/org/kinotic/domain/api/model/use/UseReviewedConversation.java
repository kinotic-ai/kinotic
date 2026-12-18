package org.kinotic.domain.api.model.use;

import java.util.List;

/**
 * A conversation as a reviewer opens it.
 *
 * @param review       the record of the conversation's turns
 * @param conversation what was said in the conversation
 * @param reads        the latest times a system user opened the conversation, the most recent first, which
 *                     include this one
 */
public record UseReviewedConversation(UseConversationReview review, UseConversation conversation, List<UseReviewRead> reads) {
}
