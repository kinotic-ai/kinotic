import { SYSTEM_API_ZONE } from '@kinotic-ai/management-api'
import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'
import type { UseConversationReview } from '@/api/model/use/UseConversationReview'
import type { UseReviewedConversation } from '@/api/model/use/UseReviewedConversation'
import type { UseTurnFlagType } from '@/api/model/use/UseTurnFlagType'

/**
 * Lets system users review the conversations in which organizations build applications with Kin, so that the
 * builder can be improved. No other conversation with Kin can be read here.
 */
export interface ISystemUseReviewService {

    /**
     * Returns the reviews of the conversations in which applications are built, the most recently continued
     * first. Each comes with a record of its turns, without the model calls of those turns and without what
     * was said.
     * @param organizationId the organization whose conversations to return, or null for every organization's
     * @param flag the flag a conversation must carry, or null for every conversation
     * @param pageable the page settings to use
     */
    findReviews(organizationId: string | null, flag: UseTurnFlagType | null, pageable: Pageable): Promise<Page<UseConversationReview>>

    /**
     * Opens a conversation in which an application is built, with what was said in it, and records that the
     * signed-in system user opened it. Rejects when the organization has no such conversation.
     * @param organizationId the organization the conversation belongs to
     * @param conversationId the id of the conversation
     */
    readConversation(organizationId: string, conversationId: string): Promise<UseReviewedConversation>

}

export class SystemUseReviewService implements ISystemUseReviewService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${SYSTEM_API_ZONE}~org.kinotic.system.api.services.SystemUseReviewService`)
    }

    public findReviews(organizationId: string | null, flag: UseTurnFlagType | null, pageable: Pageable): Promise<Page<UseConversationReview>> {
        return this.serviceProxy.invoke('findReviews', [organizationId, flag, pageable])
    }

    public readConversation(organizationId: string, conversationId: string): Promise<UseReviewedConversation> {
        return this.serviceProxy.invoke('readConversation', [organizationId, conversationId])
    }

}
