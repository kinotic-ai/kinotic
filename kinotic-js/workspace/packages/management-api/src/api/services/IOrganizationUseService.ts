import { MANAGEMENT_API_ZONE } from '@/api/Zones'
import { AbstractUseConversationService, type IUseConversationService, type UseConversation } from '@kinotic-ai/app-api'
import type { IKinotic } from '@kinotic-ai/core'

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

    /**
     * @param applicationId the id of an application of the organization
     * @return the conversation the calling member most recently continued about the application, in which Kin
     * builds it; one is started when the member has none. Fails for an id that names no application of the
     * organization
     */
    createApplicationConversationIfNotExist(applicationId: string): Promise<UseConversation>

}

export class OrganizationUseService extends AbstractUseConversationService implements IOrganizationUseService {

    constructor(kinotic: IKinotic) {
        super(kinotic.serviceProxy(`${MANAGEMENT_API_ZONE}~org.kinotic.management.api.services.OrganizationUseService`))
    }

    public isOffered(): Promise<boolean> {
        return this.serviceProxy.invoke('isOffered')
    }

    public createApplicationConversationIfNotExist(applicationId: string): Promise<UseConversation> {
        return this.serviceProxy.invoke('createApplicationConversationIfNotExist', [applicationId])
    }

}
