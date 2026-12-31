/**
 * Meta's ids of the click and the ad whose link first brought a visitor to the Kinotic website; the ad ids stay the
 * same when the campaign, ad set or ad is renamed. Each id is null when the link did not carry it.
 */
export interface MetaAdClick {

    /** Meta's id of the click, from the link's `fbclid`, or null once its organization is deleted. */
    clickId: string | null

    /** The campaign's id, from the link's `fb_campaign_id`. */
    campaignId: string | null

    /** The ad set's id, from the link's `fb_adset_id`. */
    adSetId: string | null

    /** The ad's id, from the link's `fb_ad_id`. */
    adId: string | null

}
