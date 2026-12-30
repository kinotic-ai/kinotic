package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;

/** What an ad on Meta was called when a founder it brought was first counted, so the ad's link needs to carry only its id. */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class MetaAd implements Identifiable<String> {

    /** Meta's id of the ad, the {@code fb_ad_id} of its link. */
    private String id;

    /** The ad's name. */
    private String name;

    /** The name of the ad's ad set. */
    private String adSetName;

    /** Meta's id of the ad's campaign. */
    private String campaignId;

    /** The name of the ad's campaign. */
    private String campaignName;
}
