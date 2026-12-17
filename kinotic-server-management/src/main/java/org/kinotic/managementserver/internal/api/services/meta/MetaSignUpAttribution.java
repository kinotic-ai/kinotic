package org.kinotic.managementserver.internal.api.services.meta;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;

import java.util.Date;

/**
 * What the {@code Lead} event of an organization's sign-up told Meta about the visitor, kept so the organization's
 * first deployment can be reported as a {@code CompleteRegistration} Meta matches to the same visitor. Exists only
 * for a sign-up that was reported, until that deployment is.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class MetaSignUpAttribution implements Identifiable<String> {

    /** The id of the organization the sign-up created. */
    private String id;

    /** Meta's click identifier cookie, or null. */
    private String fbc;

    /** Meta's browser identifier cookie, or null. */
    private String fbp;

    /** The visitor's IP address, or null. */
    private String clientIp;

    /** The user agent of the browser that completed the sign-up, or null. */
    private String userAgent;

    /** Whether the sign-up was reported in Meta's Limited Data Use mode, which its later events are reported in too. */
    private boolean limitedDataUse;

    /** When the sign-up was reported. */
    private Date created;
}
