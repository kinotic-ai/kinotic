import { SYSTEM_API_ZONE } from '@kinotic-ai/management-api'
import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'
import type { ActivityFunnelStepType } from '@/api/model/ActivityFunnelStepType'
import type { OrganizationActivity } from '@/api/model/OrganizationActivity'
import type { OrganizationActivitySnapshot } from '@/api/model/OrganizationActivitySnapshot'
import type { OrganizationActivitySummary } from '@/api/model/OrganizationActivitySummary'
import type { OrganizationActivityTrendPoint } from '@/api/model/OrganizationActivityTrendPoint'

/**
 * How far each organization has come with Kinotic and how active it is, from the hourly
 * `organization-activity-rollup` system job, which records it while the system's `kinotic.cloud`
 * feature flag is on.
 */
export interface IOrganizationActivityService {

    /**
     * Returns the latest activity of the organizations that signed up at or after the given time and reached the
     * given step.
     * @param signedUpSince the earliest sign-up to include as an ISO-8601 instant, or null to include every organization
     * @param reached the step an organization must have reached, or null to include every organization
     * @param pageable the page settings to use
     */
    findAll(signedUpSince: string | null, reached: ActivityFunnelStepType | null, pageable: Pageable): Promise<Page<OrganizationActivity>>

    /**
     * Searches the latest activity of the organizations that signed up at or after the given time and reached the
     * given step.
     * @param searchText the text to match the activity against, such as an organization's name or country
     * @param signedUpSince the earliest sign-up to include as an ISO-8601 instant, or null to include every organization
     * @param reached the step an organization must have reached, or null to include every organization
     * @param pageable the page settings to use
     */
    search(searchText: string, signedUpSince: string | null, reached: ActivityFunnelStepType | null, pageable: Pageable): Promise<Page<OrganizationActivity>>

    /**
     * Returns, for the organizations that signed up at or after the given time, how many reached each
     * step from signing up to using Kinotic and where their founders signed up from, and whether the
     * activity is being recorded, and how many signed up on each day. The steps count each organization's activity
     * as of the latest rollup.
     * @param signedUpSince the earliest sign-up to include as an ISO-8601 instant, or null to include every organization
     * @param timeZone the IANA time zone whose days the sign-ups are counted in, such as `America/Denver`
     */
    findSummary(signedUpSince: string | null, timeZone: string): Promise<OrganizationActivitySummary>

    /**
     * Returns the organization's activity on each day the rollup recorded it at or after the given time, the
     * earliest day first.
     * @param organizationId the organization whose activity to return
     * @param since the earliest day to include, as an ISO-8601 instant
     */
    findHistory(organizationId: string, since: string): Promise<OrganizationActivitySnapshot[]>

    /**
     * Returns, for each UTC day at or after the given time, how many organizations there were and how many of them
     * built that day: Kin took a turn building one of their applications, or an LLM assistant their users connected
     * called a tool. The earliest day comes first, days before the first with a build are left out, and the last is
     * today so far. Counts the organizations the latest rollup recorded.
     * @param since the earliest day to include, as an ISO-8601 instant
     */
    findActiveTrend(since: string): Promise<OrganizationActivityTrendPoint[]>

}

export class OrganizationActivityService implements IOrganizationActivityService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${SYSTEM_API_ZONE}~org.kinotic.system.api.services.OrganizationActivityService`)
    }

    public findAll(signedUpSince: string | null, reached: ActivityFunnelStepType | null, pageable: Pageable): Promise<Page<OrganizationActivity>> {
        return this.serviceProxy.invoke('findAll', [signedUpSince, reached, pageable])
    }

    public search(searchText: string, signedUpSince: string | null, reached: ActivityFunnelStepType | null, pageable: Pageable): Promise<Page<OrganizationActivity>> {
        return this.serviceProxy.invoke('search', [searchText, signedUpSince, reached, pageable])
    }

    public findSummary(signedUpSince: string | null, timeZone: string): Promise<OrganizationActivitySummary> {
        return this.serviceProxy.invoke('findSummary', [signedUpSince, timeZone])
    }

    public findHistory(organizationId: string, since: string): Promise<OrganizationActivitySnapshot[]> {
        return this.serviceProxy.invoke('findHistory', [organizationId, since])
    }

    public findActiveTrend(since: string): Promise<OrganizationActivityTrendPoint[]> {
        return this.serviceProxy.invoke('findActiveTrend', [since])
    }

}
