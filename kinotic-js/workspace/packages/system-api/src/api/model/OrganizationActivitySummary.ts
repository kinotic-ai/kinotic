import type { ActivityFunnel } from '@/api/model/ActivityFunnel'
import type { CampaignFunnel } from '@/api/model/CampaignFunnel'
import type { DeviceType } from '@/api/model/DeviceType'

/**
 * How many organizations reached each step from signing up to using Kinotic, and where their founders signed
 * up from, as of the last daily rollup.
 */
export interface OrganizationActivitySummary {

    /** Whether the system's `kinotic.cloud` feature flag is on, so sign-ups and the daily rollup are recorded. */
    enabled: boolean

    /** How far all the organizations got. */
    funnel: ActivityFunnel

    /** How far the organizations whose founders came through each ad got, the ad with the most organizations first. */
    funnelByCampaign: CampaignFunnel[]

    /** The number of organizations by the country their founder signed up from, for those whose country was recorded. */
    countByCountry: Record<string, number>

    /** The number of organizations by the type of device their founder signed up on, for those whose sign-up was recorded. */
    countByDeviceType: Partial<Record<DeviceType, number>>

    /** When the last rollup ran, or null when none has. */
    rolledUp: string | null

}
