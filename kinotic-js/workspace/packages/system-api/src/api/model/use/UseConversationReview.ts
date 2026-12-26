import type { Identifiable } from '@kinotic-ai/core'
import type { UseTurnFlagType } from '@/api/model/use/UseTurnFlagType'
import type { UseTurnRecord } from '@/api/model/use/UseTurnRecord'

/**
 * What the system's reviewers read about one conversation in which an application is built with Kin: a record of
 * each of its turns, and what they add up to. It has the id of its conversation, which holds what was said, and
 * is deleted with it.
 */
export interface UseConversationReview extends Identifiable<string> {

    /**
     * The id of the conversation.
     */
    id: string

    organizationId: string

    /**
     * The application built in the conversation.
     */
    applicationId: string

    /**
     * The id of the participant who holds the conversation.
     */
    ownerId: string

    /**
     * The conversation's title, as it was at its latest turn.
     */
    title: string | null

    /**
     * Every flag any of the conversation's turns carries.
     */
    flags: UseTurnFlagType[]

    /**
     * The conversation's turns in the order they ran.
     */
    turns: UseTurnRecord[]

    /**
     * When the first recorded turn started.
     */
    created: string

    /**
     * When the latest turn ended.
     */
    updated: string
}
