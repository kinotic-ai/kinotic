package org.kinotic.domain.internal.api.services.security;

import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.utils.DomainUtil;
import io.vertx.core.Future;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.ApplicationOidcConfiguration;
import org.kinotic.domain.api.model.security.ApplicationSocialOidcConfiguration;
import org.kinotic.domain.api.model.security.ClientRegistrationType;
import org.kinotic.domain.api.model.security.ManagedOidcConfiguration;
import org.kinotic.domain.api.model.security.ManagedSignIn;
import org.kinotic.domain.api.model.security.OidcConfiguration;
import org.kinotic.common.api.oidc.OidcProviderType;
import org.kinotic.domain.api.model.security.OrganizationOidcConfiguration;
import org.kinotic.domain.api.model.security.OrgSignupOidcConfiguration;
import org.kinotic.domain.api.model.security.SystemOidcConfiguration;
import org.kinotic.domain.api.model.security.OwnedOidcConfiguration;
import org.kinotic.domain.api.model.security.TenantOidcConfiguration;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.TenantRepository;
import org.kinotic.domain.api.services.SecretStorageService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.internal.api.ee.services.security.EnterpriseIdentityProviders;
import org.kinotic.domain.internal.api.repositories.OidcConfigurationRepository;
import org.kinotic.domain.internal.api.services.AbstractCrudService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class DefaultOidcConfigurationService extends AbstractCrudService<OidcConfiguration> implements OidcConfigurationService {

    private final OidcConfigurationRepository oidcRepository;
    private final ApplicationRepository applicationRepository;
    private final TenantRepository tenantRepository;
    private final SecretStorageService secretStorageService;
    private final SecurityContext securityContext;
    private final MemberSignInGuard signInGuard;
    private final GoogleIdentityProvider googleIdentityProvider;
    private final EnterpriseIdentityProviders enterpriseIdentityProviders;

    public DefaultOidcConfigurationService(OidcConfigurationRepository repository,
                                           ApplicationRepository applicationRepository,
                                           TenantRepository tenantRepository,
                                           SecretStorageService secretStorageService,
                                           SecurityContext securityContext,
                                           MemberSignInGuard signInGuard,
                                           GoogleIdentityProvider googleIdentityProvider,
                                           EnterpriseIdentityProviders enterpriseIdentityProviders) {
        super(repository);
        this.oidcRepository = repository;
        this.applicationRepository = applicationRepository;
        this.tenantRepository = tenantRepository;
        this.secretStorageService = secretStorageService;
        this.securityContext = securityContext;
        this.signInGuard = signInGuard;
        this.googleIdentityProvider = googleIdentityProvider;
        this.enterpriseIdentityProviders = enterpriseIdentityProviders;
    }

    @Override
    protected Future<Void> beforeSave(OidcConfiguration entity) {
        Validate.notNull(entity.getName(), "OidcConfiguration name cannot be null");
        Validate.notNull(entity.getProvider(), "OidcConfiguration provider cannot be null");
        requireOwner(entity);
        Future<Void> ret = Future.succeededFuture();
        if (entity instanceof OwnedOidcConfiguration owned) {
            // the organization names its account at the provider, never a URL: the kind's template decides the
            // issuer, so the server only ever connects to the provider's own hosts. A configuration signing in through
            // Kinotic's registration uses none of its own client fields, which it keeps unchecked for a switch back
            if (owned instanceof ApplicationOidcConfiguration forApplication) {
                Validate.notNull(forApplication.getClientRegistrationType(), "ApplicationOidcConfiguration clientRegistrationType cannot be null");
            }
            if (OidcConfigurationService.isManaged(owned)) {
                owned.setAuthority(null);
            } else {
                // a configuration signing in through its own client names it, or every sign-in fails at the provider
                Validate.isTrue(StringUtils.isNotBlank(owned.getClientId()),
                                "%s needs the client id of its registration with the provider", owned.getClass().getSimpleName());
                owned.setAuthority(authorityOf(owned.getProvider(), owned.getProviderAccount()));
            }
            if (signsInAddedUsers(owned)) {
                // an organization's members and the system's users are added by its administrators, whom its provider then signs in
                Validate.isTrue(!owned.isCreateUserOnSignIn(),
                                "An organization's own login and the system's admit the users their administrators added; createUserOnSignIn"
                                        + " applies to an application's or a tenant's configuration");
                // the organization's login claims a pending member on the email the provider asserts, which only the
                // organization's own directory may vouch for
                Validate.isTrue(!owned.getProvider().admitsEveryDirectory(owned.getProviderAccount()),
                                "An organization's own login and the system's name one directory of their own, not '%s', which admits every directory",
                                owned.getProviderAccount());
            } else if (owned instanceof ApplicationOidcConfiguration forApplication) {
                Validate.isTrue(StringUtils.isNotBlank(forApplication.getApplicationId()), "Application id must be set on ApplicationOidcConfiguration");
                // the application whose login the configuration is offered at must be the organization's own
                ret = applicationRepository.requireById(forApplication.getApplicationId(), forApplication.getOrganizationId()).mapEmpty();
            } else if (owned instanceof TenantOidcConfiguration forTenant) {
                ret = requireTenant(forTenant.getOrganizationId(), forTenant.getApplicationId(), forTenant.getTenantId());
            }
        } else if (entity instanceof ApplicationSocialOidcConfiguration social && social.isEnabled()) {
            ret = requireOnlyEnabledRegistration(social);
        }
        Future<OidcConfiguration> existing;
        if (entity.getId() == null) {
            entity.setId(UUID.randomUUID().toString());
            entity.setCreated(new Date());
            existing = ret.map(v -> null);
        } else {
            // the index holds every owner's rows under raw ids, so the row the id names must be the caller's too
            existing = ret.compose(v -> oidcRepository.findById(entity.getId())).map(found -> {
                if (found != null) {
                    requireOwner(found);
                    // the kind is the scope the configuration is offered at and keys its bindings, so a row never changes it
                    Validate.isTrue(found.getClass() == entity.getClass(), "Configuration %s is a %s, which a %s cannot replace",
                                    entity.getId(), found.getClass().getSimpleName(), entity.getClass().getSimpleName());
                    // an owned configuration's users are bound to identities its provider asserted, so it keeps that provider
                    Validate.isTrue(!(found instanceof OwnedOidcConfiguration) || found.getProvider() == entity.getProvider(),
                                    "Configuration %s signs in with %s, which it keeps; add a configuration for %s",
                                    entity.getId(), found.getProvider().key(), entity.getProvider().key());
                }
                return found;
            });
        }
        entity.setUpdated(new Date());
        // switching to Kinotic's registration needs an enabled one of the kind; a configuration already using it saves
        // without one, so its organization can still disable, rename or delete the secret of one the system stopped offering
        return existing.compose(found -> (OidcConfigurationService.isManaged(entity) && !OidcConfigurationService.isManaged(found)
                ? requireManagedRegistration(entity.getProvider())
                : Future.<Void>succeededFuture())
                .compose(v -> found instanceof OwnedOidcConfiguration offered && signsInAddedUsers(offered) && found.isEnabled() && !entity.isEnabled()
                        ? signInGuard.requireMembersKeepSignInWithout(offered.getOrganizationId(), found.getId())
                        : Future.succeededFuture()));
    }

    private String authorityOf(OidcProviderType provider, String providerAccount) {
        String ret;
        if (provider == OidcProviderType.GOOGLE) {
            ret = googleIdentityProvider.authority(providerAccount);
        } else if (enterpriseIdentityProviders.supports(provider)) {
            ret = enterpriseIdentityProviders.authority(provider, providerAccount);
        } else {
            throw new IllegalArgumentException(("A %s provider cannot be configured with a client of its own on this server;"
                    + " Okta and Microsoft Entra are Kinotic Enterprise Features").formatted(provider.key()));
        }
        return ret;
    }

    // whether configuration is of an organization's own login or the system's, whose users sign in through it once added
    private static boolean signsInAddedUsers(OwnedOidcConfiguration configuration) {
        return configuration instanceof OrganizationOidcConfiguration || configuration instanceof SystemOidcConfiguration;
    }

    @Override
    protected Future<Void> beforeDelete(String id) {
        return oidcRepository.findById(id).compose(existing -> {
            Future<Void> ret;
            if (existing == null) {
                ret = Future.succeededFuture();
            } else {
                requireOwner(existing);
                ret = (existing instanceof OwnedOidcConfiguration offered && signsInAddedUsers(offered) && existing.isEnabled()
                        ? signInGuard.requireMembersKeepSignInWithout(offered.getOrganizationId(), id)
                        : Future.<Void>succeededFuture())
                        .compose(v -> existing instanceof OwnedOidcConfiguration owned
                                ? secretStorageService.deleteSecret(owned.getOrganizationId(), id)
                                : Future.succeededFuture());
            }
            return ret;
        });
    }

    /**
     * Requires the bound participant to be the owner of {@code configuration}'s kind: a system participant
     * for a managed registration, since that row names a secret of the system's and is offered to
     * every organization; a participant of the named organization for an organization's, or, for a tenant's, a
     * participant of that tenant; a system participant for the system's own, which alone is kept under the
     * system's id.
     *
     * @throws IllegalStateException  if no participant is bound to the current context
     * @throws AuthorizationException if the participant is not the owner
     */
    private void requireOwner(OidcConfiguration configuration) {
        switch (configuration) {
            case ManagedOidcConfiguration _ -> securityContext.requireParticipant(SystemParticipant.class);
            case OwnedOidcConfiguration owned -> {
                Validate.notBlank(owned.getOrganizationId(), "Organization id must be set on %s", owned.getClass().getSimpleName());
                Participant participant = securityContext.requireParticipant(Participant.class);
                if (participant instanceof ApplicationParticipant ofTenant) {
                    // a tenant's own participant writes the configurations of its tenant's login, and no other
                    ParticipantScope written = owned instanceof TenantOidcConfiguration forTenant
                            ? new ParticipantScope(forTenant.getOrganizationId(), forTenant.getApplicationId(), forTenant.getTenantId())
                            : null;
                    if (ofTenant.getTenantId() == null || !ofTenant.getScope().equals(written)) {
                        throw new AuthorizationException("Cannot write " + owned.getClass().getSimpleName() + " of another scope than the caller's tenant");
                    }
                } else {
                    String orgId = DomainUtil.signInOwnerIdOf(participant);
                    // the system's kind is the only one kept under the system's id, so neither owner can write the other's
                    Validate.isTrue(DomainUtil.SYSTEM_ID.equals(owned.getOrganizationId()) == (owned instanceof SystemOidcConfiguration),
                                    "%s cannot be kept under '%s'", owned.getClass().getSimpleName(), owned.getOrganizationId());
                    if (!orgId.equals(owned.getOrganizationId())) {
                        throw new AuthorizationException("Cannot write " + owned.getClass().getSimpleName() + " with organizationId '"
                                                         + owned.getOrganizationId() + "' while authenticated as organization '"
                                                         + orgId + "'");
                    }
                }
            }
        }
    }

    private String requireOrganizationId() {
        return securityContext.requireParticipant(OrganizationParticipant.class).getOrganizationId();
    }

    // a configuration using Kinotic's registration signs in through the system's registration of its provider kind
    private Future<Void> requireManagedRegistration(OidcProviderType provider) {
        return enabledRegistrations().map(registrations -> {
            Validate.isTrue(registrations.containsKey(provider), "Kinotic manages no sign-in with %s; use the application's own credentials", provider.key());
            return null;
        });
    }

    // an application's configuration of a kind signs in through the system's one enabled registration of that kind
    private Future<Void> requireOnlyEnabledRegistration(ApplicationSocialOidcConfiguration registration) {
        return enabledRegistrations().map(registrations -> {
            ApplicationSocialOidcConfiguration enabled = registrations.get(registration.getProvider());
            if (enabled != null && !enabled.getId().equals(registration.getId())) {
                throw new IllegalArgumentException("The system's registration " + enabled.getId() + " signs in with "
                                                   + registration.getProvider().key() + " already; disable it first");
            }
            return null;
        });
    }

    // the tenant whose login a TenantOidcConfiguration is offered at must be one of the organization's application's
    private Future<Void> requireTenant(String orgId, String applicationId, String tenantId) {
        Validate.isTrue(StringUtils.isNotBlank(applicationId), "Application id must be set on TenantOidcConfiguration");
        Validate.isTrue(StringUtils.isNotBlank(tenantId), "Tenant id must be set on TenantOidcConfiguration");
        return tenantRepository.findById(applicationId, tenantId, orgId).map(tenant -> {
            Validate.isTrue(tenant != null, "Application %s of organization %s has no tenant %s", applicationId, orgId, tenantId);
            return null;
        });
    }

    @Override
    public Future<List<OrgSignupOidcConfiguration>> findEnabledOrgSignupProviders() {
        return oidcRepository.findEnabledOrgSignup();
    }

    @Override
    public Future<OrgSignupOidcConfiguration> findEnabledOrgSignupByProvider(OidcProviderType provider) {
        Validate.notNull(provider, "provider cannot be null");
        return oidcRepository.findEnabledOrgSignupByProvider(provider);
    }

    @Override
    public Future<OrgSignupOidcConfiguration> findOrgSignupById(String id) {
        Validate.notBlank(id, "id cannot be blank");
        return oidcRepository.findOrgSignupById(id);
    }

    @Override
    public Future<List<ApplicationSocialOidcConfiguration>> findEnabledAppSocialRegistrations() {
        return oidcRepository.findEnabledSocial();
    }

    @Override
    public Future<List<OidcConfiguration>> findEnabledForScope(String organizationId, String applicationId, String tenantId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        if (tenantId != null) {
            Validate.notBlank(applicationId, "applicationId is required when tenantId is supplied");
        }
        Future<List<? extends OidcConfiguration>> own = oidcRepository.findEnabledOwnedByScope(organizationId, applicationId, tenantId)
                                                                       .map(owned -> owned);
        Future<List<OidcConfiguration>> ret;
        if (DomainUtil.SYSTEM_ID.equals(organizationId)) {
            ret = own.map(List::copyOf);
        } else if (applicationId == null) {
            // an organization's login offers the system's org sign-up registrations before its own
            ret = concat(oidcRepository.findEnabledOrgSignup().map(signup -> signup), own);
        } else if (tenantId == null) {
            // a configuration using Kinotic's registration is offered while the system holds an enabled one of its kind
            ret = own.compose(owned -> owned.stream().anyMatch(OidcConfigurationService::isManaged)
                    ? enabledRegistrations().map(registrations -> owned.stream()
                                                                       .filter(configuration -> !OidcConfigurationService.isManaged(configuration)
                                                                                                || registrations.containsKey(configuration.getProvider()))
                                                                       .map(configuration -> (OidcConfiguration) configuration)
                                                                       .toList())
                    : Future.succeededFuture(List.copyOf(owned)));
        } else {
            // a tenant's login offers the tenant's own providers before everything the application's offers
            ret = concat(own, findEnabledForScope(organizationId, applicationId, null).map(offered -> offered));
        }
        return ret;
    }

    private static Future<List<OidcConfiguration>> concat(Future<List<? extends OidcConfiguration>> first,
                                                          Future<List<? extends OidcConfiguration>> second) {
        return Future.all(first, second).map(cf -> {
            List<OidcConfiguration> offered = new ArrayList<>(cf.<List<OidcConfiguration>>resultAt(0));
            offered.addAll(cf.<List<OidcConfiguration>>resultAt(1));
            return offered;
        });
    }

    @Override
    public Future<OidcConfiguration> findOffered(String configurationId, String organizationId, String applicationId, String tenantId) {
        Validate.notBlank(configurationId, "configurationId cannot be blank");
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        if (tenantId != null) {
            Validate.notBlank(applicationId, "applicationId is required when tenantId is supplied");
        }
        return oidcRepository.findById(configurationId)
                             .compose(configuration -> {
                                 Future<Boolean> offered = switch (configuration) {
                                     case OwnedOidcConfiguration owned when signsInAddedUsers(owned) ->
                                             Future.succeededFuture(applicationId == null && organizationId.equals(owned.getOrganizationId()));
                                     // offered at the application's login and at every one of its tenants'
                                     // one using Kinotic's registration while the system holds an enabled one of its kind,
                                     // as findEnabledForScope lists it
                                     case ApplicationOidcConfiguration owned when OidcConfigurationService.isManaged(owned) ->
                                             managedRegistration(owned, organizationId, applicationId).map(Objects::nonNull);
                                     case ApplicationOidcConfiguration owned ->
                                             Future.succeededFuture(organizationId.equals(owned.getOrganizationId())
                                                                    && owned.getApplicationId().equals(applicationId));
                                     case TenantOidcConfiguration owned ->
                                             Future.succeededFuture(organizationId.equals(owned.getOrganizationId())
                                                                    && owned.getApplicationId().equals(applicationId)
                                                                    && owned.getTenantId().equals(tenantId));
                                     // every organization's own login offers the system's org sign-up registrations
                                     case OrgSignupOidcConfiguration signup ->
                                             Future.succeededFuture(applicationId == null && !DomainUtil.SYSTEM_ID.equals(organizationId));
                                     case null, default -> Future.succeededFuture(false);
                                 };
                                 return offered.map(yes -> yes && configuration.isEnabled() ? configuration : null);
                             });
    }

    @Override
    public Future<ManagedSignIn> findOfferedManaged(String configurationId, String organizationId, String applicationId) {
        Validate.notBlank(configurationId, "configurationId cannot be blank");
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        return oidcRepository.findById(configurationId).compose(configuration -> {
            Future<ManagedSignIn> ret;
            if (configuration instanceof ApplicationOidcConfiguration owned && OidcConfigurationService.isManaged(owned) && owned.isEnabled()) {
                ret = managedRegistration(owned, organizationId, applicationId)
                        .map(registration -> registration != null ? new ManagedSignIn(owned, registration) : null);
            } else {
                ret = Future.succeededFuture();
            }
            return ret;
        });
    }

    // the system's enabled registration the application's configuration signs in through, or null when the
    // configuration is not the application's or the system holds none of its kind
    private Future<ApplicationSocialOidcConfiguration> managedRegistration(ApplicationOidcConfiguration configuration,
                                                                          String organizationId,
                                                                          String applicationId) {
        return organizationId.equals(configuration.getOrganizationId()) && configuration.getApplicationId().equals(applicationId)
                ? enabledRegistrations().map(registrations -> registrations.get(configuration.getProvider()))
                : Future.succeededFuture();
    }

    // the one rule for which kinds a configuration may sign in through Kinotic's registration for: the system's enabled
    // registrations, one per kind. requireOnlyEnabledRegistration holds saves to that; should seeded rows hold two of a
    // kind, the oldest serves every sign-in and a save of the newer is refused
    private Future<Map<OidcProviderType, ApplicationSocialOidcConfiguration>> enabledRegistrations() {
        return oidcRepository.findEnabledSocial()
                             .map(registrations -> registrations.stream()
                                                                .collect(Collectors.toMap(OidcConfiguration::getProvider, registration -> registration,
                                                                                          (oldest, _) -> oldest)));
    }

    @Override
    public Future<OwnedOidcConfiguration> findOwnedById(String id, String organizationId) {
        Validate.notBlank(id, "id cannot be blank");
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return oidcRepository.findOwnedById(id, organizationId);
    }

    @Override
    public Future<Page<OwnedOidcConfiguration>> findOwnedByOrganization(String organizationId, Pageable pageable) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return oidcRepository.findOwnedByOrganization(organizationId, pageable);
    }

    @Override
    public Future<List<TenantOidcConfiguration>> findOwnedByTenant(String organizationId, String applicationId, String tenantId) {
        return oidcRepository.findOwnedByTenant(organizationId, applicationId, tenantId);
    }

    @Override
    public <C extends OwnedOidcConfiguration> Future<C> save(C configuration, String clientSecret) {
        // beforeSave first, since it checks the caller owns the row and gives a new configuration the id its secret
        // is keyed by; the row is written once the vault holds the secret, so it never claims one the vault refused,
        // and its updated, which keys the OAuth client cache, changes with the secret
        return beforeSave(configuration)
                .compose(v -> StringUtils.isNotBlank(clientSecret)
                        ? secretStorageService.setSecret(configuration.getOrganizationId(), configuration.getId(), clientSecret)
                                              .map(true)
                        : isSecretHeld(configuration))
                .compose(confidential -> {
                    configuration.setConfidentialClient(confidential);
                    // refreshed before returning, since the login's provider list and the portal's table search right after a save
                    return oidcRepository.saveSync(configuration);
                })
                .map(saved -> {
                    @SuppressWarnings("unchecked")
                    C ret = (C) saved;
                    return ret;
                });
    }

    // read from the persisted row: only a save given a secret, and deleteClientSecret, change whether one is held
    private Future<Boolean> isSecretHeld(OwnedOidcConfiguration configuration) {
        return oidcRepository.findOwnedById(configuration.getId(), configuration.getOrganizationId())
                             .map(existing -> existing != null && existing.isConfidentialClient());
    }

    @Override
    public Future<Void> deleteAllForApplication(String organizationId, String applicationId) {
        return deleteAllSync(pageable -> oidcRepository.findOwnedByApplication(organizationId, applicationId, pageable));
    }

    @Override
    public Future<OwnedOidcConfiguration> deleteClientSecret(String id) {
        Validate.notBlank(id, "id cannot be blank");
        String orgId = DomainUtil.signInOwnerIdOf(securityContext.requireParticipant(Participant.class));
        return oidcRepository.findOwnedById(id, orgId)
                             .compose(existing -> existing == null
                                     ? Future.succeededFuture()
                                     // the row is written once the vault no longer holds the secret, as in save
                                     : beforeSave(existing).compose(v -> secretStorageService.deleteSecret(orgId, id))
                                                           .compose(v -> oidcRepository.saveSync(existing.setConfidentialClient(false)))
                                                           .map(OwnedOidcConfiguration.class::cast));
    }

    @Override
    public Future<OwnedOidcConfiguration> copy(String sourceId, String applicationId) {
        Validate.notBlank(sourceId, "sourceId cannot be blank");
        String orgId = requireOrganizationId();
        return oidcRepository.findOwnedById(sourceId, orgId)
                             .compose(source -> {
                                 Validate.isTrue(source != null, "Organization %s has no OIDC configuration %s", orgId, sourceId);
                                 Validate.isTrue(!OidcConfigurationService.isManaged(source), "Configuration %s signs in through Kinotic's registration and has no client of its own to copy", sourceId);
                                 OwnedOidcConfiguration target;
                                 if (applicationId == null) {
                                     target = new OrganizationOidcConfiguration();
                                 } else {
                                     target = new ApplicationOidcConfiguration().setApplicationId(applicationId);
                                 }
                                 target.setOrganizationId(orgId)
                                       .setProviderAccount(source.getProviderAccount())
                                       .setName(source.getName())
                                       .setProvider(source.getProvider())
                                       .setClientId(source.getClientId())
                                       .setAudience(source.getAudience())
                                       .setEnabled(true);
                                 return findClientSecret(source).compose(secret -> save(target, secret));
                             });
    }

    @Override
    public Future<ApplicationOidcConfiguration> createManagedIfNotExist(String applicationId, OidcProviderType provider, boolean createUserOnSignIn) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notNull(provider, "provider cannot be null");
        String orgId = requireOrganizationId();
        // the repository lists an application's and its tenants' rows; a tenant's of the same kind is no reason to skip
        return oidcRepository.findOwnedByApplication(orgId, applicationId, Pageable.ofSize(100))
                             .compose(page -> {
                                 ApplicationOidcConfiguration existing = page.getContent().stream()
                                                                             .filter(ApplicationOidcConfiguration.class::isInstance)
                                                                             .map(ApplicationOidcConfiguration.class::cast)
                                                                             .filter(configuration -> configuration.getProvider() == provider)
                                                                             .findFirst()
                                                                             .orElse(null);
                                 Future<ApplicationOidcConfiguration> ret;
                                 if (existing != null) {
                                     ret = Future.succeededFuture(existing);
                                 } else {
                                     ret = enabledRegistrations().compose(registrations -> {
                                         ApplicationSocialOidcConfiguration registration = registrations.get(provider);
                                         Validate.isTrue(registration != null, "Kinotic manages no sign-in with %s; use the application's own credentials", provider.key());
                                         ApplicationOidcConfiguration created = new ApplicationOidcConfiguration()
                                                 .setApplicationId(applicationId)
                                                 .setClientRegistrationType(ClientRegistrationType.MANAGED);
                                         created.setOrganizationId(orgId)
                                                .setCreateUserOnSignIn(createUserOnSignIn);
                                         created.setName(registration.getName())
                                                .setProvider(provider)
                                                .setEnabled(true);
                                         return save(created, null);
                                     });
                                 }
                                 return ret;
                             });
    }

    @Override
    public Future<String> findClientSecret(OwnedOidcConfiguration configuration) {
        Validate.notBlank(configuration.getId(), "The configuration has no id");
        Validate.notBlank(configuration.getOrganizationId(), "The configuration names no organization");
        return configuration.isConfidentialClient()
                ? secretStorageService.getSecret(configuration.getOrganizationId(), configuration.getId())
                : Future.succeededFuture();
    }
}
