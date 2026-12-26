import type { Identifiable } from '@kinotic-ai/core'
import type { UseMessage } from '@/api/model/use/UseMessage'

/**
 * One conversation between a user and Kin, the assistant of the User Specific
 * Experience. A conversation belongs to the user who started it, and only that user continues it. No other user
 * reads it; a conversation in which an application is built is also read by the system's reviewers.
 */
export interface UseConversation extends Identifiable<string> {

    id: string

    organizationId: string

    /**
     * The application the user is signed in to, or null for a member of the organization itself.
     */
    applicationId: string | null

    /**
     * The id of the participant who started the conversation.
     */
    ownerId: string

    /**
     * What the conversation is about, taken from the user's first message, or null before it.
     */
    title: string | null

    /**
     * The messages in the order they were written.
     */
    messages: UseMessage[]

    created: string

    updated: string
}
