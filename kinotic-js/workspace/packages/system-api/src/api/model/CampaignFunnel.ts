import type { ActivityFunnel } from '@/api/model/ActivityFunnel'

/**
 * The {@link ActivityFunnel} of the organizations whose founders came to the website through one ad: the same
 * `utm_source`, `utm_campaign` and `utm_content`, and the same Meta campaign and ad ids.
 */
export interface CampaignFunnel {

    /** `utm_source` of the ad's link, or null when it had none. */
    source: string | null

    /** `utm_campaign` of the ad's link, or null when it had none. */
    campaign: string | null

    /** `utm_content` of the ad's link, naming the ad, or null when it had none. */
    content: string | null

    /** Meta's id of the ad's campaign, or null when its link had none. */
    metaCampaignId: string | null

    /** Meta's id of the ad, or null when its link had none. */
    metaAdId: string | null

    /** How far the organizations that came through the ad got. */
    funnel: ActivityFunnel

}
