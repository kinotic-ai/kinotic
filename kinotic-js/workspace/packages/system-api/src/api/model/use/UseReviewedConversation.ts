import type { UseConversation } from '@kinotic-ai/app-api'
import type { UseConversationReview } from '@/api/model/use/UseConversationReview'
import type { UseReviewRead } from '@/api/model/use/UseReviewRead'

/**
 * A conversation as a reviewer opens it.
 */
export interface UseReviewedConversation {

    /**
     * The record of the conversation's turns.
     */
    review: UseConversationReview

    /**
     * What was said in the conversation.
     */
    conversation: UseConversation

    /**
     * The latest times a system user opened the conversation, the most recent first, which include this one.
     */
    reads: UseReviewRead[]
}
