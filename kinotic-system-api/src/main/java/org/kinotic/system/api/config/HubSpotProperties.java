package org.kinotic.system.api.config;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The HubSpot account the system sends every organization's members to as contacts in the lead stage, bound under
 * {@code kinotic.systemApi.hubSpot.*}. Sent only while the system's {@code kinotic.cloud} feature flag is on and an
 * access token is set.
 */
@Getter
@Setter
@Accessors(chain = true)
public class HubSpotProperties {

    /**
     * The access token of a HubSpot private app that may write contacts. A system secret, never written in
     * a configuration file.
     */
    private String accessToken;
}
