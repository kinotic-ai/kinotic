import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'
import type { Observable } from 'rxjs'
import type { UseConversation } from '@/api/model/use/UseConversation'
import type { UseEvent } from '@/api/model/use/UseEvent'
import type { UsePreference } from '@/api/model/use/UsePreference'
import type { UseViewInfo } from '@/api/model/use/UseViewInfo'

/**
 * The User Specific Experience of an application: the conversations a signed-in user of the application
 * holds with the Kinotic assistant. Every call acts for the calling user alone, who reads and continues
 * only the conversations they started. Every call fails while the application does not offer the User
 * Specific Experience, or no installed Kinotic Enterprise License turns it on.
 */
export interface IUseService {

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
     * with what it is doing. The assistant calls the functions the application's services offer as
     * tools, as the calling user. A function that only reads runs at once; before any other, the stream
     * carries an APPROVAL_REQUIRED event and the turn waits, up to ten minutes, for decideApproval. The
     * turn runs to its end whether or not the stream is still subscribed, and records its reply in the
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
     * Approves or declines an action a running turn of the conversation waits on. A declined action is
     * not taken, and the assistant is told the user declined it. Fails when no running turn of the
     * conversation waits on the approval.
     * @param conversationId the id of a conversation of the calling user
     * @param approvalId the id of the approval, from its APPROVAL_REQUIRED event
     * @param approved whether the assistant may take the action
     */
    decideApproval(conversationId: string, approvalId: string, approved: boolean): Promise<void>

    /**
     * @return the views the assistant wrote for the calling user in the application, the most recently
     * changed first
     */
    findViews(pageable: Pageable): Promise<Page<UseViewInfo>>

    /**
     * Returns one of the calling user's views, as a conversation that showed it needs it to show it again.
     * @param viewId the view's id
     * @return the view, or null when the user has no view with the id
     */
    findView(viewId: string): Promise<UseViewInfo | null>

    /**
     * Records whether the calling user keeps one of their views among their saved views.
     * @param viewId the view's id
     * @param pinned whether the user keeps it
     */
    pinView(viewId: string, pinned: boolean): Promise<void>

    /**
     * Removes one of the calling user's views.
     * @param viewId the view's id
     */
    deleteView(viewId: string): Promise<void>

    /**
     * Puts one of the calling user's views back to an earlier version, by saving that version again as the
     * view's next version and waiting for its build.
     * @param viewId the view's id
     * @param version the number of the version to go back to, among the 20 most recent
     * @return the view once the build ended, built or failed; fails when the view keeps no such version
     */
    restoreViewVersion(viewId: string, version: number): Promise<UseViewInfo>

    /**
     * @return what the calling user asked the assistant to remember in the application, the oldest first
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

export class UseService implements IUseService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy('app-api~org.kinotic.app.api.services.UseService')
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

    public decideApproval(conversationId: string, approvalId: string, approved: boolean): Promise<void> {
        return this.serviceProxy.invoke('decideApproval', [conversationId, approvalId, approved])
    }

    public findViews(pageable: Pageable): Promise<Page<UseViewInfo>> {
        return this.serviceProxy.invoke('findViews', [pageable])
    }

    public findView(viewId: string): Promise<UseViewInfo | null> {
        return this.serviceProxy.invoke('findView', [viewId])
    }

    public pinView(viewId: string, pinned: boolean): Promise<void> {
        return this.serviceProxy.invoke('pinView', [viewId, pinned])
    }

    public deleteView(viewId: string): Promise<void> {
        return this.serviceProxy.invoke('deleteView', [viewId])
    }

    public restoreViewVersion(viewId: string, version: number): Promise<UseViewInfo> {
        return this.serviceProxy.invoke('restoreViewVersion', [viewId, version])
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
