package org.kinotic.domain.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * Meta's ids of the click and the ad whose link first brought a visitor to the Kinotic website; the ad ids stay the
 * same when the campaign, ad set or ad is renamed. Each id is {@code null} when the link did not carry it.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class MetaAdClick {

    /** Meta's id of the click, from the link's {@code fbclid}, or {@code null} once its organization is deleted. */
    private String clickId;

    /** The campaign's id, from the link's {@code fb_campaign_id}. */
    private String campaignId;

    /** The ad set's id, from the link's {@code fb_adset_id}. */
    private String adSetId;

    /** The ad's id, from the link's {@code fb_ad_id}. */
    private String adId;
}
