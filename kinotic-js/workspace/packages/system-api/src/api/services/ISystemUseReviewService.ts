import { SYSTEM_API_ZONE } from '@kinotic-ai/management-api'
import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'
import type { UseConversationReview } from '@/api/model/use/UseConversationReview'
import type { UseProblemSummary } from '@/api/model/use/UseProblemSummary'
import type { UseReviewedConversation } from '@/api/model/use/UseReviewedConversation'
import type { UseTranscriptEntry } from '@/api/model/use/UseTranscriptEntry'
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
     * @param flags the flags of which a conversation must carry at least one; empty for every conversation
     * @param pageable the page settings to use
     */
    findReviews(organizationId: string | null, flags: UseTurnFlagType[], pageable: Pageable): Promise<Page<UseConversationReview>>

    /**
     * Returns the reviews of the conversations whose member left after one message: Kin made no commit in answer to
     * it, and the member has taken no other turn for eight hours. A turn recorded before commits were counted is
     * taken to have made none. The reviews come in the order and with the content of findReviews.
     * @param organizationId the organization whose conversations to return, or null for every organization's
     * @param pageable the page settings to use
     */
    findAbandonedReviews(organizationId: string | null, pageable: Pageable): Promise<Page<UseConversationReview>>

    /**
     * Opens a conversation in which an application is built, with what was said in it. Rejects when the
     * organization has no such conversation.
     * @param organizationId the organization the conversation belongs to
     * @param conversationId the id of the conversation
     */
    readConversation(organizationId: string, conversationId: string): Promise<UseReviewedConversation>

    /**
     * Returns everything Kin said and did in one turn of a conversation in which an application is built, in
     * full and in the order Kin said and did it: the words of each answer of the model, and each tool call with
     * all of its arguments and all of its answer. Empty when none is kept for the turn, as for one that ran more
     * than about thirty days ago.
     * @param organizationId the organization the conversation belongs to
     * @param conversationId the id of the conversation
     * @param turn the position of the turn in the turns of the conversation's review
     */
    findTurnTranscript(organizationId: string, conversationId: string, turn: number): Promise<UseTranscriptEntry[]>

    /**
     * Returns what went wrong in the turns of every organization's builds that started at or after a time, the
     * problems that most turns did not get past first: each flag a turn carries that is a problem, each way a tool
     * call failed, and each thing a user asked for that Kinotic cannot do. A failed call is told apart by its tool
     * and by what it answered, with the names, paths, ids and numbers of the answer left out, and a missing feature
     * by its name.
     * @param since the earliest start of a turn to count, as an ISO-8601 instant
     */
    findProblems(since: string): Promise<UseProblemSummary[]>

}

export class SystemUseReviewService implements ISystemUseReviewService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${SYSTEM_API_ZONE}~org.kinotic.system.api.services.SystemUseReviewService`)
    }

    public findReviews(organizationId: string | null, flags: UseTurnFlagType[], pageable: Pageable): Promise<Page<UseConversationReview>> {
        return this.serviceProxy.invoke('findReviews', [organizationId, flags, pageable])
    }

    public findAbandonedReviews(organizationId: string | null, pageable: Pageable): Promise<Page<UseConversationReview>> {
        return this.serviceProxy.invoke('findAbandonedReviews', [organizationId, pageable])
    }

    public readConversation(organizationId: string, conversationId: string): Promise<UseReviewedConversation> {
        return this.serviceProxy.invoke('readConversation', [organizationId, conversationId])
    }

    public findTurnTranscript(organizationId: string, conversationId: string, turn: number): Promise<UseTranscriptEntry[]> {
        return this.serviceProxy.invoke('findTurnTranscript', [organizationId, conversationId, turn])
    }

    public findProblems(since: string): Promise<UseProblemSummary[]> {
        return this.serviceProxy.invoke('findProblems', [since])
    }

}
