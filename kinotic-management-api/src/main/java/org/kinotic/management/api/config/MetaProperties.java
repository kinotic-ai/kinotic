package org.kinotic.management.api.config;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * How the servers reach Meta's Graph API, bound under {@code kinotic.managementApi.meta.*}: the management server to
 * report sign-ups and first deployments, and the system server to read the names of ads.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class MetaProperties {

    /**
     * The access token of a system user of the Meta business, with the {@code ads_read} permission, that may use the
     * dataset the events go to and view the ad account. A system secret, never written in a configuration file.
     */
    private String accessToken;

    /** The Graph API version the requests are made with. */
    private String apiVersion = "v27.0";
}
