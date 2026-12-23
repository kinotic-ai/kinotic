package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The {@link ActivityFunnel} of the organizations whose founders came to the website through one ad: the same
 * {@code utm_source}, campaign and ad names, and Meta campaign and ad ids.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class CampaignFunnel {

    /** {@code utm_source} of the ad's link, or {@code null} when it had none. */
    private String source;

    /** The name of the ad's campaign on Meta when known, else {@code utm_campaign} of its link, or {@code null} when it had none. */
    private String campaign;

    /** The name of the ad on Meta when known, else {@code utm_content} of its link, or {@code null} when it had none. */
    private String content;

    /** Meta's id of the ad's campaign, or {@code null} when neither Meta nor its link gave one. */
    private String metaCampaignId;

    /** Meta's id of the ad, or {@code null} when its link had none. */
    private String metaAdId;

    /** How far the organizations that came through the ad got. */
    private ActivityFunnel funnel;
}
