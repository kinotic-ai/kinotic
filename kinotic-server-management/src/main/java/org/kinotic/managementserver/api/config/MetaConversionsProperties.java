package org.kinotic.managementserver.api.config;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * Meta's Conversions API, through which the management server tells Meta that a new organization signed up and that
 * it went on to build, bound under {@code kinotic.managementServer.metaConversions.*}: a {@code Lead} event per
 * organization, and a {@code CompleteRegistration} at the organization's first deployment once an AI coding tool is
 * connected, so the ads that brought the founder can be measured. Off unless turned on with a dataset and an access
 * token; the rules for which sign-ups are reported are in {@code MetaConversionPolicy}.
 */
@Getter
@Setter
@Accessors(chain = true)
public class MetaConversionsProperties {

    /** Whether sign-ups and first deployments are reported. Off by default; with no dataset id or access token nothing is sent either. */
    private boolean enabled = false;

    /** The Meta dataset (the pixel's id) the events go to. */
    private String datasetId;

    /**
     * The dataset's Conversions API access token, generated in Events Manager. A system secret, imported like the
     * Turnstile site's secret key, never written in a configuration file.
     */
    private String accessToken;

    /** The Graph API version the events are sent with. */
    private String apiVersion = "v27.0";

    /**
     * The code of an Events Manager Test Events session, set while checking a deployment's events arrive; events
     * sent with it show only there. Leave unset in production.
     */
    private String testEventCode;
}
