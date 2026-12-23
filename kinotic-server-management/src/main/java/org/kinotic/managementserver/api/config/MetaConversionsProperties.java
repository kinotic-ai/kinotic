package org.kinotic.managementserver.api.config;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * Meta's Conversions API, through which the management server tells Meta that a new organization signed up and that
 * it went on to build, bound under {@code kinotic.managementServer.metaConversions.*}: a {@code Lead} event per
 * organization, and a {@code CompleteRegistration} at the organization's first deployment, so the ads that brought
 * the founder can be measured. Sent only while the system's {@code kinotic.cloud} feature flag is on and a dataset and
 * {@code kinotic.managementApi.meta.accessToken} are set; the rules for which sign-ups are reported are in {@code MetaConversionPolicy}.
 */
@Getter
@Setter
@Accessors(chain = true)
public class MetaConversionsProperties {

    /** The Meta dataset (the pixel's id) the events go to. */
    private String datasetId;

    /**
     * The code of an Events Manager Test Events session, set while checking a deployment's events arrive; events
     * sent with it show only there. Leave unset in production.
     */
    private String testEventCode;
}
