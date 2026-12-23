package org.kinotic.domain.api.model.security;

import org.kinotic.domain.api.model.MetaAdClick;
import org.kinotic.domain.api.model.UtmTags;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentity;

import java.util.Date;

/**
 * A short-lived, single-use record capturing a sign-up in flight — held from the moment an
 * identity is established until the user completes onboarding, at which point it is consumed to
 * create the new Organization and its admin {@link ParticipantIdentity}, then deleted.
 * <p>
 * {@link #authType} records how the email was established: PASSWORD (verified by clicking the
 * emailed link) or OIDC (federated, pre-verified by the IdP, carrying {@link #oidcSubject} and
 * {@link #oidcConfigId}).
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class PendingSignUp implements PendingVerification {

    private String id;

    /** Opaque single-use token carried in the completion URL. */
    private String verificationToken;

    /** Hard expiry after which the token is invalid. */
    private Date expiresAt;

    /** Epoch milliseconds until which one completion holds this record; null while none does. */
    private Long claimedUntil;

    private Date created;

    /** Email the eventual {@link ParticipantIdentity} is created with. */
    private String email;

    /**
     * Display name for the eventual {@link ParticipantIdentity}. For OIDC this is taken from the IdP claims; an
     * email/password sign-up collects it at completion.
     */
    private String displayName;

    /** How the email was established, and so whether a password is collected at completion. */
    private AuthType authType;

    /** OIDC {@code sub} claim; null for PASSWORD. */
    private String oidcSubject;

    /** Id of the OIDC configuration that produced the identity; null for PASSWORD. */
    private String oidcConfigId;

    /** The UTM tags of the link that brought the founder to the website, or {@code null} when none are known. */
    private UtmTags utmTags;

    /** Meta's ids of the ad that brought the founder to the website, or {@code null} when none are known. */
    private MetaAdClick metaAdClick;
}
