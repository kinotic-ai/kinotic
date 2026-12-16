import type { ActivityFunnel } from '@/api/model/ActivityFunnel'

/**
 * The {@link ActivityFunnel} of the organizations whose founders came to the website through one ad: the same
 * `utm_source`, `utm_campaign` and `utm_content`.
 */
export interface CampaignFunnel {

    /** `utm_source` of the ad's link, or null when it had none. */
    source: string | null

    /** `utm_campaign` of the ad's link, or null when it had none. */
    campaign: string | null

    /** `utm_content` of the ad's link, naming the ad, or null when it had none. */
    content: string | null

    /** How far the organizations that came through the ad got. */
    funnel: ActivityFunnel

}
