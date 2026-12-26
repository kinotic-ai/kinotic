import type { IServiceProxy, Page, Pageable } from '@kinotic-ai/core'
import type { Observable } from 'rxjs'
import type { UseConversation } from '@/api/model/use/UseConversation'
import type { UseEvent } from '@/api/model/use/UseEvent'
import type { UsePreference } from '@/api/model/use/UsePreference'

/**
 * The conversations a signed-in user holds with Kin, the assistant of the User Specific Experience, and what
 * the user asked Kin to remember. Every call acts for the calling user alone, who reads and continues only
 * the conversations they started.
 */
export interface IUseConversationService {


    /**
     * Starts a conversation of the calling user.
     * @return the new conversation, which holds no messages
     */
    createConversation(): Promise<UseConversation>

    /**
     * @return the calling user's conversations, the most recently updated first
     */
    findConversations(pageable: Pageable): Promise<Page<UseConversation>>

    /**
     * @param conversationId the conversation's id
     * @return the conversation; fails for an id that names no conversation of the calling user
     */
    findConversation(conversationId: string): Promise<UseConversation>

    /**
     * Deletes a conversation of the calling user. Fails while a turn of the conversation is running, and
     * for an id that names no conversation of the calling user.
     * @param conversationId the conversation's id
     */
    deleteConversation(conversationId: string): Promise<void>

    /**
     * Sends the user's message and streams the assistant's turn: its reply as TEXT chunks, interleaved
     * with what it is doing. The assistant calls the functions it was given as tools, as the calling
     * user. A function that only reads runs at once; before any other, the turn
     * ends with an APPROVAL_REQUIRED event, and the reply waits in the conversation for decideApproval,
     * however long the user takes. The turn runs to its end whether or not the stream is still subscribed, and records its reply in the
     * conversation. The stream completes when the turn is over, and ends with an ERROR event when the
     * turn fails or a turn of the conversation is already running.
     * @param conversationId the id of a conversation of the calling user
     * @param message what the user asked for
     * @return the turn's events
     */
    chat(conversationId: string, message: string): Observable<UseEvent>

    /**
     * Streams the conversation's running turn as chat does, from the turn's first event: the events it
     * has sent so far, then the rest as they happen. Completes at once when no turn of the conversation
     * is running, as when the turn ended before the call, whose reply the conversation then holds.
     * @param conversationId the id of a conversation of the calling user
     * @return the running turn's events
     */
    followRunningTurn(conversationId: string): Observable<UseEvent>

    /**
     * Approves or declines the action the conversation's last reply waits on, and streams the turn that
     * carries the reply on as chat streams a turn. An approved action is taken first; a declined one is
     * not taken, and the assistant is told the user declined it. A message sent in place of a decision
     * ends the wait, and the action is not taken.
     * @param conversationId the id of a conversation of the calling user
     * @param approvalId the id of the approval, from its APPROVAL_REQUIRED event or the conversation's
     * last message
     * @param approved whether the assistant may take the action
     * @return the turn's events, which end with an ERROR event when the conversation waits on no
     * approval with the id
     */
    decideApproval(conversationId: string, approvalId: string, approved: boolean): Observable<UseEvent>

    /**
     * @return what the calling user asked the assistant to remember, the oldest first
     */
    findPreferences(): Promise<UsePreference[]>

    /**
     * Remembers a preference of the calling user, which the assistant follows in every turn.
     * @param text the preference, at most 500 characters
     * @return the stored preference; fails when the user already has 50
     */
    savePreference(text: string): Promise<UsePreference>

    /**
     * Forgets one of the calling user's preferences.
     * @param preferenceId the preference's id
     */
    deletePreference(preferenceId: string): Promise<void>
}

/**
 * The conversations and preferences of a published User Specific Experience service, called through its proxy.
 */
export abstract class AbstractUseConversationService implements IUseConversationService {

    protected constructor(protected readonly serviceProxy: IServiceProxy) {
    }

    public createConversation(): Promise<UseConversation> {
        return this.serviceProxy.invoke('createConversation')
    }

    public findConversations(pageable: Pageable): Promise<Page<UseConversation>> {
        return this.serviceProxy.invoke('findConversations', [pageable])
    }

    public findConversation(conversationId: string): Promise<UseConversation> {
        return this.serviceProxy.invoke('findConversation', [conversationId])
    }

    public deleteConversation(conversationId: string): Promise<void> {
        return this.serviceProxy.invoke('deleteConversation', [conversationId])
    }

    public chat(conversationId: string, message: string): Observable<UseEvent> {
        return this.serviceProxy.invokeStream('chat', [conversationId, message])
    }

    public followRunningTurn(conversationId: string): Observable<UseEvent> {
        return this.serviceProxy.invokeStream('followRunningTurn', [conversationId])
    }

    public decideApproval(conversationId: string, approvalId: string, approved: boolean): Observable<UseEvent> {
        return this.serviceProxy.invokeStream('decideApproval', [conversationId, approvalId, approved])
    }

    public findPreferences(): Promise<UsePreference[]> {
        return this.serviceProxy.invoke('findPreferences')
    }

    public savePreference(text: string): Promise<UsePreference> {
        return this.serviceProxy.invoke('savePreference', [text])
    }

    public deletePreference(preferenceId: string): Promise<void> {
        return this.serviceProxy.invoke('deletePreference', [preferenceId])
    }
}
