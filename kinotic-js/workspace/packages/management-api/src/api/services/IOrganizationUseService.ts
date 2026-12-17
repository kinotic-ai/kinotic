import { MANAGEMENT_API_ZONE } from '@/api/Zones'
import type {
    IUseConversationService,
    UseConversation,
    UseEvent,
    UsePreference
} from '@kinotic-ai/app-api'
import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'
import type { Observable } from 'rxjs'

/**
 * The User Specific Experience of an organization: the conversations a signed-in member of the organization
 * holds with Kin, the assistant of the organization's portal, in which Kin calls the functions the
 * organization's members may call as MCP tools. Every call but isOffered fails while no installed Kinotic
 * Enterprise License turns the User Specific Experience on.
 */
export interface IOrganizationUseService extends IUseConversationService {

    /**
     * @return whether an installed Kinotic Enterprise License turns the User Specific Experience on, so the
     * organization's members can talk to Kin
     */
    isOffered(): Promise<boolean>

}

export class OrganizationUseService implements IOrganizationUseService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${MANAGEMENT_API_ZONE}~org.kinotic.management.api.services.OrganizationUseService`)
    }

    public isOffered(): Promise<boolean> {
        return this.serviceProxy.invoke('isOffered')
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
