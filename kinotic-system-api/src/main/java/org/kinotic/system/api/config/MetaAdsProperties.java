package org.kinotic.system.api.config;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The Meta ad account the system reads the names of ads from, bound under {@code kinotic.systemApi.metaAds.*}. Read
 * only while an access token is set.
 */
@Getter
@Setter
@Accessors(chain = true)
public class MetaAdsProperties {

    /**
     * A Meta access token with the {@code ads_read} permission on the ad account. A system secret, never written in
     * a configuration file.
     */
    private String accessToken;
}
