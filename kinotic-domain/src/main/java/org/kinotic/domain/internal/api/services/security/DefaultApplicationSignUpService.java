package org.kinotic.domain.internal.api.services.security;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.exceptions.ExistingTenantException;
import org.kinotic.domain.api.exceptions.ExistingUserException;
import org.kinotic.domain.api.exceptions.UnverifiedEmailException;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.Tenant;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.security.ApplicationLoginProvider;
import org.kinotic.domain.api.model.security.ApplicationOidcConfiguration;
import org.kinotic.domain.api.model.security.LoginProviderType;
import org.kinotic.domain.api.model.security.LoginScope;
import org.kinotic.domain.api.model.security.OidcConfiguration;
import org.kinotic.domain.api.model.security.OwnedOidcConfiguration;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.api.model.security.PendingApplicationSignUp;
import org.kinotic.domain.api.model.security.SignUpDetails;
import org.kinotic.domain.api.model.security.TenantOidcConfiguration;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.common.api.oidc.OAuth2Util;
import org.kinotic.domain.api.repositories.TenantRepository;
import org.kinotic.domain.api.services.security.RoleService;
import org.kinotic.domain.api.services.security.ApplicationSignUpService;
import org.kinotic.domain.api.services.security.InviteService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.PasswordConfigurationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.internal.api.repositories.PendingApplicationSignUpRepository;
import org.kinotic.domain.internal.api.services.EmailService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultApplicationSignUpService implements ApplicationSignUpService {

    private static final long PASSWORD_SIGN_UP_TTL_MS = 24 * 60 * 60 * 1000L;
    private static final int MAX_DISPLAY_NAME_LENGTH = 200;

    private final OidcConfigurationService oidcConfigurationService;
    private final PasswordConfigurationService passwordConfigurationService;
    private final ParticipantIdentityService identityService;
    private final InviteService inviteService;
    private final PendingApplicationSignUpRepository pendingRepository;
    private final TenantRepository tenantRepository;
    private final RoleService roleService;
    private final EmailService emailService;
    private final KinoticDomainProperties domainProperties;

    @Override
    public Future<List<ApplicationLoginProvider>> findLoginProviders(LoginScope scope) {
        Validate.notNull(scope, "scope cannot be null");
        ApplicationKey application = scope.applicationKey();
        Future<PasswordConfiguration> password = passwordConfigurationService.findOffered(application.organizationId(), application.applicationId(), scope.tenantId());
        Future<List<OidcConfiguration>> providers = oidcConfigurationService.findEnabledForScope(application.organizationId(), application.applicationId(), scope.tenantId());
        return Future.all(password, providers).map(v -> {
            List<ApplicationLoginProvider> ret = new ArrayList<>();
            if (password.result() != null) {
                ret.add(new ApplicationLoginProvider(password.result().getId(), LoginProviderType.PASSWORD, PasswordConfiguration.NAME,
                                                     null, signsUp(scope, password.result())));
            }
            providers.result().forEach(configuration -> ret.add(new ApplicationLoginProvider(configuration.getId(), LoginProviderType.OIDC,
                                                                                             configuration.getName(), configuration.getProvider(),
                                                                                             signsUp(scope, configuration))));
            return ret;
        });
    }

    @Override
    public Future<ApplicationParticipantIdentity> findOrCreateOidcUser(LoginScope scope,
                                                                       OwnedOidcConfiguration configuration,
                                                                       Map<String, Object> verifiedClaims,
                                                                       String companyName) {
        Validate.notNull(scope, "scope cannot be null");
        Validate.notNull(configuration, "configuration cannot be null");
        ApplicationKey application = scope.applicationKey();
        // bound by the identifier the provider gives the person under every client, so a configuration switched between
        // Kinotic's registration and the organization's own still finds the users it signed up
        String subject = OAuth2Util.stableSubject(verifiedClaims, configuration.getProvider());
        Validate.notBlank(subject, "The verified claims carry no subject");
        return identityService.findApplicationUserByOidcIdentity(configuration.getId(), subject, application.organizationId(), application.applicationId())
                              .compose(found -> {
                                  Future<ApplicationParticipantIdentity> ret;
                                  if (found != null) {
                                      ret = Future.succeededFuture(scope.memberOf(found));
                                  } else {
                                      ret = claim(scope, configuration, subject, verifiedClaims)
                                              // a person founding a tenant names its company, so a sign-in naming none
                                              // signs no one up
                                              .compose(claimed -> claimed != null || !signsUp(scope, configuration)
                                                                          || (foundsTenant(scope) && StringUtils.isBlank(companyName))
                                                      ? Future.succeededFuture(claimed)
                                                      : createOidcUser(scope, configuration, subject, verifiedClaims, companyName));
                                  }
                                  return ret;
                              });
    }

    // the user an administrator added to scope under the email the claims prove, which the identity claims on its first
    // sign-in, spending the invitation it was sent
    private Future<ApplicationParticipantIdentity> claim(LoginScope scope,
                                                         OwnedOidcConfiguration configuration,
                                                         String subject,
                                                         Map<String, Object> verifiedClaims) {
        String email = OAuth2Util.stringClaim(verifiedClaims, "email");
        // an email a stranger's directory can set claims no one, as it signs no one up
        boolean proven = email != null && OidcConfigurationService.isEmailProven(verifiedClaims, configuration);
        return proven
                ? identityService.claimProvisionedApplicationUser(configuration.getId(), subject, email, scope)
                                 .compose(claimed -> claimed != null
                                         ? inviteService.deletePendingInvite(claimed.getEmail(), claimed.getOrganizationId(), claimed.getApplicationId()).map(claimed)
                                         : Future.succeededFuture())
                : Future.succeededFuture();
    }

    private Future<ApplicationParticipantIdentity> createOidcUser(LoginScope scope,
                                                                  OwnedOidcConfiguration configuration,
                                                                  String subject,
                                                                  Map<String, Object> verifiedClaims,
                                                                  String companyName) {
        // where every directory at the provider is admitted, the email the provider vouches for may be one a stranger's
        // directory set, and a user created under it would hold the email against its owner; a configuration naming one
        // directory trusts that directory's administrator, as its owner chose to
        if (!OidcConfigurationService.isEmailProven(verifiedClaims, configuration)) {
            return Future.failedFuture(new UnverifiedEmailException("The provider does not prove the email belongs to the person signing in"));
        }
        String email = OAuth2Util.stringClaim(verifiedClaims, "email");
        ApplicationParticipantIdentity user = newUser(scope.applicationKey(), email, OAuth2Util.firstPresent(verifiedClaims, "name", "preferred_username", "email"));
        // the system gives a user of the application a tenant of its own; a tenant's login creates the tenant's user
        user.setTenantId(scope.tenantId());
        return signUp(scope, user, companyName, joining -> identityService.createOidcUser(joining, configuration.getId(), subject));
    }

    // Whether a person signing up at the login of scope founds a tenant: the application's own login, where the
    // application's administrators manage its tenants
    private static boolean foundsTenant(LoginScope scope) {
        return scope.tenantId() == null && scope.application().getTenantManagement() == TenantManagement.TENANT_ADMINISTRATORS;
    }

    // Creates the user a sign-up at the login of scope is for. A person founding a tenant is created in the tenant
    // made for the company they name, and holds the tenant's admin role
    private Future<ApplicationParticipantIdentity> signUp(LoginScope scope,
                                                          ApplicationParticipantIdentity user,
                                                          String companyName,
                                                          Function<ApplicationParticipantIdentity, Future<ApplicationParticipantIdentity>> create) {
        Future<ApplicationParticipantIdentity> ret;
        if (foundsTenant(scope)) {
            Application application = scope.application();
            String tenantId = DomainUtil.slugifyId(companyName);
            DomainUtil.validateTenantId(tenantId);
            Date now = new Date();
            Tenant tenant = new Tenant().setId(tenantId)
                                        .setOrganizationId(application.getOrganizationId())
                                        .setApplicationId(application.getId())
                                        .setName(companyName.trim())
                                        .setCreated(now)
                                        .setUpdated(now);
            user.setTenantId(tenantId);
            ret = tenantRepository.create(tenant, application.getOrganizationId())
                                  .recover(err -> Future.failedFuture(err instanceof AlreadyExistsException
                                          ? new ExistingTenantException("'" + tenant.getName() + "' has already signed up; ask its administrator for an invitation")
                                          : err))
                                  // the tenant is made for its first user, so one whose user was refused is deleted
                                  // and leaves the company's name free
                                  .compose(created -> create.apply(user)
                                                            .recover(err -> tenantRepository.deleteById(application.getId(), tenantId, application.getOrganizationId())
                                                                                            .transform(deleted -> Future.failedFuture(err))))
                                  .compose(created -> administering(application, created));
        } else {
            ret = create.apply(user);
        }
        return ret;
    }

    // Grants the founder of a tenant the tenant's admin role. The founder is signed up whether or not the grant can be
    // made, since its account exists by now and could not be created again. The error alerts the operators, so it names
    // everything a grant made by hand takes
    private Future<ApplicationParticipantIdentity> administering(Application application, ApplicationParticipantIdentity founder) {
        String roleId = AuthzNameUtil.roleId(AuthzConstants.TENANT_TYPE, AuthzConstants.ADMIN);
        return roleService.grant(application, new Subject(SubjectType.USER, founder.getId()), roleId,
                                 new Resource(AuthzConstants.TENANT_TYPE, founder.getTenantId()))
                          .map(founder)
                          .otherwise(err -> {
                              log.error("Tenant {} of application {} of organization {} has no administrator: grant {} on it to its founder, user {}. The grant made at sign-up failed",
                                        founder.getTenantId(), application.getId(), application.getOrganizationId(), roleId, founder.getId(), err);
                              return founder;
                          });
    }

    @Override
    public Future<String> initiatePasswordSignUp(LoginScope scope, String email, String uiOrigin) {
        Validate.notNull(scope, "scope cannot be null");
        Validate.isTrue(email != null && email.contains("@"), "A valid email is required");
        Validate.notBlank(uiOrigin, "The UI the verification link opens is required");
        String address = DomainUtil.normalizeEmail(email);
        ApplicationKey application = scope.applicationKey();
        return requirePasswordSignUp(scope)
                .compose(v -> identityService.findApplicationUserByEmail(address, application.organizationId(), application.applicationId()))
                .compose(existing -> {
                    Future<String> ret;
                    if (existing == null) {
                        ret = sendVerification(scope.application(), address, uiOrigin);
                    } else if (emailEnabled()) {
                        // the caller learns nothing either way; the person who holds the email signs in
                        ret = Future.succeededFuture();
                    } else {
                        // the link goes to whoever asks, so no answer here can keep which emails have a user secret
                        ret = Future.failedFuture(new ExistingUserException("This email already has an account; sign in instead"));
                    }
                    return ret;
                });
    }

    // one sign-up per email is pending at a time, so repeated requests for an address send it one link a day
    private Future<String> sendVerification(Application application, String email, String uiOrigin) {
        return pendingRepository.findByEmail(email, application.getOrganizationId(), application.getId())
                                .compose(earlier -> {
                                    Future<String> ret;
                                    if (earlier != null && earlier.getExpiresAt().after(new Date())) {
                                        // no email carries the link while email is disabled, so asking again is the
                                        // only way back to it
                                        ret = emailEnabled()
                                                ? Future.succeededFuture()
                                                : emailService.sendApplicationSignUpEmail(email, application.getName(),
                                                                                          earlier.getVerificationToken(), uiOrigin);
                                    } else {
                                        Future<Void> cleared = earlier != null ? pendingRepository.deleteById(earlier.getId()) : Future.succeededFuture();
                                        ret = cleared.compose(v -> savePendingAndSend(application, email, uiOrigin));
                                    }
                                    return ret;
                                });
    }

    private Future<String> savePendingAndSend(Application application, String email, String uiOrigin) {
        Date now = new Date();
        PendingApplicationSignUp pending = new PendingApplicationSignUp()
                .setId(UUID.randomUUID().toString())
                .setVerificationToken(DomainUtil.generateUrlSafeToken(32))
                .setCreated(now)
                .setExpiresAt(new Date(now.getTime() + PASSWORD_SIGN_UP_TTL_MS))
                .setEmail(email)
                .setOrganizationId(application.getOrganizationId())
                .setApplicationId(application.getId());
        // refreshed before the email goes, so a request repeated right away finds this one
        return pendingRepository.saveSync(pending)
                                .compose(saved -> emailService.sendApplicationSignUpEmail(email, application.getName(),
                                                                                          pending.getVerificationToken(), uiOrigin)
                                                              // sendVerification sends nothing while a pending sign-up is
                                                              // valid, so one whose email never went would refuse the
                                                              // address a link for the whole TTL
                                                              .recover(err -> pendingRepository.deleteById(pending.getId())
                                                                                               .transform(v -> Future.failedFuture(err))));
    }

    @Override
    public Future<ApplicationParticipantIdentity> completePasswordSignUp(LoginScope scope, String token, String password, SignUpDetails details) {
        Validate.notNull(scope, "scope cannot be null");
        Validate.notNull(details, "details cannot be null");
        String displayName = details.displayName();
        // isTrue rather than notBlank, which throws NullPointerException for an absent value
        Validate.isTrue(StringUtils.isNotBlank(token), "The verification token is required");
        Validate.isTrue(StringUtils.isNotBlank(password), "A password is required");
        Validate.isTrue(displayName == null || displayName.length() <= MAX_DISPLAY_NAME_LENGTH,
                        "A display name is at most %d characters", MAX_DISPLAY_NAME_LENGTH);
        Validate.isTrue(!foundsTenant(scope) || StringUtils.isNotBlank(details.companyName()), "A company name is required to sign up");
        ApplicationKey application = scope.applicationKey();
        return requirePasswordSignUp(scope)
                .compose(v -> pendingRepository.findValidByToken(token))
                .compose(pending -> {
                    // a token carried to another application's host signs up no one there
                    Validate.isTrue(application.equals(new ApplicationKey(pending.getOrganizationId(), pending.getApplicationId())),
                                    "Invalid or already consumed token.");
                    // claimed before the user is created, so concurrent completions with one token create one user;
                    // a creation that fails releases the sign-up for another try
                    return pendingRepository.claim(pending)
                            .compose(claimed -> signUp(scope, newUser(application, claimed.getEmail(), StringUtils.isNotBlank(displayName) ? displayName : null),
                                                       details.companyName(), joining -> identityService.createUser(joining, password))
                                    .compose(created -> pendingRepository.deleteById(claimed.getId()).map(created),
                                             err -> pendingRepository.release(claimed)
                                                                     .transform(released -> Future.failedFuture(err))));
                });
    }

    @Override
    public Future<Void> deletePendingSignUps(String organizationId, String applicationId) {
        return pendingRepository.deleteAllForApplication(organizationId, applicationId);
    }

    @Override
    public Future<Boolean> offersPasswordSignUp(LoginScope scope) {
        Validate.notNull(scope, "scope cannot be null");
        ApplicationKey application = scope.applicationKey();
        return passwordConfigurationService.findOffered(application.organizationId(), application.applicationId(), scope.tenantId())
                                           .map(offered -> signsUp(scope, offered));
    }

    private Future<Void> requirePasswordSignUp(LoginScope scope) {
        return offersPasswordSignUp(scope).compose(offered -> offered
                ? Future.<Void>succeededFuture()
                : Future.failedFuture(new IllegalStateException("The login does not offer sign-up with an email and a password")));
    }

    private boolean emailEnabled() {
        return domainProperties.getDomain().getEmail().isEnabled();
    }

    // whether a new person signs up with an email and a password at the login of scope, which offers password
    private static boolean signsUp(LoginScope scope, PasswordConfiguration offered) {
        return offered != null && offered.isCreateUserOnSignIn() && admitsNewUsers(scope);
    }

    // whether a new person signs up through configuration at the login of scope: a tenant's own configuration admits
    // people into the tenant, the application's into tenants of their own
    private static boolean signsUp(LoginScope scope, OidcConfiguration configuration) {
        boolean ret;
        if (configuration instanceof TenantOidcConfiguration forTenant) {
            // only at its tenant's login: at the application's, the user it created would belong to no tenant
            ret = forTenant.isCreateUserOnSignIn() && forTenant.getTenantId().equals(scope.tenantId());
        } else if (configuration instanceof ApplicationOidcConfiguration forApplication) {
            ret = forApplication.isCreateUserOnSignIn() && admitsNewUsers(scope);
        } else {
            ret = false;
        }
        return ret;
    }

    // a new user of the application gets a tenant of its own, the system's or the one founded for its company; a
    // tenant's administrators decide who joins a tenant, so no method of the application's admits a person into one
    private static boolean admitsNewUsers(LoginScope scope) {
        return scope.tenantId() == null;
    }

    private static ApplicationParticipantIdentity newUser(ApplicationKey application, String email, String displayName) {
        ApplicationParticipantIdentity ret = new ApplicationParticipantIdentity();
        ret.setOrganizationId(application.organizationId())
           .setApplicationId(application.applicationId());
        ret.setEmail(email)
           .setDisplayName(displayName);
        return ret;
    }
}
