import type { ActivityFunnel } from '@/api/model/ActivityFunnel'
import type { CampaignFunnel } from '@/api/model/CampaignFunnel'
import type { DeviceType } from '@/api/model/DeviceType'
import type { DailySignUpCount } from '@/api/model/DailySignUpCount'

/**
 * How many organizations reached each step from signing up to using Kinotic, and where their founders signed
 * up from, as of the last rollup.
 */
export interface OrganizationActivitySummary {

    /** Whether the system's `kinotic.cloud` feature flag is on, so sign-ups and the hourly rollup are recorded. */
    enabled: boolean

    /** How far all the organizations got. */
    funnel: ActivityFunnel

    /** How far the organizations whose founders came through each ad got, the ad with the most organizations first. */
    funnelByCampaign: CampaignFunnel[]

    /** The number of organizations by the country their founder signed up from, for those whose country was recorded. */
    countByCountry: Record<string, number>

    /** The number of organizations by the type of device their founder signed up on, for those whose sign-up was recorded. */
    countByDeviceType: Partial<Record<DeviceType, number>>

    /** The number of entity definitions the organizations' projects model, all of them together. */
    entityDefinitionCount: number

    /** The number of the organizations' users who built an application with Kin, all of them together. */
    builderCount: number

    /** The number of those builders who came back to build with Kin in a later session than their first. */
    returningBuilderCount: number

    /**
     * The number of organizations created on each day from the start of the period, or the first sign-up when the
     * period has no start, through today, the earliest day first and days without a sign-up included.
     */
    signUpsByDay: DailySignUpCount[]

    /** When the last rollup ran, or null when none has. */
    rolledUp: string | null

}
