package org.kinotic.domain.internal.api.services.security;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.model.EmailTemplate;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.security.AuthType;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.OrganizationDnsRecordProvisioner;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.services.security.SignUpService;
import org.kinotic.domain.api.services.security.VerificationEmailAlertRecorder;
import org.kinotic.domain.internal.api.repositories.PasswordConfigurationRepository;
import org.kinotic.domain.internal.api.repositories.PendingSignUpRepository;
import org.kinotic.domain.internal.api.services.EmailService;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultSignUpService implements SignUpService {

    private static final long LOCAL_TTL_MS = 24 * 60 * 60 * 1000L; // 24 hours
    private static final long OIDC_TTL_MS = 10 * 60 * 1000L;       // 10 minutes

    private final PendingSignUpRepository pendingSignUpRepository;
    private final PasswordConfigurationRepository passwordRepository;
    private final ParticipantIdentityService identityService;
    private final OrganizationService organizationService;
    private final EmailService emailService;
    private final KinoticDomainProperties domainProperties;
    private final OrganizationDnsRecordProvisioner dnsRecordProvisioner;
    private final Optional<VerificationEmailAlertRecorder> alertRecorder;

    @Override
    public Future<String> initiateLocalSignUp(String email, EmailTemplate emailTemplate) {
        Validate.notBlank(email, "Email is required");
        emailService.validateTemplate(emailTemplate);

        String token = UUID.randomUUID().toString();
        Date now = new Date();
        PendingSignUp pending = new PendingSignUp()
                .setId(UUID.randomUUID().toString())
                .setEmail(email)
                .setAuthType(AuthType.PASSWORD)
                .setVerificationToken(token)
                .setCreated(now)
                .setExpiresAt(new Date(now.getTime() + LOCAL_TTL_MS))
                .setEmailTemplate(emailTemplate);
        return pendingSignUpRepository.findByEmail(email)
                .compose(existing -> {
                    Future<String> ret;
                    if (existing == null || existing.getExpiresAt().before(now)) {
                        // an expired record is never completed, so it gives way to the new one
                        Future<Void> cleared = existing == null
                                ? Future.succeededFuture()
                                : pendingSignUpRepository.deleteById(existing.getId());
                        // saveSync: a link the UI shows in place of an email is opened at once, and the record must
                        // be searchable by then, as it must for a repeated request to find it
                        ret = cleared.compose(v -> pendingSignUpRepository.saveSync(pending))
                                     .compose(saved -> startVerification(saved, emailTemplate));
                    } else if (existing.getAuthType() == AuthType.PASSWORD) {
                        // asking again is the person's way back to the link, when its email never arrived or no
                        // email carries it
                        ret = startVerification(existing, emailTemplate);
                    } else {
                        ret = Future.failedFuture(new IllegalArgumentException(
                                "You already started signing up with this email. Check your inbox for our link."));
                    }
                    return ret;
                });
    }

    @Override
    public Future<Void> resendVerificationEmail(String pendingSignUpId) {
        Validate.notBlank(pendingSignUpId, "pendingSignUpId is required");
        Date now = new Date();
        return pendingSignUpRepository.findById(pendingSignUpId)
                .compose(pending -> {
                    Future<Void> ret;
                    if (pending == null || pending.getAuthType() != AuthType.PASSWORD || pending.getExpiresAt().before(now)) {
                        // no email can help a sign-up that is completed or expired, so its alert goes too
                        ret = recordResolved(pendingSignUpId)
                                .compose(v -> Future.failedFuture(new IllegalArgumentException(
                                        "The sign-up is no longer pending: it was completed or has expired")));
                    } else {
                        ret = sendVerification(pending, pending.getEmailTemplate());
                    }
                    return ret;
                });
    }

    // where email is enabled, the email is sent after the caller is answered, so a slow send does not hold up the
    // page; a send that fails raises the pending sign-up's alert, from which a system user can resend it
    private Future<String> startVerification(PendingSignUp pending, EmailTemplate emailTemplate) {
        Future<String> ret;
        if (domainProperties.getDomain().getEmail().isEnabled()) {
            sendVerification(pending, emailTemplate)
                    .onFailure(err -> log.warn("Could not send the verification email of pending sign-up {}: {}",
                                               pending.getId(), err.getMessage()));
            ret = Future.succeededFuture();
        } else {
            ret = emailService.sendVerificationEmail(pending.getEmail(), pending.getVerificationToken(), emailTemplate);
        }
        return ret;
    }

    // Sends the verification email, then raises or clears the pending sign-up's alert by the outcome; completes as the
    // send did
    private Future<Void> sendVerification(PendingSignUp pending, EmailTemplate emailTemplate) {
        // composed onto a completed future so a send that throws, as one with no email endpoint configured does,
        // fails the future and raises the alert like any other failed send
        Future<String> sent = Future.succeededFuture().compose(v -> emailService.sendVerificationEmail(pending.getEmail(),
                                                                                                        pending.getVerificationToken(),
                                                                                                        emailTemplate));
        return sent.transform(outcome -> outcome.succeeded()
                                     ? recordResolved(pending.getId())
                                     : recordFailed(pending, outcome.cause()))
                   .transform(v -> sent.<Void>mapEmpty());
    }

    private Future<Void> recordFailed(PendingSignUp pending, Throwable sendFailure) {
        return updateAlert(pending.getId(), recorder -> recorder.failed(pending, sendFailure.getMessage()));
    }

    private Future<Void> recordResolved(String pendingSignUpId) {
        return updateAlert(pendingSignUpId, recorder -> recorder.resolved(pendingSignUpId));
    }

    // the alert serves system users, so a failure to update it leaves the sign-up's own outcome as it is
    private Future<Void> updateAlert(String pendingSignUpId, Function<VerificationEmailAlertRecorder, Future<Void>> update) {
        return alertRecorder.map(update)
                            .orElseGet(Future::succeededFuture)
                            .recover(err -> {
                                log.warn("Could not update the verification email alert of pending sign-up {}: {}",
                                         pendingSignUpId, err.getMessage());
                                return Future.succeededFuture();
                            });
    }

    @Override
    public Future<PendingSignUp> createOidcPending(PendingSignUp pending) {
        Validate.notBlank(pending.getOidcSubject(), "oidcSubject is required");
        Validate.notBlank(pending.getOidcConfigId(), "oidcConfigId is required");
        Validate.notBlank(pending.getEmail(), "email is required");

        Date now = new Date();
        pending.setId(UUID.randomUUID().toString())
               .setAuthType(AuthType.OIDC)
               .setVerificationToken(UUID.randomUUID().toString())
               .setCreated(now)
               .setExpiresAt(new Date(now.getTime() + OIDC_TTL_MS));
        return pendingSignUpRepository.saveSync(pending);
    }

    @Override
    public Future<Participant> completeLocalSignUp(String token, String displayName, String orgName, String orgDescription, String password) {
        Validate.notBlank(token, "Verification token is required");
        Validate.notBlank(displayName, "Display name is required");
        Validate.notBlank(orgName, "Organization name is required");
        Validate.notBlank(password, "Password is required");

        // a completed sign-up proves its email arrived, so any alert raised for the email goes
        return completeSignUp(token, pending -> createOrgWithFounder(orgName, orgDescription, pending.setDisplayName(displayName), password)
                .compose(founder -> recordResolved(pending.getId()).map(founder)));
    }

    @Override
    public Future<Participant> completeOidcWithNewOrg(String token, String orgName, String orgDescription) {
        Validate.notBlank(orgName, "Organization name is required");
        return completeSignUp(token, pending -> createOrgWithFounder(orgName, orgDescription, pending, null));
    }

    // The pending sign-up is claimed before anything is created, so concurrent completions with one token create one
    // organization; a completion that fails, a taken name among the causes, releases it for another try
    private Future<Participant> completeSignUp(String token, Function<PendingSignUp, Future<Participant>> complete) {
        return pendingSignUpRepository.findValidByToken(token)
                .compose(pendingSignUpRepository::claim)
                .compose(pending -> complete.apply(pending)
                        .compose(founder -> pendingSignUpRepository.deleteById(pending.getId()).map(founder),
                                 err -> pendingSignUpRepository.release(pending)
                                                               .onFailure(releaseErr -> log.warn("Could not release pending sign-up {}: {}",
                                                                                                 pending.getId(), releaseErr.getMessage()))
                                                               .transform(v -> Future.failedFuture(err))));
    }

    // a founder who signed up with a password signs in with it, so the organization's login takes one
    private Future<Void> takeFounderPassword(String organizationId, PendingSignUp pending) {
        Future<Void> ret;
        if (pending.getAuthType() == AuthType.OIDC) {
            ret = Future.succeededFuture();
        } else {
            Date now = new Date();
            PasswordConfiguration password = new PasswordConfiguration().setId(PasswordConfiguration.idOf(organizationId, null, null))
                                                                        .setOrganizationId(organizationId)
                                                                        .setEnabled(true)
                                                                        .setCreated(now)
                                                                        .setUpdated(now);
            ret = passwordRepository.saveSync(password, organizationId).mapEmpty();
        }
        return ret;
    }

    /**
     * Creates the organization (failing if the name is taken), the founder as its first user from the pending
     * sign-up — with {@code password} as its credential, or bound to the pending record's verified identity —
     * which makes it the organization's creator, and provisions the organization's sites subdomain at the edge.
     *
     * @return the founder as the new organization's participant
     */
    private Future<Participant> createOrgWithFounder(String orgName, String orgDescription, PendingSignUp pending, String password) {
        Organization org = new Organization().setName(orgName).setDescription(orgDescription);
        return organizationService.create(org)
                .compose(savedOrg -> {
                    OrganizationParticipantIdentity user = new OrganizationParticipantIdentity();
                    user.setOrganizationId(savedOrg.getId())
                        .setEmail(pending.getEmail())
                        .setDisplayName(pending.getDisplayName());
                    Future<OrganizationParticipantIdentity> created = pending.getAuthType() == AuthType.OIDC
                            ? identityService.createOidcUser(user, pending.getOidcConfigId(), pending.getOidcSubject())
                            : identityService.createUser(user, password);
                    return created
                            .compose(founder -> organizationService.save(savedOrg.setCreatedBy(founder.getId()))
                                                                   .compose(v -> takeFounderPassword(savedOrg.getId(), pending))
                                                                   .map(DomainUtil.createParticipant(founder))
                                                                   // a founder whose organization could not be completed goes
                                                                   // too: left behind, it could not sign in
                                                                   .recover(err -> identityService.deleteById(founder.getId())
                                                                                                  .onFailure(deleteErr -> log.warn("Could not delete the founder {} of organization {}: {}",
                                                                                                                                   founder.getId(), savedOrg.getId(), deleteErr.getMessage()))
                                                                                                  .transform(v -> Future.failedFuture(err))))
                            // and so does the organization, so its name is not held by an organization no one is in
                            .recover(err -> organizationService.deleteById(savedOrg.getId())
                                                               .transform(v -> Future.failedFuture(err)))
                            // the edge is provisioned again before the organization's first site is published, so a
                            // refusal here costs the sign-up nothing
                            .compose(founder -> dnsRecordProvisioner.ensure(savedOrg.getId())
                                                                     .recover(err -> {
                                                                         log.warn("Could not provision the sites subdomain of organization {}: {}",
                                                                                  savedOrg.getId(), err.getMessage());
                                                                         return Future.succeededFuture();
                                                                     })
                                                                     .map(founder));
                });
    }
}
