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
     * Returns the latest activity of the organizations that signed up at or after the given time.
     * @param signedUpSince the earliest sign-up to include as an ISO-8601 instant, or null to include every organization
     * @param pageable the page settings to use
     */
    findAll(signedUpSince: string | null, pageable: Pageable): Promise<Page<OrganizationActivity>>

    /**
     * Searches the latest activity of the organizations that signed up at or after the given time.
     * @param searchText the text to match the activity against, such as an organization's name or country
     * @param signedUpSince the earliest sign-up to include as an ISO-8601 instant, or null to include every organization
     * @param pageable the page settings to use
     */
    search(searchText: string, signedUpSince: string | null, pageable: Pageable): Promise<Page<OrganizationActivity>>

    /**
     * Returns, for the organizations that signed up at or after the given time, how many reached each
     * step from signing up to using Kinotic and where their founders signed up from, and whether the
     * activity is being recorded. The steps count each organization's activity as of the latest rollup.
     * @param signedUpSince the earliest sign-up to include as an ISO-8601 instant, or null to include every organization
     */
    findSummary(signedUpSince: string | null): Promise<OrganizationActivitySummary>

}

export class OrganizationActivityService implements IOrganizationActivityService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${SYSTEM_API_ZONE}~org.kinotic.system.api.services.OrganizationActivityService`)
    }

    public findAll(signedUpSince: string | null, pageable: Pageable): Promise<Page<OrganizationActivity>> {
        return this.serviceProxy.invoke('findAll', [signedUpSince, pageable])
    }

    public search(searchText: string, signedUpSince: string | null, pageable: Pageable): Promise<Page<OrganizationActivity>> {
        return this.serviceProxy.invoke('search', [searchText, signedUpSince, pageable])
    }

    public findSummary(signedUpSince: string | null): Promise<OrganizationActivitySummary> {
        return this.serviceProxy.invoke('findSummary', [signedUpSince])
    }

}
