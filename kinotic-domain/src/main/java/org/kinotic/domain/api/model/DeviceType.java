package org.kinotic.domain.api.model;

import java.util.Locale;

/**
 * The type of device a browser request came from, as its {@code User-Agent} header tells it.
 */
public enum DeviceType {

    /** A phone. */
    MOBILE,
    /** A tablet. */
    TABLET,
    /** A desktop or laptop browser. */
    DESKTOP,
    /** A request with no {@code User-Agent}. */
    UNKNOWN;

    /**
     * The device type {@code userAgent} names, {@link #UNKNOWN} when it is {@code null} or blank.
     */
    public static DeviceType fromUserAgent(String userAgent) {
        DeviceType ret;
        if (userAgent == null || userAgent.isBlank()) {
            ret = UNKNOWN;
        } else {
            String agent = userAgent.toLowerCase(Locale.ROOT);
            // Android tablets leave "Mobile" out of the agent, which Android phones include
            if (agent.contains("ipad") || agent.contains("tablet") || (agent.contains("android") && !agent.contains("mobile"))) {
                ret = TABLET;
            } else if (agent.contains("mobi")) {
                ret = MOBILE;
            } else {
                ret = DESKTOP;
            }
        }
        return ret;
    }
}
