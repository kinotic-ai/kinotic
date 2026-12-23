package org.kinotic.managementserver.internal.api.services.meta;

import io.vertx.core.json.JsonObject;
import org.kinotic.domain.api.model.MetaAdClick;
import org.kinotic.domain.api.model.UtmTags;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * What only the browser knows about a sign-up, which Meta's Conversions API and the organization's
 * {@code OrganizationSignUp} use, sent by the portal with the
 * request that creates the organization as {@code adAttribution}: Meta's {@code _fbc} and {@code _fbp} cookies, the
 * visitor's Marketing choice from the {@code kinotic-consent} cookie, whether the visitor opted out of sharing with
 * the website footer's "Do Not Sell or Share My Personal Information" link ({@code sharingOptOut} in that cookie),
 * whether the browser sends Global Privacy Control, the visitor's country, region and IP address as Cloudflare saw
 * them (the website's {@code /api/geo}), and the UTM tags and Meta click and ad ids of the link that first brought the visitor
 * to the website ({@code utm} and {@code metaAd}, from the website's {@code kinotic-utm} cookie).
 * The browser can send anything, so every value is checked and an unusable one is dropped; a forged value can only
 * change whether and how a sign-up is reported.
 *
 * @param fbc                  Meta's click identifier cookie, or null
 * @param fbp                  Meta's browser identifier cookie, or null
 * @param marketing            whether the visitor allowed Marketing in the website's cookie banner
 * @param sharingOptOut        whether the visitor opted out of sharing with the website footer's link and has not
 *                             allowed Marketing since
 * @param globalPrivacyControl whether the browser sends the Global Privacy Control signal
 * @param country              the ISO 3166-1 country code, upper case, or null when unknown
 * @param region               the ISO 3166-2 subdivision code within the country, upper case, or null when unknown
 * @param clientIp             the visitor's IP address, or null
 * @param utmTags              the UTM tags of the visitor's first link to the website, or null when it had none
 * @param metaAdClick          Meta's click and ad ids of the visitor's first link to the website, or null when it had none
 */
public record AdAttribution(String fbc,
                            String fbp,
                            boolean marketing,
                            boolean sharingOptOut,
                            boolean globalPrivacyControl,
                            String country,
                            String region,
                            String clientIp,
                            UtmTags utmTags,
                            MetaAdClick metaAdClick) {

    /** Nothing known: no cookies, no Marketing, no location, which reports the sign-up in Limited Data Use mode. */
    public static final AdAttribution NONE = new AdAttribution(null, null, false, false, false, null, null, null, null, null);

    // Meta's cookie format: fb.<subdomain index>.<creation time>.<value>
    private static final Pattern META_COOKIE = Pattern.compile("fb\\.[0-9]\\.[0-9]{1,16}\\.[A-Za-z0-9_\\-.]{1,400}");
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9]{1,3}");
    private static final Pattern IPV4 = Pattern.compile("(25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])(\\.(25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])){3}");
    private static final Pattern IPV6 = Pattern.compile("[0-9A-Fa-f:.]{2,45}");
    // a tag is whatever the ad's link put in it, so only its length and printability are checked
    private static final Pattern UTM_TAG = Pattern.compile("[^\\p{Cntrl}]{1,200}");
    private static final Pattern META_ID = Pattern.compile("[0-9]{1,30}");
    private static final Pattern META_CLICK_ID = Pattern.compile("[A-Za-z0-9_\\-]{1,500}");

    /** Reads {@code adAttribution} from a request body, {@link #NONE} when it is absent or not an object. */
    public static AdAttribution fromRequestBody(JsonObject body) {
        AdAttribution ret = NONE;
        Object value = body != null ? body.getValue("adAttribution") : null;
        if (value instanceof JsonObject json) {
            ret = new AdAttribution(matching(json, "fbc", META_COOKIE),
                                    matching(json, "fbp", META_COOKIE),
                                    Boolean.TRUE.equals(json.getValue("marketing")),
                                    Boolean.TRUE.equals(json.getValue("sharingOptOut")),
                                    Boolean.TRUE.equals(json.getValue("globalPrivacyControl")),
                                    upperCase(matching(json, "country", CODE)),
                                    upperCase(matching(json, "region", CODE)),
                                    ipAddress(json.getValue("clientIp")),
                                    utmTags(json.getValue("utm")),
                                    metaAdClick(json.getValue("metaAd")));
        }
        return ret;
    }

    private static String matching(JsonObject json, String key, Pattern pattern) {
        return json.getValue(key) instanceof String s && pattern.matcher(s).matches() ? s : null;
    }

    // null unless at least one tag is usable, so a sign-up without a tagged link records none
    private static UtmTags utmTags(Object value) {
        UtmTags ret = null;
        if (value instanceof JsonObject json) {
            UtmTags tags = new UtmTags().setSource(matching(json, "source", UTM_TAG))
                                        .setMedium(matching(json, "medium", UTM_TAG))
                                        .setCampaign(matching(json, "campaign", UTM_TAG))
                                        .setContent(matching(json, "content", UTM_TAG))
                                        .setTerm(matching(json, "term", UTM_TAG));
            if (tags.getSource() != null || tags.getMedium() != null || tags.getCampaign() != null
                    || tags.getContent() != null || tags.getTerm() != null) {
                ret = tags;
            }
        }
        return ret;
    }

    // null unless at least one id is usable, as with the UTM tags
    private static MetaAdClick metaAdClick(Object value) {
        MetaAdClick ret = null;
        if (value instanceof JsonObject json) {
            MetaAdClick click = new MetaAdClick().setClickId(matching(json, "clickId", META_CLICK_ID))
                                                 .setCampaignId(matching(json, "campaignId", META_ID))
                                                 .setAdSetId(matching(json, "adSetId", META_ID))
                                                 .setAdId(matching(json, "adId", META_ID));
            if (click.getClickId() != null || click.getCampaignId() != null || click.getAdSetId() != null || click.getAdId() != null) {
                ret = click;
            }
        }
        return ret;
    }

    private static String upperCase(String value) {
        return value != null ? value.toUpperCase(Locale.ROOT) : null;
    }

    // a literal IPv4 or IPv6 address; parsed by pattern rather than InetAddress, which would look up a host name
    private static String ipAddress(Object value) {
        String ret = null;
        if (value instanceof String s) {
            if (IPV4.matcher(s).matches() || (s.contains(":") && IPV6.matcher(s).matches())) {
                ret = s;
            }
        }
        return ret;
    }
}
