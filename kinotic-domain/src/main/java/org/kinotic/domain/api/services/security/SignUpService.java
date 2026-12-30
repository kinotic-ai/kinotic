package org.kinotic.domain.api.services.security;

import org.kinotic.domain.api.model.MetaAdClick;
import org.kinotic.domain.api.model.UtmTags;
import io.vertx.core.Future;
import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.model.EmailTemplate;
import org.kinotic.domain.api.model.security.PendingSignUp;

/**
 * Drives every sign-up through one short-lived {@link PendingSignUp} record. Two phases:
 * <em>initiate</em> stashes the record and verifies the email (a link for local, the IdP callback
 * for OIDC); <em>complete</em> consumes the record and creates the {@link UserParticipantIdentity} — and, for a
 * brand-new organization, the organization too.
 */
public interface SignUpService {

    /**
     * Starts an email/password sign-up: validates and stores a pending record and emails a
     * verification link. The founder's name, the organization name and the password are collected later, at
     * completion. Fails while a sign-up is already pending for the email; a pending sign-up that has expired is
     * replaced.
     * <p>
     * When {@code kinotic.domain.email.enabled} is {@code false}, no email is sent and the verification link is
     * returned for the caller to open, so the address is never proven to be the caller's; an email/password sign-up
     * already pending for the email then returns its link again.
     *
     * @param email           the email to verify
     * @param emailTemplate   the verification email to send in place of Kinotic's, whose UI's {@code /signup/verify}
     *                        page the link opens, or {@code null} for Kinotic's, which opens the portal's
     * @param utmTags         the UTM tags the sign-up came with, kept on the pending record, or {@code null}
     * @param metaAdClick     Meta's ids of the ad the sign-up came from, kept on the pending record, or {@code null}
     * @return a future emitting the verification link when the UI shows it, or {@code null} once it is emailed
     * @throws IllegalArgumentException when {@code emailTemplate} is not valid, as {@link EmailTemplate} describes
     */
    Future<String> initiateLocalSignUp(String email, EmailTemplate emailTemplate, UtmTags utmTags, MetaAdClick metaAdClick);

    /**
     * Finds the pending sign-up its verification token names; fails when the token is unknown or has expired.
     */
    Future<PendingSignUp> findPendingSignUp(String token);

    /**
     * Stores a pending sign-up for an identity already verified by an OIDC provider, returning it
     * with its {@code id} and {@code verificationToken} populated. The caller supplies the verified
     * identity (and, for an existing-org registration, the {@code organizationId}).
     */
    Future<PendingSignUp> createOidcPending(PendingSignUp pending);

    /**
     * Completes an email/password sign-up: validates the token, creates the organization with the
     * given name (failing if it is taken) and the founder as its first user, with its display name and password,
     * then deletes the pending record.
     *
     * @return the founder as the new organization's participant, for the session to sign in
     */
    Future<Participant> completeLocalSignUp(String token, String displayName, String orgName, String orgDescription, String password);

    /**
     * Completes an OIDC sign-up by creating a new organization with the given name (failing if it is
     * taken) and the founder as its first user, bound to the verified identity, then deleting the pending record.
     *
     * @return the founder as the new organization's participant, for the session to sign in
     */
    Future<Participant> completeOidcWithNewOrg(String token, String orgName, String orgDescription);
}
