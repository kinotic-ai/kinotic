package org.kinotic.core.api.utils;

import org.apache.commons.lang3.Validate;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates the grammar every zone must satisfy. A zone is the optional leading portion of a
 * service CRI's resourceName; its meaning is defined by whoever enforces routing, core only
 * guarantees the shape.
 */
public final class ZoneUtil {

    /** Separates a CRI's zone from its resourceName: {@code srv://management-api~org.kinotic.Service}. */
    public static final char ZONE_DELIMITER = '~';

    // DNS-style label rule, so a zone is always a valid URI authority (CRIs are valid URIs by
    // convention) and can never contain characters that would break CRI parsing, dot-boundary
    // prefix matching, or wildcard patterns. A zone is dot separated labels — both patterns are
    // views of the one grammar. Underscores are excluded because they are illegal in a URI host.
    private static final String LABEL = "[a-z0-9]([a-z0-9-]*[a-z0-9])?";
    private static final Pattern LABEL_PATTERN = Pattern.compile("^" + LABEL + "$");
    private static final Pattern ZONE_PATTERN = Pattern.compile("^" + LABEL + "(\\." + LABEL + ")*$");

    private ZoneUtil() {}

    /**
     * Validates that the given zone satisfies the zone grammar
     *
     * @param zone the zone to validate
     * @throws IllegalArgumentException if the zone is empty or contains anything other than
     *         dot separated labels of lowercase letters, digits, and interior dashes
     */
    public static void validateZone(String zone) {
        Validate.notEmpty(zone, "The zone must not be empty");
        Validate.isTrue(ZONE_PATTERN.matcher(zone).matches(),
                        "Invalid zone '%s'. Zones must be dot separated labels of lowercase letters, digits, and interior dashes",
                        zone);
    }

    /**
     * Validates that the given value is a single zone label
     *
     * @param label the label to validate
     * @throws IllegalArgumentException if the label is empty or is not a single label of
     *         lowercase letters, digits, and interior dashes
     */
    public static void validateLabel(String label) {
        Validate.notEmpty(label, "The label must not be empty");
        Validate.isTrue(LABEL_PATTERN.matcher(label).matches(),
                        "Invalid zone label '%s'. Labels must be lowercase letters, digits, and interior dashes",
                        label);
    }

    /**
     * The id a service published in a zone is registered and addressed by: {@code <zone>~<namespace>.<Name>}, or
     * {@code <zone>~<Name>} for a service published in no namespace.
     *
     * @param zone      the zone the service is published in
     * @param namespace the service's namespace, or null or blank for a service published in none
     * @param name      the service's name
     * @return the service's id
     */
    public static String serviceId(String zone, String namespace, String name) {
        return zone + ZONE_DELIMITER + (namespace == null || namespace.isBlank() ? name : namespace + "." + name);
    }

    /**
     * The zone of an event bus address or CRI, {@code management-api} in
     * {@code srv://scope@management-api~org.kinotic.Service/method}.
     *
     * @param address the address or CRI
     * @return the zone, or {@code null} when the address has none
     */
    public static String zoneOf(String address) {
        String ret = null;
        int schemeEnd = address.indexOf("://");
        if (schemeEnd >= 0) {
            int authorityStart = schemeEnd + 3;
            int authorityEnd = authorityStart;
            while (authorityEnd < address.length() && "/?#".indexOf(address.charAt(authorityEnd)) < 0) {
                authorityEnd++;
            }
            // the authority is [scope@][zone~]resourceName
            int zoneStart = address.lastIndexOf('@', authorityEnd - 1) + 1;
            if (zoneStart < authorityStart) {
                zoneStart = authorityStart;
            }
            int delimiter = address.indexOf(ZONE_DELIMITER, zoneStart);
            if (delimiter >= 0 && delimiter < authorityEnd) {
                ret = address.substring(zoneStart, delimiter);
            }
        }
        return ret;
    }

    /**
     * Whether the zone is one of the given zones or a sub-zone of one: {@code app.acme-org.orders-app} matches
     * {@code app}, and the dot boundary keeps {@code app.acme-org.orders-app-2} from matching
     * {@code app.acme-org.orders-app}.
     *
     * @param zone  the zone to match
     * @param zones the zones to match it against
     * @return true when the zone matches one of them
     */
    public static boolean zoneMatches(String zone, Set<String> zones) {
        boolean ret = false;
        for (String candidate : zones) {
            if (zone.equals(candidate) || zone.startsWith(candidate + ".")) {
                ret = true;
                break;
            }
        }
        return ret;
    }

}
