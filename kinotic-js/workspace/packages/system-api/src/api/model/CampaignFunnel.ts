import type { ActivityFunnel } from '@/api/model/ActivityFunnel'

/**
 * The {@link ActivityFunnel} of the organizations whose founders came to the website through one ad: the same
 * `utm_source`, campaign and ad names, and Meta campaign and ad ids.
 */
export interface CampaignFunnel {

    /** `utm_source` of the ad's link, or null when it had none. */
    source: string | null

    /** The name of the ad's campaign on Meta when known, else `utm_campaign` of its link, or null when it had none. */
    campaign: string | null

    /** The name of the ad on Meta when known, else `utm_content` of its link, or null when it had none. */
    content: string | null

    /** Meta's id of the ad's campaign, or null when neither Meta nor its link gave one. */
    metaCampaignId: string | null

    /** Meta's id of the ad, or null when its link had none. */
    metaAdId: string | null

    /** How far the organizations that came through the ad got. */
    funnel: ActivityFunnel

}
