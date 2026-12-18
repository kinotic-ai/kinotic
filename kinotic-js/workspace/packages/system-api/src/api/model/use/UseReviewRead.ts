import type { Identifiable } from '@kinotic-ai/core'

/**
 * The record that a system user opened an organization's conversation to review it.
 */
export interface UseReviewRead extends Identifiable<string> {

    id: string

    /**
     * The organization whose conversation was opened.
     */
    organizationId: string

    applicationId: string

    conversationId: string

    /**
     * The id of the system user who opened the conversation.
     */
    readerId: string

    /**
     * When the conversation was opened.
     */
    read: string
}
