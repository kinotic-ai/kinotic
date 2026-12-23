package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The {@link ActivityFunnel} of the organizations whose founders came to the website through one ad: the same
 * {@code utm_source}, {@code utm_campaign} and {@code utm_content}, and the same Meta campaign and ad ids.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class CampaignFunnel {

    /** {@code utm_source} of the ad's link, or {@code null} when it had none. */
    private String source;

    /** {@code utm_campaign} of the ad's link, or {@code null} when it had none. */
    private String campaign;

    /** {@code utm_content} of the ad's link, naming the ad, or {@code null} when it had none. */
    private String content;

    /** Meta's id of the ad's campaign, or {@code null} when its link had none. */
    private String metaCampaignId;

    /** Meta's id of the ad, or {@code null} when its link had none. */
    private String metaAdId;

    /** How far the organizations that came through the ad got. */
    private ActivityFunnel funnel;
}
