package org.kinotic.domain.internal.api.services.security;

import io.vertx.core.Future;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Grant;
import org.apache.commons.lang3.Validate;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.ObjectLockService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.security.ConnectionRevocationService;
import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentity;
import org.kinotic.domain.api.model.security.DelegateType;
import org.kinotic.domain.api.model.security.LoginScope;
import org.kinotic.domain.api.model.security.identity.DelegatingParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.MachineParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.MachineProvisionResult;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.SystemParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.OidcBinding;
import org.kinotic.domain.api.model.security.identity.OrganizationIdentitySummary;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.identity.ScopedParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.UserParticipantIdentity;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.core.api.exceptions.AuthenticationException;
import org.kinotic.domain.api.exceptions.UserDisabledException;
import org.kinotic.domain.api.exceptions.ExistingUserException;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.services.security.RefreshTokenService;
import org.kinotic.domain.internal.api.model.IdentityCredential;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.internal.api.repositories.IdentityCredentialRepository;
import org.kinotic.domain.internal.api.repositories.DeviceCodeGrantRepository;
import org.kinotic.domain.internal.api.repositories.OAuthAuthorizationGrantRepository;
import org.kinotic.domain.internal.api.repositories.OidcBindingRepository;
import org.kinotic.domain.internal.api.repositories.ParticipantIdentityRepository;
import org.kinotic.domain.internal.api.services.AbstractCrudService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.Objects;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Slf4j
@Component
public class DefaultParticipantIdentityService extends AbstractCrudService<ParticipantIdentity> implements ParticipantIdentityService {

    /** Bytes of entropy for a machine client secret — generated, never user-chosen. */
    private static final int MACHINE_SECRET_BYTES = 32;

    private final ParticipantIdentityRepository identityRepository;
    private final IdentityCredentialRepository credentialRepository;
    private final OidcBindingRepository bindingRepository;
    private final DeviceCodeGrantRepository deviceCodeGrantRepository;
    private final OAuthAuthorizationGrantRepository oauthAuthorizationGrantRepository;
    private final RefreshTokenService refreshTokenService;
    private final ApplicationRepository applicationRepository;
    private final RelationshipService relationships;
    private final ConnectionRevocationService connectionRevocationService;
    private final ObjectLockService locks;

    public DefaultParticipantIdentityService(ParticipantIdentityRepository repository,
                                             IdentityCredentialRepository credentialRepository,
                                             OidcBindingRepository bindingRepository,
                                             DeviceCodeGrantRepository deviceCodeGrantRepository,
                                             OAuthAuthorizationGrantRepository oauthAuthorizationGrantRepository,
                                             RefreshTokenService refreshTokenService,
                                             ApplicationRepository applicationRepository,
                                             ConnectionRevocationService connectionRevocationService,
                                             RelationshipService relationships,
                                             ObjectLockService locks) {
        super(repository);
        this.identityRepository = repository;
        this.credentialRepository = credentialRepository;
        this.bindingRepository = bindingRepository;
        this.deviceCodeGrantRepository = deviceCodeGrantRepository;
        this.oauthAuthorizationGrantRepository = oauthAuthorizationGrantRepository;
        this.refreshTokenService = refreshTokenService;
        this.applicationRepository = applicationRepository;
        this.relationships = relationships;
        this.connectionRevocationService = connectionRevocationService;
        this.locks = locks;
    }

    // A connection is authenticated once, when it is established, so an identity that is disabled or deleted keeps
    // the connections it holds until they are ended here. The revocation follows the write, so a reconnect finds
    // the stored state and is refused.
    @Override
    public Future<ParticipantIdentity> save(ParticipantIdentity value) {
        return super.save(value).compose(this::revokeConnectionsIfDisabled);
    }

    @Override
    public Future<ParticipantIdentity> saveSync(ParticipantIdentity value) {
        return super.saveSync(value).compose(this::revokeConnectionsIfDisabled);
    }

    @Override
    public Future<Void> deleteById(String id) {
        return super.deleteById(id).compose(v -> connectionRevocationService.revoke(id));
    }

    @Override
    public Future<Void> deleteByIdSync(String id) {
        return super.deleteByIdSync(id).compose(v -> connectionRevocationService.revoke(id));
    }

    @Override
    public Future<Void> deleteAllForApplication(String organizationId, String applicationId) {
        return deleteAllSync(pageable -> identityRepository.findAllForApplication(organizationId, applicationId, pageable));
    }

    // A delegate's connection is registered under the delegate's own id and acts with its owner's authority, so a
    // disabled owner's delegates lose their connections with it
    private Future<ParticipantIdentity> revokeConnectionsIfDisabled(ParticipantIdentity saved) {
        Future<ParticipantIdentity> ret;
        if (saved.isEnabled()) {
            ret = Future.succeededFuture(saved);
        } else {
            ret = connectionRevocationService.revoke(saved.getId())
                    .compose(v -> identityRepository.findAllDelegatesByOwner(saved.getId(), Pageable.create(0, 1000, Sort.by("created"))))
                    .compose(delegates -> Future.all(delegates.getContent().stream()
                                                              .map(delegate -> connectionRevocationService.revoke(delegate.getId()))
                                                              .toList()))
                    .map(saved);
        }
        return ret;
    }

    @Override
    protected Future<Void> beforeSave(ParticipantIdentity entity) {
        validateScopeFields(entity);
        if (entity.getId() == null) {
            entity.setId(UUID.randomUUID().toString());
        }
        entity.setUpdated(new Date());

        return switch (entity) {
            case DelegatingParticipantIdentity delegate -> {
                Validate.notBlank(delegate.getOwnerId(), "DELEGATE ownerId is required");
                Validate.notBlank(delegate.getClientKey(), "DELEGATE clientKey is required");
                Validate.notNull(delegate.getDelegateType(), "DELEGATE delegateType is required");
                yield enforceUniqueClientKeyForOwner(delegate);
            }
            case UserParticipantIdentity user -> {
                Validate.notNull(user.getEmail(), "UserParticipantIdentity email cannot be null");
                // Canonical form at the single write chokepoint; lookups normalize in the repository.
                user.setEmail(DomainUtil.normalizeEmail(user.getEmail()));
                yield enforceUniqueEmailInScope(user);
            }
            case MachineParticipantIdentity machine -> {
                Validate.notBlank(machine.getDisplayName(), "MACHINE displayName is required");
                // the machine's id is its client_id, so uniqueness is the id's own
                yield Future.succeededFuture();
            }
        };
    }

    /**
     * A {@link ScopedParticipantIdentity}'s scope must be one of the three valid shapes:
     * <ul>
     *   <li>SYSTEM: {@code organizationId}, {@code applicationId} and {@code tenantId} null</li>
     *   <li>ORGANIZATION: {@code organizationId} set, {@code applicationId} and {@code tenantId} null</li>
     *   <li>APPLICATION: {@code organizationId} and {@code applicationId} set; {@code tenantId} optional</li>
     * </ul>
     * an organization's user's scope must be ORGANIZATION and an application's user's APPLICATION.
     */
    private void validateScopeFields(ParticipantIdentity entity) {
        if (entity instanceof ScopedParticipantIdentity scoped) {
            ParticipantScope scope = scoped.scope();
            if (scope.applicationId() != null) {
                Validate.notBlank(scope.organizationId(),
                                  "ParticipantIdentity organizationId is required when applicationId is set");
            } else if (scope.tenantId() != null) {
                throw new IllegalArgumentException(
                        "ParticipantIdentity tenantId must be null when applicationId is null (tenantId is "
                        + "meaningful only for APPLICATION-scope identities)");
            }
        }
        if (entity instanceof OrganizationParticipantIdentity user) {
            Validate.notBlank(user.getOrganizationId(), "An ORGANIZATION_USER requires its organizationId");
        } else if (entity instanceof ApplicationParticipantIdentity user) {
            Validate.notBlank(user.getApplicationId(), "An APPLICATION_USER requires its applicationId");
        }
    }

    /**
     * Service-layer guarantee: at most one system user per email, one user of each organization and one of each
     * application. Self-id is excluded so updating an existing user doesn't trip on its own row.
     */
    private Future<Void> enforceUniqueEmailInScope(UserParticipantIdentity entity) {
        return findSameKindByEmail(entity)
                .compose(existing -> {
                    if (existing != null && !existing.getId().equals(entity.getId())) {
                        throw emailTaken(entity);
                    }
                    return Future.succeededFuture();
                });
    }

    // the user of the same kind and scope as user that has its email, which uniqueness is held to
    private Future<UserParticipantIdentity> findSameKindByEmail(UserParticipantIdentity user) {
        return switch (user) {
            case SystemParticipantIdentity system ->
                    identityRepository.findSystemUserByEmail(system.getEmail()).map(UserParticipantIdentity.class::cast);
            case OrganizationParticipantIdentity member ->
                    identityRepository.findOrganizationUserByEmail(member.getEmail(), member.getOrganizationId()).map(UserParticipantIdentity.class::cast);
            case ApplicationParticipantIdentity application ->
                    identityRepository.findApplicationUserByEmail(application.getEmail(), application.getOrganizationId(),
                                                                  application.getApplicationId()).map(UserParticipantIdentity.class::cast);
        };
    }

    private static ExistingUserException emailTaken(UserParticipantIdentity user) {
        String message = switch (user) {
            case SystemParticipantIdentity system -> "A user with email " + system.getEmail() + " already exists.";
            case OrganizationParticipantIdentity member -> "A member with email " + member.getEmail() + " already exists in this organization.";
            case ApplicationParticipantIdentity application -> "A user of application " + application.getApplicationId() + " with email "
                    + application.getEmail() + " already exists.";
        };
        return new ExistingUserException(message);
    }

    // a name-based UUID of the kind of user, its scope and its email, so the users of one email of one kind in one
    // scope contend for one id
    private static String userId(UserParticipantIdentity user) {
        ParticipantScope scope = DomainUtil.scopeOf(user);
        String key = user.getType() + "/" + Objects.toString(scope.organizationId(), "") + "/"
                + Objects.toString(scope.applicationId(), "") + "/" + DomainUtil.normalizeEmail(user.getEmail());
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }

    /**
     * Service-layer guarantee: at most one {@link DelegatingParticipantIdentity} per
     * {@code (ownerId, clientKey)} within one scope, since a user approves the same client once per
     * scope it acts in. Self-id is excluded so updating an existing delegate doesn't trip on its own row.
     */
    private Future<Void> enforceUniqueClientKeyForOwner(DelegatingParticipantIdentity entity) {
        return identityRepository.findByOwnerAndClientKey(entity.getOwnerId(), entity.getClientKey(),
                                                          entity.getOrganizationId(), entity.getApplicationId())
                .compose(existing -> {
                    if (existing != null && !existing.getId().equals(entity.getId())) {
                        throw new IllegalArgumentException(
                                "DELEGATE with clientKey " + entity.getClientKey()
                                        + " already exists for owner " + entity.getOwnerId());
                    }
                    return Future.succeededFuture();
                });
    }

    /** Guards the query surface: applicationId is meaningful only inside an organization. */
    private static void requireOrgWithApp(String organizationId, String applicationId) {
        if (applicationId != null) {
            Validate.notBlank(organizationId,
                              "organizationId is required when applicationId is supplied");
        }
    }

    /**
     * Persists the hash of {@code secret} as the sole credential of the identity, replacing
     * any prior one.
     */
    private Future<IdentityCredential> saveCredential(String identityId, String secret) {
        return credentialRepository.save(new IdentityCredential()
                .setId(identityId)
                .setSecretHash(DomainUtil.hashPassword(secret)));
    }

    @Override
    public Future<SystemParticipantIdentity> findSystemUserByEmail(String email) {
        return identityRepository.findSystemUserByEmail(email);
    }

    @Override
    public Future<OrganizationParticipantIdentity> findOrganizationUserByEmail(String email, String organizationId) {
        return identityRepository.findOrganizationUserByEmail(email, organizationId);
    }

    @Override
    public Future<ApplicationParticipantIdentity> findApplicationUserByEmail(String email, String organizationId, String applicationId) {
        return identityRepository.findApplicationUserByEmail(email, organizationId, applicationId);
    }

    @Override
    public Future<UserParticipantIdentity> findUserByEmail(String email, String organizationId, String applicationId) {
        return applicationId != null
                ? findApplicationUserByEmail(email, organizationId, applicationId).map(UserParticipantIdentity.class::cast)
                : findOrganizationUserByEmail(email, organizationId).map(UserParticipantIdentity.class::cast);
    }

    @Override
    public Future<OrganizationParticipantIdentity> findOrganizationUserByOidcIdentity(String oidcConfigId, String subject, String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return findByOidcIdentity(oidcConfigId, subject, organizationId, null)
                .map(identity -> identity instanceof OrganizationParticipantIdentity user ? user : null);
    }

    @Override
    public Future<SystemParticipantIdentity> findSystemUserByOidcIdentity(String oidcConfigId, String subject) {
        return findByOidcIdentity(oidcConfigId, subject, DomainUtil.SYSTEM_ID, null)
                .map(identity -> identity instanceof SystemParticipantIdentity user ? user : null);
    }

    @Override
    public Future<List<OrganizationParticipantIdentity>> findOrganizationUsersByOidcIdentity(String oidcConfigId, String subject) {
        return bindingRepository.findOrganizationBindings(oidcConfigId, subject)
                                .compose(bindings -> identityRepository.findAllById(bindings.stream().map(OidcBinding::getIdentityId).toList()))
                                .map(identities -> identities.stream()
                                                             .filter(OrganizationParticipantIdentity.class::isInstance)
                                                             .map(OrganizationParticipantIdentity.class::cast)
                                                             .toList());
    }

    @Override
    public Future<ApplicationParticipantIdentity> findApplicationUserByOidcIdentity(String oidcConfigId,
                                                                                        String subject,
                                                                                        String organizationId,
                                                                                        String applicationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        return findByOidcIdentity(oidcConfigId, subject, organizationId, applicationId)
                .map(identity -> identity instanceof ApplicationParticipantIdentity user ? user : null);
    }

    // the identity the binding of (oidcConfigId, subject) in the scope signs in, or null
    private Future<ParticipantIdentity> findByOidcIdentity(String oidcConfigId, String subject, String organizationId, String applicationId) {
        Validate.notBlank(oidcConfigId, "oidcConfigId cannot be blank");
        Validate.notBlank(subject, "subject cannot be blank");
        return bindingRepository.findById(OidcBinding.idOf(oidcConfigId, subject, organizationId, applicationId))
                                .compose(binding -> binding == null
                                        ? Future.succeededFuture()
                                        : identityRepository.findById(binding.getIdentityId()));
    }

    @Override
    public Future<OidcBinding> bindOidcIdentity(String identityId, String oidcConfigId, String subject) {
        Validate.notBlank(identityId, "identityId cannot be blank");
        Validate.notBlank(oidcConfigId, "oidcConfigId cannot be blank");
        Validate.notBlank(subject, "subject cannot be blank");
        return identityRepository.findById(identityId).compose(identity -> {
            Validate.isTrue(identity instanceof UserParticipantIdentity, "User not found: %s", identityId);
            return bind((UserParticipantIdentity) identity, oidcConfigId, subject);
        });
    }

    // the binding's id carries the user's scope, so the same provider identity binds to one user of each organization
    // and of each application, and to one system user
    private Future<OidcBinding> bind(UserParticipantIdentity user, String oidcConfigId, String subject) {
        ParticipantScope scope = bindingScopeOf(user);
        String bindingId = OidcBinding.idOf(oidcConfigId, subject, scope.organizationId(), scope.applicationId());
        return bindingRepository.findById(bindingId).compose(existing -> {
            Future<OidcBinding> ret;
            if (existing != null) {
                Validate.isTrue(user.getId().equals(existing.getIdentityId()), "This identity already signs in another user");
                ret = Future.succeededFuture(existing);
            } else {
                // sync so the profile's list of sign-in methods shows the binding at once
                ret = bindingRepository.saveSync(new OidcBinding().setId(bindingId)
                                                                  .setIdentityId(user.getId())
                                                                  .setOrganizationId(scope.organizationId())
                                                                  .setApplicationId(scope.applicationId())
                                                                  .setOidcConfigId(oidcConfigId)
                                                                  .setSubject(subject)
                                                                  .setCreated(new Date()))
                                        .compose(binding -> signsIn(user).map(binding));
            }
            return ret;
        });
    }

    // a user with a sign-in method is pending no longer; the flag alone is written, so an administrator's change to
    // the user meanwhile stands, and sync so the member list shows it at once
    private Future<Void> signsIn(UserParticipantIdentity user) {
        return user.isPending() ? identityRepository.clearPending(user.getId(), null).mapEmpty() : Future.succeededFuture();
    }

    // the scope a user's bindings are kept under: its own, and the system's id for a system user, whose scope names none
    private static ParticipantScope bindingScopeOf(UserParticipantIdentity user) {
        return user instanceof SystemParticipantIdentity ? new ParticipantScope(DomainUtil.SYSTEM_ID, null, null) : DomainUtil.scopeOf(user);
    }

    @Override
    public Future<List<OidcBinding>> findOidcBindings(String identityId) {
        return bindingRepository.findByIdentity(identityId);
    }

    @Override
    public Future<Participant> claimProvisionedOrganizationUser(String oidcConfigId, String subject, String verifiedEmail, String organizationId) {
        Validate.notBlank(oidcConfigId, "oidcConfigId cannot be blank");
        Validate.notBlank(subject, "subject cannot be blank");
        Validate.notBlank(verifiedEmail, "verifiedEmail cannot be blank");
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return findOrganizationUserByEmail(verifiedEmail, organizationId)
                .compose(user -> claim(user, oidcConfigId, subject))
                .map(claimed -> claimed != null ? DomainUtil.createParticipant(claimed) : null);
    }

    @Override
    public Future<Participant> claimProvisionedSystemUser(String oidcConfigId, String subject, String verifiedEmail) {
        Validate.notBlank(oidcConfigId, "oidcConfigId cannot be blank");
        Validate.notBlank(subject, "subject cannot be blank");
        Validate.notBlank(verifiedEmail, "verifiedEmail cannot be blank");
        return findSystemUserByEmail(verifiedEmail)
                .compose(user -> claim(user, oidcConfigId, subject))
                .map(claimed -> claimed != null ? DomainUtil.createParticipant(claimed) : null);
    }

    @Override
    public Future<ApplicationParticipantIdentity> claimProvisionedApplicationUser(String oidcConfigId, String subject, String verifiedEmail, LoginScope scope) {
        Validate.notBlank(oidcConfigId, "oidcConfigId cannot be blank");
        Validate.notBlank(subject, "subject cannot be blank");
        Validate.notBlank(verifiedEmail, "verifiedEmail cannot be blank");
        Validate.notNull(scope, "scope cannot be null");
        return findApplicationUserByEmail(verifiedEmail, scope.applicationKey().organizationId(), scope.applicationKey().applicationId())
                .compose(user -> claim(scope.memberOf(user), oidcConfigId, subject))
                .map(ApplicationParticipantIdentity.class::cast);
    }

    // user bound to the identity as its first sign-in method, or null when there is no user or someone signs in as it
    private Future<UserParticipantIdentity> claim(UserParticipantIdentity found, String oidcConfigId, String subject) {
        // found is a search hit, which may predate an administrator's latest change, and the claim saves the user
        Future<UserParticipantIdentity> current = found != null
                ? identityRepository.findById(found.getId()).map(UserParticipantIdentity.class::cast)
                : Future.succeededFuture();
        return current.compose(user -> {
            Future<UserParticipantIdentity> ret;
            if (user == null || !user.isPending()) {
                ret = Future.succeededFuture();
            } else if (!user.isEnabled()) {
                ret = Future.failedFuture(new UserDisabledException("This user cannot sign in."));
            } else {
                // an administrator created the user and nobody else can sign in as it, so the scope's own provider's
                // word on the email is what claims it
                ret = bind(user, oidcConfigId, subject).map(user);
            }
            return ret;
        });
    }

    @Override
    public Future<Void> removeOidcBinding(String identityId, String bindingId) {
        Validate.notBlank(identityId, "identityId cannot be blank");
        Validate.notBlank(bindingId, "bindingId cannot be blank");
        return bindingRepository.findById(bindingId).compose(binding -> {
            Validate.isTrue(binding != null && identityId.equals(binding.getIdentityId()), "Sign-in method not found.");
            return bindingRepository.deleteByIdSync(bindingId);
        });
    }

    @Override
    public <T> Future<T> removeAdministrators(String object,
                                              Predicate<Grant> leaving,
                                              Class<? extends UserParticipantIdentity> holderType,
                                              Supplier<Future<T>> removal) {
        Validate.notBlank(object, "object cannot be blank");
        Validate.notNull(leaving, "leaving cannot be null");
        Validate.notNull(holderType, "holderType cannot be null");
        Validate.notNull(removal, "removal cannot be null");
        // two removals counting at once would each count the administrator the other takes away, and leave none
        return locks.exclusively(object, () -> requireAnotherAdministrator(object, leaving, holderType).compose(v -> removal.get()));
    }

    private Future<Void> requireAnotherAdministrator(String object, Predicate<Grant> leaving, Class<? extends UserParticipantIdentity> holderType) {
        String administrator = AuthzNameUtil.roleId(AuthzNameUtil.typeOf(object), AuthzConstants.ADMIN);
        return relationships.findGrants(AuthzStoreService.SYSTEM, object).compose(grants -> {
            Map<Boolean, List<Grant>> split = grants.stream()
                                                    .filter(grant -> administrator.equals(grant.roleId()))
                                                    .collect(Collectors.partitioningBy(leaving));
            return administering(split.get(true), holderType).compose(leavingCount -> administering(split.get(false), holderType).map(remainingCount -> {
                if (leavingCount > 0 && remainingCount == 0) {
                    throw new IllegalStateException("No other user who can sign in holds " + administrator + " on " + object
                                                            + "; grant the role to another user first");
                }
                return null;
            }));
        });
    }

    // How many of the grants are held by a user of the type who can sign in; a group's grant is held by no user, and
    // a pending user's invitation may lapse unclaimed
    private Future<Long> administering(List<Grant> grants, Class<? extends UserParticipantIdentity> holderType) {
        List<Future<Boolean>> lookups = grants.stream()
                                              .map(grant -> identityRepository.findById(grant.subject().id())
                                                                              .map(identity -> holderType.isInstance(identity)
                                                                                      && identity.isEnabled()
                                                                                      && !((UserParticipantIdentity) identity).isPending()))
                                              .toList();
        return Future.all(lookups).map(held -> held.list().stream().filter(Boolean.TRUE::equals).count());
    }

    @Override
    public Future<Boolean> hasPassword(String identityId) {
        Validate.notBlank(identityId, "identityId cannot be blank");
        return credentialRepository.findById(identityId).map(Objects::nonNull);
    }

    @Override
    public Future<Void> recordSignIn(String identityId) {
        return identityRepository.recordSignIn(identityId);
    }

    @Override
    public Future<OrganizationIdentitySummary> summarizeOrganization(String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Future<Long> members = identityRepository.countOrganizationUsers(organizationId);
        Future<Long> applicationUsers = identityRepository.countApplicationUsersOfOrganization(organizationId);
        Future<Long> mcpClients = identityRepository.countDelegates(organizationId, DelegateType.MCP_CLIENT);
        Future<DelegatingParticipantIdentity> firstMcpClient = identityRepository.findFirstDelegate(organizationId, DelegateType.MCP_CLIENT);
        Future<OrganizationParticipantIdentity> latestSignIn = identityRepository.findLatestSignedInOrganizationUser(organizationId);
        Future<ApplicationParticipantIdentity> firstApplicationUser = identityRepository.findFirstApplicationUserOfOrganization(organizationId);
        return Future.all(members, applicationUsers, mcpClients, firstMcpClient, latestSignIn, firstApplicationUser)
                     .map(v -> new OrganizationIdentitySummary(members.result(),
                                                               applicationUsers.result(),
                                                               mcpClients.result(),
                                                               firstMcpClient.result() != null ? firstMcpClient.result().getCreated() : null,
                                                               latestSignIn.result() != null ? latestSignIn.result().getLastSignedIn() : null,
                                                               firstApplicationUser.result() != null ? firstApplicationUser.result().getCreated() : null));
    }

    @Override
    public Future<Void> setPassword(String identityId, String password) {
        Validate.notBlank(identityId, "identityId cannot be blank");
        Validate.notBlank(password, "password cannot be blank");
        return saveCredential(identityId, password).mapEmpty();
    }

    @Override
    public Future<Page<SystemParticipantIdentity>> findSystemUsers(Pageable pageable) {
        return identityRepository.findSystemUsers(pageable);
    }

    @Override
    public Future<Page<SystemParticipantIdentity>> searchSystemUsers(String searchText, Pageable pageable) {
        return identityRepository.searchSystemUsers(searchText, pageable);
    }

    @Override
    public Future<Page<OrganizationParticipantIdentity>> findOrganizationUsers(String organizationId, Pageable pageable) {
        return identityRepository.findOrganizationUsers(organizationId, pageable);
    }

    @Override
    public Future<Page<OrganizationParticipantIdentity>> searchOrganizationUsers(String searchText, String organizationId, Pageable pageable) {
        return identityRepository.searchOrganizationUsers(searchText, organizationId, pageable);
    }

    @Override
    public Future<Page<ApplicationParticipantIdentity>> findApplicationUsers(String organizationId, String applicationId, Pageable pageable) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        return identityRepository.findApplicationUsers(organizationId, applicationId, pageable);
    }

    @Override
    public Future<Page<ApplicationParticipantIdentity>> findTenantUsers(String organizationId, String applicationId, String tenantId, Pageable pageable) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(tenantId, "tenantId cannot be blank");
        return identityRepository.findTenantUsers(organizationId, applicationId, tenantId, pageable);
    }

    @Override
    public Future<Page<ApplicationParticipantIdentity>> searchApplicationUsers(String searchText,
                                                                                  String organizationId,
                                                                                  String applicationId,
                                                                                  Pageable pageable) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        return identityRepository.searchApplicationUsers(searchText, organizationId, applicationId, pageable);
    }

    @Override
    public <T extends UserParticipantIdentity> Future<T> createUser(T user, String password) {
        Validate.notNull(user.getEmail(), "UserParticipantIdentity email cannot be null");
        validateScopeFields(user);

        if (user.getId() == null) {
            user.setId(userId(user));
        }

        Date now = new Date();
        user.setCreated(now);
        user.setUpdated(now);
        user.setEnabled(true);
        if (password != null) {
            user.setPending(false);
        }

        return applyTenantPolicy(user)
                // sync: the caller's next step finds the user by email, a search that misses a user written within the
                // index's refresh window (MemberService.sendInvitation right after addOrganizationUser, an invitation's acceptance)
                .compose(this::createSync)
                // beforeSave's lookup is a search, which misses a user written within the index's refresh window; the
                // create refuses an id already held, which the index guarantees whatever its shards, so of two creations
                // under one email at once exactly one succeeds
                .recover(err -> err instanceof AlreadyExistsException ? Future.failedFuture(emailTaken(user)) : Future.failedFuture(err))
                .compose(saved -> completed(user, password));
    }

    // A user whose credential or place in the graph could not be written is removed again, so the creation can be
    // made again under its email. What the graph holds of it stays: a user created again under the email has the
    // same id and is placed the same way. The application store's tuples are written in one request, so they stay
    // only when that write was committed and its answer lost, and they admit no one: the id signs no one in until
    // the user is created again, and a user is checked on the tenant its identity carries
    private <T extends UserParticipantIdentity> Future<T> completed(T user, String password) {
        Future<T> credential = password != null
                ? saveCredential(user.getId(), password).map(user)
                : Future.succeededFuture(user);
        return credential.compose(this::placed)
                         .recover(err -> removeCreated(user)
                                                             .onFailure(cleanupErr -> log.warn("Could not remove the user {} whose creation failed: {}",
                                                                                               user.getId(), cleanupErr.getMessage()))
                                                             .transform(v -> Future.<T>failedFuture(err)));
    }

    private Future<Void> removeCreated(UserParticipantIdentity user) {
        return credentialRepository.deleteById(user.getId())
                                   .compose(v -> identityRepository.deleteByIdSync(user.getId()));
    }

    @Override
    public Future<Void> undoCreation(UserParticipantIdentity user) {
        Validate.notNull(user, "user cannot be null");
        // deleteById fails while the authorization engine cannot be reached, which may be what failed the caller's
        // next step, so what the graph holds is removed when it can be. What stays admits no one until the user is
        // created again, and then only on the tenant its identity carries
        return withdrawn(user)
                .recover(err -> {
                    log.warn("The user {} whose creation is undone stays in the authorization stores: {}", user.getId(), err.getMessage());
                    return Future.succeededFuture();
                })
                .compose(v -> bindingRepository.deleteByIdentity(user.getId()))
                .compose(v -> removeCreated(user));
    }

    // An application's user is an end user of its application in the application's own store, where its tenant is
    // also placed under the application with the user as a member. Any other user holds what it is granted
    private <T extends UserParticipantIdentity> Future<T> placed(T user) {
        Future<Void> written;
        if (user instanceof ApplicationParticipantIdentity applicationUser) {
            written = relationships.ensure(AuthzGraphUtil.authzApplicationId(applicationUser.getOrganizationId(), applicationUser.getApplicationId()),
                                           AuthzGraphUtil.applicationUserTuples(applicationUser));
        } else {
            written = Future.succeededFuture();
        }
        return written.map(user);
    }

    @Override
    public <T extends UserParticipantIdentity> Future<T> createOidcUser(T user, String oidcConfigId, String subject) {
        Validate.notBlank(oidcConfigId, "oidcConfigId cannot be blank");
        Validate.notBlank(subject, "subject cannot be blank");
        ParticipantScope scope = bindingScopeOf(user);
        // checked before the user exists, so a bound identity leaves no user behind that no method signs in
        return bindingRepository.findById(OidcBinding.idOf(oidcConfigId, subject, scope.organizationId(), scope.applicationId()))
                                .compose(existing -> {
                                    if (existing != null) {
                                        throw new ExistingUserException("This identity already signs in another user");
                                    }
                                    return createUser(user, null);
                                })
                                .compose(created -> bind(created, oidcConfigId, subject).map(created));
    }

    @Override
    public Future<Participant> resolveParticipant(String identityId, String organizationId, String applicationId) {
        Validate.notBlank(identityId, "identityId cannot be blank");
        return identityRepository.findById(identityId).compose(identity -> resolveParticipant(identity, organizationId, applicationId));
    }

    @Override
    public Future<Participant> resolveParticipant(ParticipantIdentity identity, String organizationId, String applicationId) {
        requireOrgWithApp(organizationId, applicationId);
        Future<Participant> ret;
        if (identity == null || !identity.isEnabled() || !actsIn(identity, organizationId, applicationId)) {
            ret = Future.succeededFuture();
        } else if (identity instanceof DelegatingParticipantIdentity delegate) {
            // a delegate wields its owner's authority in the delegate's scope, so revoking the owner there
            // revokes every delegate on the next request, with no cascade to miss
            ret = resolveParticipant(delegate.getOwnerId(), organizationId, applicationId)
                    .map(owner -> owner != null ? DomainUtil.createParticipant(delegate) : null);
        } else {
            ret = Future.succeededFuture(DomainUtil.createParticipant(identity));
        }
        return ret;
    }

    // a system user acts in the SYSTEM scope, and a scoped identity in the scope it carries
    private static boolean actsIn(ParticipantIdentity identity, String organizationId, String applicationId) {
        ParticipantScope scope = DomainUtil.scopeOf(identity);
        return Objects.equals(scope.organizationId(), organizationId) && Objects.equals(scope.applicationId(), applicationId);
    }

    /**
     * Applies the owning application's tenant policy to a new APPLICATION-scope user: when the
     * platform manages the app's tenants and no explicit tenantId was supplied, a fresh UUID
     * becomes the user's tenantId. Deliberately NOT the user's id — the tenantId is an ES
     * routing key and part of the immutable _id of every SHARED entity the user writes, while
     * createUser accepts caller-supplied ids of any shape; a dedicated UUID keeps tenant
     * identity decoupled from id semantics.
     */
    private <T extends UserParticipantIdentity> Future<T> applyTenantPolicy(T user) {
        if (!(user instanceof ApplicationParticipantIdentity applicationUser) || applicationUser.getTenantId() != null) {
            return Future.succeededFuture(user);
        }
        return applicationRepository.findById(applicationUser.getApplicationId(), applicationUser.getOrganizationId())
                .map(app -> {
                    if (app == null) {
                        throw new IllegalArgumentException(
                                "Application " + applicationUser.getApplicationId() + " not found in organization "
                                + applicationUser.getOrganizationId());
                    }
                    if (app.getTenantManagement() == TenantManagement.SYSTEM) {
                        applicationUser.setTenantId(UUID.randomUUID().toString());
                    } else {
                        throw new IllegalArgumentException("A user of application " + app.getId() + " belongs to one of its tenants,"
                                                           + " which its administrators manage, so the tenant must be named.");
                    }
                    return user;
                });
    }

//    @Override // commented off the interface — kept for the eventual user-management UI
    public Future<Void> changePassword(String identityId, String currentPassword, String newPassword) {
        Validate.notNull(identityId, "identityId cannot be null");
        Validate.notNull(currentPassword, "currentPassword cannot be null");
        Validate.notNull(newPassword, "newPassword cannot be null");

        return credentialRepository.findById(identityId)
                .compose(credential -> {
                    if (credential == null) {
                        return Future.failedFuture(
                                new IllegalArgumentException("No credential found for user " + identityId));
                    }
                    if (!DomainUtil.verifyPassword(currentPassword, credential.getSecretHash())) {
                        return Future.failedFuture(
                                new IllegalArgumentException("Current password is incorrect"));
                    }
                    return saveCredential(identityId, newPassword).mapEmpty();
                });
    }

//    @Override
    public Future<Void> resetPassword(String identityId, String newPassword) {
        Validate.notNull(identityId, "identityId cannot be null");
        Validate.notNull(newPassword, "newPassword cannot be null");

        return saveCredential(identityId, newPassword).mapEmpty();
    }

    @Override
    public Future<DelegatingParticipantIdentity> findOrCreateDelegate(Participant owner,
                                                                      DelegateType kind,
                                                                      String clientKey,
                                                                      String displayName) {
        Validate.notNull(owner, "owner is required");
        Validate.notBlank(owner.getId(), "owner id is required");
        Validate.notNull(kind, "kind is required");
        Validate.notBlank(clientKey, "clientKey is required");
        Validate.notBlank(displayName, "displayName is required");
        ParticipantScope scope = DomainUtil.scopeOf(owner);

        return identityRepository.findByOwnerAndClientKey(owner.getId(), clientKey, scope.organizationId(), scope.applicationId())
                .compose(existing -> {
                    DelegatingParticipantIdentity delegate;
                    if (existing != null) {
                        delegate = existing;
                    } else {
                        delegate = new DelegatingParticipantIdentity();
                        delegate.setOwnerId(owner.getId())
                                .setClientKey(clientKey)
                                .setDelegateType(kind)
                                // the delegate wields the owner's authority, so it lives at the exact
                                // scope the owner is signed in to, tenant included
                                .setOrganizationId(scope.organizationId())
                                .setApplicationId(scope.applicationId())
                                .setTenantId(scope.tenantId())
                                .setCreated(new Date());
                    }
                    delegate.setDisplayName(displayName);
                    delegate.setEnabled(true);
                    // sync so the (ownerId, clientKey) uniqueness search sees this write before
                    // the next approval of the same client can run
                    return saveSync(delegate).map(DelegatingParticipantIdentity.class::cast);
                });
    }

    @Override
    public Future<Page<DelegatingParticipantIdentity>> findDelegatesByOwner(Participant owner, Pageable pageable) {
        ParticipantScope scope = DomainUtil.scopeOf(owner);
        return identityRepository.findDelegatesByOwner(owner.getId(), scope.organizationId(), scope.applicationId(), pageable);
    }

    @Override
    public Future<MachineProvisionResult> createMachine(MachineParticipantIdentity machine) {
        Validate.notNull(machine, "machine is required");
        Validate.notNull(machine.getMachineType(), "machine.machineType is required");

        Date now = new Date();
        machine.setCreated(now);
        machine.setEnabled(true);

        // the secret's plaintext exists only here — the caller sees it once, storage keeps a hash
        String clientSecret = DomainUtil.generateUrlSafeToken(MACHINE_SECRET_BYTES);

        // sync so the console's immediate re-query lists the new machine
        return saveSync(machine)
                .map(MachineParticipantIdentity.class::cast)
                .compose(saved -> saveCredential(saved.getId(), clientSecret)
                        .map(new MachineProvisionResult(saved, clientSecret)));
    }

    @Override
    public Future<Page<MachineParticipantIdentity>> findMachinesByScope(String organizationId, String applicationId, Pageable pageable) {
        requireOrgWithApp(organizationId, applicationId);
        return identityRepository.findMachinesByScope(organizationId, applicationId, pageable);
    }

    @Override
    public Future<String> rotateMachineSecret(String machineId) {
        Validate.notBlank(machineId, "machineId is required");
        return findById(machineId)
                .compose(identity -> {
                    if (!(identity instanceof MachineParticipantIdentity)) {
                        throw new IllegalArgumentException("Machine not found.");
                    }
                    String clientSecret = DomainUtil.generateUrlSafeToken(MACHINE_SECRET_BYTES);
                    return saveCredential(identity.getId(), clientSecret).map(clientSecret);
                });
    }

    @Override
    public Future<MachineParticipantIdentity> verifyMachineCredentials(String machineId, String clientSecret) {
        Validate.notBlank(machineId, "machineId is required");
        Validate.notBlank(clientSecret, "clientSecret is required");

        return findById(machineId)
                .compose(identity -> {
                    // one generic rejection for every miss — no oracle for which check failed; a failure of the
                    // stores behind the checks is not a rejection and fails the future as itself
                    if (!(identity instanceof MachineParticipantIdentity machine) || !machine.isEnabled()) {
                        throw new AuthenticationException("Invalid credentials");
                    }
                    return credentialRepository.findById(machine.getId())
                            .map(credential -> {
                                if (credential == null
                                        || !DomainUtil.verifyPassword(clientSecret, credential.getSecretHash())) {
                                    throw new AuthenticationException("Invalid credentials");
                                }
                                return machine;
                            });
                });
    }

    // An identity acting as itself leaves the stores it is held in, with its organization, every group and every
    // grant, so one created again under its id starts with none; a delegate holds nothing of its own
    private Future<Void> withdrawn(ParticipantIdentity identity) {
        Future<Void> ret = Future.succeededFuture();
        if (identity != null && !(identity instanceof DelegatingParticipantIdentity)) {
            String user = AuthzNameUtil.object(AuthzConstants.USER_TYPE, identity.getId());
            ParticipantScope scope = DomainUtil.scopeOf(identity);
            if (scope.applicationId() != null) {
                ret = relationships.removeSubject(AuthzGraphUtil.authzApplicationId(scope.organizationId(), scope.applicationId()), user);
            }
            // an application's end user is held in its application's store alone
            if (!(identity instanceof ApplicationParticipantIdentity)) {
                ret = ret.compose(v -> relationships.removeSubject(AuthzStoreService.SYSTEM, user));
            }
        }
        return ret;
    }

    @Override
    protected Future<Void> beforeDelete(String id) {
        // Everything that signs the identity in or that it authorized goes with it: its credential, read by id
        // so its delete never waits for search visibility; its bindings; the device-code and authorization-code
        // grants it approved, which would otherwise redeem to a deleted identity until they expire; and its
        // refresh tokens. Delegates it owns go with it as well — a delegate must not outlive the authority it wields
        // (resolveParticipant would reject it anyway; this is hygiene). It also leaves the authorization stores it is
        // held in, so one created again under its id starts with no grants.
        return identityRepository.findById(id)
                .compose(this::withdrawn)
                .compose(v -> credentialRepository.deleteById(id))
                .compose(v -> bindingRepository.deleteByIdentity(id))
                .compose(v -> deviceCodeGrantRepository.deleteByIdentity(id))
                .compose(v -> oauthAuthorizationGrantRepository.deleteByIdentity(id))
                .compose(v -> refreshTokenService.deleteAllFor(id))
                .compose(v -> identityRepository.findAllDelegatesByOwner(id, Pageable.create(0, 1000, Sort.by("created"))))
                .compose(delegates -> {
                    List<Future<Void>> deletes = delegates.getContent().stream()
                            .map(delegate -> deleteById(delegate.getId()))
                            .toList();
                    return Future.all(deletes).mapEmpty();
                });
    }

}
