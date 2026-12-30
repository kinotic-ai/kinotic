package org.kinotic.managementserver.internal.api.services.meta;

import java.util.Set;

/**
 * Which sign-ups are reported to Meta through the Conversions API, and how, as the privacy policy describes. Someone
 * who creates a Kinotic Cloud account agrees to the Terms of Service and this Privacy Policy at sign-up, so every
 * completed sign-up is reported, wherever the visitor is: known, unknown, outside the United States, or in an
 * opt-in-only state. It is reported in Meta's Limited Data Use mode unless the visitor allowed Marketing and their
 * browser sends no Global Privacy Control signal. The organization's first deployment is reported, or not, as its
 * sign-up was.
 * <p>
 * The exceptions: nothing is reported for a visitor in an opt-in-only state whose browser sends Global Privacy
 * Control, which those states treat as an opt-out of sharing, or who opted out of sharing with the website footer's
 * "Do Not Sell or Share My Personal Information" link ({@code sharingOptOut}).
 * <p>
 * These rules differ from the website's Meta Pixel rules ({@code website/app/utils/metaPixel.ts}), which do not load
 * the pixel without Marketing in an opt-in-only state, outside the United States or from an unknown location.
 */
public final class MetaConversionPolicy {

    /** What to do with a sign-up. */
    public enum Decision {
        /** Report nothing. */
        SKIP,
        /** Report it with Limited Data Use off. */
        SEND,
        /** Report it in Meta's Limited Data Use mode. */
        SEND_LIMITED
    }

    /**
     * The US states whose visitors' Global Privacy Control signal stops the report, by ISO 3166-2 subdivision code; the
     * website's {@code OPT_IN_REGIONS} names the same ones for the pixel.
     */
    public static final Set<String> OPT_IN_REGIONS = Set.of("CA", "PA");

    private MetaConversionPolicy() {
    }

    /** Decides what to do with a sign-up whose browser sent {@code attribution}. */
    public static Decision decide(AdAttribution attribution) {
        boolean optInRegion = "US".equals(attribution.country())
                && attribution.region() != null
                && OPT_IN_REGIONS.contains(attribution.region());

        Decision ret;
        if (optInRegion && (attribution.globalPrivacyControl() || attribution.sharingOptOut())) {
            ret = Decision.SKIP;
        } else if (attribution.marketing() && !attribution.globalPrivacyControl()) {
            ret = Decision.SEND;
        } else {
            ret = Decision.SEND_LIMITED;
        }
        return ret;
    }
}
