import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'
import type { Observable } from 'rxjs'
import type { UseConversation } from '@/api/model/use/UseConversation'
import type { UseEvent } from '@/api/model/use/UseEvent'
import type { UsePreference } from '@/api/model/use/UsePreference'
import type { UseViewInfo } from '@/api/model/use/UseViewInfo'
import type { IUseConversationService } from '@/api/services/IUseConversationService'

/**
 * The User Specific Experience of an application: the conversations a signed-in user of the application
 * holds with Kin, in which Kin calls the functions the application's services offer as tools, and the views
 * Kin wrote for the user. Every call fails while the application does not offer the User Specific
 * Experience, or no installed Kinotic Enterprise License turns it on.
 */
export interface IUseService extends IUseConversationService {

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
