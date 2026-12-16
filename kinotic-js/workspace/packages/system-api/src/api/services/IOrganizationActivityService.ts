import { SYSTEM_API_ZONE } from '@kinotic-ai/management-api'
import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'
import type { OrganizationActivity } from '@/api/model/OrganizationActivity'
import type { OrganizationActivitySummary } from '@/api/model/OrganizationActivitySummary'

/**
 * How far each organization has come with Kinotic and how active it is, from the daily
 * `organization-activity-rollup` system job, which records it while the system's `kinotic.cloud`
 * feature flag is on.
 */
export interface IOrganizationActivityService {

    /**
     * Returns the latest activity of every organization.
     * @param pageable the page settings to use
     */
    findAll(pageable: Pageable): Promise<Page<OrganizationActivity>>

    /**
     * Searches the latest activity of every organization.
     * @param searchText the text to match the activity against, such as an organization's name or country
     * @param pageable the page settings to use
     */
    search(searchText: string, pageable: Pageable): Promise<Page<OrganizationActivity>>

    /**
     * Returns how many organizations reached each step from signing up to using Kinotic, where their
     * founders signed up from, and whether the activity is being recorded.
     */
    findSummary(): Promise<OrganizationActivitySummary>

}

export class OrganizationActivityService implements IOrganizationActivityService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${SYSTEM_API_ZONE}~org.kinotic.system.api.services.OrganizationActivityService`)
    }

    public findAll(pageable: Pageable): Promise<Page<OrganizationActivity>> {
        return this.serviceProxy.invoke('findAll', [pageable])
    }

    public search(searchText: string, pageable: Pageable): Promise<Page<OrganizationActivity>> {
        return this.serviceProxy.invoke('search', [searchText, pageable])
    }

    public findSummary(): Promise<OrganizationActivitySummary> {
        return this.serviceProxy.invoke('findSummary', [])
    }

}
