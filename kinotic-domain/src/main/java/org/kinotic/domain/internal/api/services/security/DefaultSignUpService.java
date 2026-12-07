package org.kinotic.domain.internal.api.services.security;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.common.api.oidc.OidcProviderType;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.model.EmailTemplate;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.security.AuthType;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.OrganizationDnsRecordProvisioner;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.services.security.SignUpService;
import org.kinotic.domain.internal.api.repositories.OidcBindingRepository;
import org.kinotic.domain.internal.api.repositories.PasswordConfigurationRepository;
import org.kinotic.domain.internal.api.repositories.PendingSignUpRepository;
import org.kinotic.domain.internal.api.services.EmailService;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultSignUpService implements SignUpService {

    private static final long LOCAL_TTL_MS = 24 * 60 * 60 * 1000L; // 24 hours
    private static final long OIDC_TTL_MS = 10 * 60 * 1000L;       // 10 minutes
    private static final int EXPIRED_PAGE_SIZE = 500;

    private final PendingSignUpRepository pendingSignUpRepository;
    private final PasswordConfigurationRepository passwordRepository;
    private final OidcBindingRepository bindingRepository;
    private final OidcConfigurationService oidcConfigurationService;
    private final ParticipantIdentityService identityService;
    private final OrganizationService organizationService;
    private final EmailService emailService;
    private final KinoticDomainProperties domainProperties;
    private final OrganizationDnsRecordProvisioner dnsRecordProvisioner;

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
                .setExpiresAt(new Date(now.getTime() + LOCAL_TTL_MS));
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
                                     .compose(saved -> emailService.sendVerificationEmail(email, token, emailTemplate));
                    } else if (existing.getAuthType() == AuthType.PASSWORD && !domainProperties.getDomain().getEmail().isEnabled()) {
                        // no email carries the link, so asking again is the only way back to it
                        ret = emailService.sendVerificationEmail(existing.getEmail(), existing.getVerificationToken(), emailTemplate);
                    } else {
                        ret = Future.failedFuture(new IllegalArgumentException(
                                "A sign-up is already pending for this email. Check your inbox for the verification link."));
                    }
                    return ret;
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

        return completeSignUp(token, pending -> createOrgWithFounder(orgName, orgDescription, pending.setDisplayName(displayName), password));
    }

    @Override
    public Future<Participant> completeOidcWithNewOrg(String token, String orgName, String orgDescription) {
        Validate.notBlank(orgName, "Organization name is required");
        return completeSignUp(token, pending -> createOrgWithFounder(orgName, orgDescription, pending, null));
    }

    @Override
    public Future<Long> countUnfinishedGitHubSignUps() {
        return CursorPaging.readAll(pendingSignUpRepository::findExpiredOidc, EXPIRED_PAGE_SIZE, Sort.by("id"))
                .compose(expired -> {
                    // a person who started more than once left a record for each attempt
                    Map<String, Set<String>> subjectsByConfig =
                            expired.stream().collect(Collectors.groupingBy(PendingSignUp::getOidcConfigId,
                                                                           Collectors.mapping(PendingSignUp::getOidcSubject, Collectors.toSet())));
                    return oidcConfigurationService.findAllById(subjectsByConfig.keySet())
                            .compose(configs -> {
                                List<Future<Long>> counts =
                                        configs.stream()
                                               .filter(config -> config.getProvider() == OidcProviderType.GITHUB)
                                               .map(config -> countUnbound(config.getId(), subjectsByConfig.get(config.getId())))
                                               .toList();
                                return Future.all(counts).map(all -> all.<Long>list().stream().mapToLong(Long::longValue).sum());
                            });
                });
    }

    // a subject bound to an organization's user finished a later attempt, or signs in to an organization it already had
    private Future<Long> countUnbound(String oidcConfigId, Set<String> subjects) {
        return bindingRepository.findOrganizationBoundSubjects(oidcConfigId, subjects)
                                .map(bound -> subjects.stream().filter(subject -> !bound.contains(subject)).count());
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
