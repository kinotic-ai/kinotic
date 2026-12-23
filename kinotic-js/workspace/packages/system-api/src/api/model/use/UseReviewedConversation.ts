import type { UseConversation } from '@kinotic-ai/app-api'
import type { UseConversationReview } from '@/api/model/use/UseConversationReview'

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
}
