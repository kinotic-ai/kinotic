import type { Identifiable } from '@kinotic-ai/core'
import type { ExperienceMessage } from '@/api/model/experience/ExperienceMessage'

/**
 * One conversation between a user of an application and the Kinotic assistant of the User Specific
 * Experience. A conversation belongs to the user who started it, and only that user reads or continues it.
 */
export interface ExperienceConversation extends Identifiable<string> {

    id: string

    organizationId: string

    applicationId: string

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
    messages: ExperienceMessage[]

    created: string

    updated: string
}
