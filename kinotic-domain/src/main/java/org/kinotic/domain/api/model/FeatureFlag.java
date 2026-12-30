package org.kinotic.domain.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apache.commons.lang3.Validate;

import java.util.Date;
import java.util.regex.Pattern;

/**
 * A named switch that turns a feature on or off for one scope: the whole system, an {@link Organization}, one of its
 * applications, or one tenant of that application. A check of a flag reads the most specific flag of that name for
 * the checking scope: the tenant's, else the application's, else the organization's, else the system's. A scope has at
 * most one flag of each name, whose id is derived from the scope and the name ({@link #idOf}).
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class FeatureFlag implements OrganizationScoped<String> {

    /** Names starting with this are the flags of Kinotic itself, which only the system sets. */
    public static final String RESERVED_NAME_PREFIX = "kinotic.";

    /**
     * The system's flag that turns on what only Kinotic Cloud offers, such as reporting sign-ups to Meta and recording
     * each organization's sign-up for the system's customer insights. Off unless the system sets it.
     */
    public static final String KINOTIC_CLOUD = RESERVED_NAME_PREFIX + "cloud";

    /** The most characters a name may hold. */
    public static final int MAX_NAME_LENGTH = 200;

    /** A name holds ASCII letters, digits, {@code .}, {@code _} and {@code -}, at most {@link #MAX_NAME_LENGTH} of them. */
    public static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{1," + MAX_NAME_LENGTH + "}$");

    private String id;

    /**
     * The flag's name, such as {@code checkout.newFlow}: the same name in each scope names the same feature, so a
     * narrower scope's flag decides for that scope over a broader one's.
     */
    private String name;

    /**
     * Owning organization: the one of the participant saving the flag, which the service enforces. The system's id,
     * {@code DomainUtil.SYSTEM_ID}, for a flag of the whole system, which a system participant saves.
     */
    private String organizationId;

    /** The application the flag is for, or {@code null} for the organization's own flag. */
    private String applicationId;

    /** The tenant of the application the flag is for, or {@code null} unless it is a tenant's. */
    private String tenantId;

    /** Whether the feature is on for the flag's scope. */
    private boolean enabled;

    private String description;

    private Date created;

    private Date updated;

    /**
     * The id of the flag {@code name} of a scope: {@code <organizationId>:<applicationId>:<tenantId>:<name>}, with an
     * empty slot for each id the scope does not have, so {@code system:::kinotic.cloud} is a flag of the whole system
     * and {@code acme:shop:globex:checkout.newFlow} one of tenant {@code globex}.
     *
     * @param organizationId the organization, or {@code DomainUtil.SYSTEM_ID} for the system
     * @param applicationId  the application within it, or {@code null} for the organization's own flag
     * @param tenantId       the tenant of the application, or {@code null} for the application's own flag
     * @param name           the flag's name
     */
    public static String idOf(String organizationId, String applicationId, String tenantId, String name) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Validate.isTrue(applicationId != null || tenantId == null, "A tenant's flag names its application");
        Validate.notBlank(name, "name cannot be blank");
        // organization, application and tenant ids are host labels and a name matches NAME_PATTERN, so none holds
        // a ':' and the separators always split the id the same way
        return organizationId + ":" + (applicationId != null ? applicationId : "") + ":"
               + (tenantId != null ? tenantId : "") + ":" + name;
    }
}
