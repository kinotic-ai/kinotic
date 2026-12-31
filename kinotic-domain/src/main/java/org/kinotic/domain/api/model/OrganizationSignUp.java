package org.kinotic.domain.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;

import java.util.Date;

/**
 * Where and how an organization's founder signed up, recorded when the sign-up creates the organization while the
 * system's {@link FeatureFlag#KINOTIC_CLOUD} flag is on, for the system's customer insights. Only the system reads it.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class OrganizationSignUp implements Identifiable<String> {

    /** The organization's id. */
    private String id;

    /** When the sign-up created the organization. */
    private Date created;

    /** The ISO 3166-1 code of the country the founder signed up from, upper case, or {@code null} when unknown. */
    private String country;

    /**
     * The ISO 3166-2 subdivision code, within {@link #country}, of the region the founder signed up from, upper case,
     * or {@code null} when unknown.
     */
    private String region;

    /** The kind of device the founder signed up on. */
    private DeviceType deviceType;

    /** The UTM tags of the link that first brought the founder to the website, or {@code null} when it had none. */
    private UtmTags utmTags;

    /** Meta's click and ad ids of the link that first brought the founder to the website, or {@code null} when it had none. */
    private MetaAdClick metaAdClick;

    /**
     * The id the organization's delete keeps this sign-up under once it has moved it, set on the organization's own
     * record while the delete moves it, or {@code null}.
     */
    private String anonymizedAs;
}
