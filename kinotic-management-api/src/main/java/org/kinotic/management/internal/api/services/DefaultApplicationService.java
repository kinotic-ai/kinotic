package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.authz.api.services.ObjectLockService;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.utils.HostLabelUtil;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.common.api.oidc.OidcProviderType;
import org.kinotic.domain.api.model.security.ApplicationLoginProvider;
import org.kinotic.domain.api.model.security.ApplicationOidcConfiguration;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.api.model.security.LoginScope;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.AuthzStoreRepository;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.internal.api.services.AbstractOrganizationScopedService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.api.exceptions.BetaLimitException;
import org.kinotic.domain.api.services.EntitlementService;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.config.BetaLimitsProperties;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.repositories.UiDeploymentRepository;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.internal.api.services.security.CallerPermissions;
import org.kinotic.domain.api.services.security.ApplicationSignUpService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.PasswordConfigurationService;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

@Slf4j
@Component
public class DefaultApplicationService extends AbstractOrganizationScopedService<Application> implements ApplicationService {

    // every site label, <app>--<ui>, must leave room for at least this long a UI name
    private static final int MIN_UI_NAME_LENGTH = 1;

    private static final String DELETE_DESCRIPTION = "Deletes the application and everything kept for it: its projects,"
            + " with their deployments, entity definitions and all the data stored under them; its users, machines"
            + " and delegates; the views, conversations and preferences the User Specific Experience kept for its"
            + " users; its invitations, sign-in providers and tenants; its service directory entries; the records"
            + " and logs of the workloads that ran for it; and its earlier job runs. The projects' repositories on GitHub are kept, and those Kinotic hosts are deleted."
            + " Runs as a job listed among the organization's job runs and completes when the job does. The data"
            + " cannot be recovered.";

    private final ApplicationRepository applicationRepository;
    private final ProjectRepository projectRepository;
    private final EntityDefinitionRepository entityDefinitionRepository;
    private final CallerPermissions permissions;
    private final ApplicationSignUpService applicationSignUpService;
    private final OidcConfigurationService oidcConfigurationService;
    private final PasswordConfigurationService passwordConfigurationService;
    private final UiDeploymentRepository uiDeploymentRepository;
    private final DeleteJobRunner deleteJobRunner;
    private final EntitlementService entitlementService;
    private final BetaLimitsProperties betaLimits;
    private final ObjectLockService locks;
    private final ApplicationStoreProvisioner storeProvisioner;
    private final AuthzStoreRepository stores;

    public DefaultApplicationService(ApplicationRepository repository,
                                     ProjectRepository projectRepository,
                                     EntityDefinitionRepository entityDefinitionRepository,
                                     CallerPermissions permissions,
                                     ApplicationSignUpService applicationSignUpService,
                                     OidcConfigurationService oidcConfigurationService,
                                     PasswordConfigurationService passwordConfigurationService,
                                     UiDeploymentRepository uiDeploymentRepository,
                                     DeleteJobRunner deleteJobRunner,
                                     EntitlementService entitlementService,
                                     KinoticManagementApiProperties properties,
                                     SecurityContext securityContext,
                                     ObjectLockService locks,
                                     ApplicationStoreProvisioner storeProvisioner,
                                     AuthzStoreRepository stores) {
        super(repository, securityContext);
        this.applicationRepository = repository;
        this.projectRepository = projectRepository;
        this.entityDefinitionRepository = entityDefinitionRepository;
        this.permissions = permissions;
        this.applicationSignUpService = applicationSignUpService;
        this.oidcConfigurationService = oidcConfigurationService;
        this.passwordConfigurationService = passwordConfigurationService;
        this.uiDeploymentRepository = uiDeploymentRepository;
        this.deleteJobRunner = deleteJobRunner;
        this.entitlementService = entitlementService;
        this.betaLimits = properties.getManagementApi().getBetaLimits();
        this.locks = locks;
        this.storeProvisioner = storeProvisioner;
        this.stores = stores;
    }

    // Read before the engine is asked, so a missing id never leaves a denial in the engine's caches for the
    // record's creation to outlive; the functions the gateway checked on the application read it with
    // super.findById
    @Override
    public Future<Application> findById(String id) {
        return super.findById(id).compose(application -> application == null
                ? Future.succeededFuture(null)
                : permissions.holds(AuthzConstants.APPLICATION_TYPE, AuthzConstants.CAN_READ, id)
                             // an application the caller may not read is reached through a project or an entity
                             // definition in it the caller reads
                             .compose(held -> held ? Future.succeededFuture(true) : visibleIds().map(ids -> ids == null || ids.contains(id)))
                             .map(visible -> visible ? application : null));
    }

    // What the caller may see, null for every application of the organization: the applications it reads, and
    // those containing a project or an entity definition it reads, so a grant anywhere inside an application makes
    // the application reachable
    @Override
    protected Future<Set<String>> visibleIds() {
        String organizationId = requireOrganizationId();
        return permissions.findAccessibleIds(AuthzConstants.APPLICATION_TYPE, AuthzConstants.CAN_READ).compose(applications -> applications == null
                ? Future.succeededFuture(null)
                : Future.all(permissions.listAccessible(ProjectService.RESOURCE_TYPE, AuthzConstants.CAN_READ)
                                        .compose(ids -> projectRepository.findApplicationIdsOf(ids, organizationId)),
                             permissions.listAccessible(EntityDefinitionService.RESOURCE_TYPE, AuthzConstants.CAN_READ)
                                        .compose(ids -> entityDefinitionRepository.findApplicationIdsOf(ids, organizationId)))
                        .map(containing -> {
                            Set<String> ret = new HashSet<>(applications);
                            for (int i = 0; i < containing.size(); i++) {
                                ret.addAll(containing.<Collection<String>>resultAt(i));
                            }
                            return ret;
                        }));
    }

    @Override
    public Future<Application> createApplicationIfNotExist(String name, String description, TenantManagement tenantManagement) {
        String applicationId = DomainUtil.slugifyId(name);
        String organizationId = requireOrganizationId();
        return exclusively(applicationId, () -> super.findById(applicationId)
                .compose(application -> {
                    Future<Application> ret;
                    if(application != null){
                        // an existing application keeps its tenant policy: flipping it here would
                        // split its users into tenanted and untenanted halves, since only users
                        // created while it is enabled receive a tenant. Provisioning writes the store's record
                        // last, so an application with no record was left by a server that stopped while
                        // provisioning it; it is provisioned here, which is idempotent, so it is not returned
                        // before its store exists. The store of an application being deleted is released by the
                        // delete job, so it is not provisioned again
                        ret = application.isDeleting()
                                ? Future.succeededFuture(application)
                                : stores.findById(AuthzGraphUtil.authzApplicationId(organizationId, applicationId))
                                        .compose(record -> record != null
                                                ? Future.succeededFuture(application)
                                                : storeProvisioner.provisionStored(application));
                    }else{
                        Application newApplication = new Application(name, description);
                        newApplication.setOrganizationId(organizationId);
                        // a caller with no tenancy opinion, such as the CLI ensuring the app row exists,
                        // omits the argument and leaves tenants to their administrators
                        newApplication.setTenantManagement(tenantManagement != null ? tenantManagement : TenantManagement.TENANT_ADMINISTRATORS);
                        ret = super.create(newApplication).compose(this::provisioned);
                    }
                    return ret;
                }));
    }

    @Override
    public Future<Application> create(Application entity) {
        return created(entity, super::create);
    }

    @Override
    public Future<Application> createSync(Application entity) {
        return created(entity, super::createSync);
    }

    private Future<Application> created(Application entity, Function<Application, Future<Application>> create) {
        // the id always derives from the name, whatever id the caller sent
        entity.setId(DomainUtil.slugifyId(entity.getName()));
        return exclusively(entity.getId(), () -> failOnDuplicateName(create.apply(entity), entity).compose(this::provisioned));
    }

    // One caller at a time creates, provisions or releases the store of the application of an id. A create whose
    // store fails to provision deletes the application again, so a caller finding the record meanwhile would be
    // answered with an application about to be deleted, and a release would leave the store a create is still writing
    private <T> Future<T> exclusively(String applicationId, Supplier<Future<T>> changes) {
        return locks.exclusively(AuthzGraphUtil.authzApplication(requireOrganizationId(), applicationId), changes);
    }

    // An application whose store could not be provisioned is deleted again with whatever provisioning wrote, so the
    // create can be made again
    private Future<Application> provisioned(Application application) {
        return storeProvisioner.provision(application)
                               .recover(e -> scopedRepository.deleteByIdSync(application.getId(), application.getOrganizationId())
                                                             .compose(v -> storeProvisioner.release(application.getOrganizationId(), application.getId()))
                                                             // the caller sees the provisioning failure, so a record or store
                                                             // the rollback left behind is reported here
                                                             .onFailure(rollback -> log.warn("Could not roll back application {} after its store failed to provision",
                                                                                             application.getId(), rollback))
                                                             .transform(deleted -> Future.<Application>failedFuture(e)));
    }

    // The caller supplied a name, not the derived id an AlreadyExistsException would reference
    private static Future<Application> failOnDuplicateName(Future<Application> created,
                                                           Application entity) {
        return created.recover(ex -> AlreadyExistsException.isCause(ex)
                ? Future.failedFuture(new AlreadyExistsException(
                        "An application named '" + entity.getName() + "' already exists"))
                : Future.failedFuture(ex));
    }

    // The description CrudService gives its delete says nothing of what goes with an application
    @McpTool(description = DELETE_DESCRIPTION)
    @Override
    public Future<Void> deleteById(String id) {
        return runDeleteJob(id);
    }

    @McpTool(description = DELETE_DESCRIPTION)
    @Override
    public Future<Void> deleteByIdSync(String id) {
        return runDeleteJob(id);
    }

    @Override
    public Future<JobRun> startDelete(String id) {
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        return super.findById(id).compose(application -> application == null
                ? Future.succeededFuture()
                : deleteJobRunner.startApplicationDelete(application, participant));
    }

    private Future<Void> runDeleteJob(String id) {
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        return super.findById(id).compose(application -> application == null
                ? Future.succeededFuture()
                : deleteJobRunner.deleteApplication(application, participant));
    }

    @Override
    protected Future<Void> beforeSave(Application entity) {
        Validate.notNull(entity.getName(), "Application name cannot be null");

        if (entity.getId() == null) {
            entity.setId(DomainUtil.slugifyId(entity.getName()));
        }
        // Validate only; re-minting an update's id would silently write a new document
        DomainUtil.validateApplicationId(entity.getId());
        ApplicationKey applicationKey = new ApplicationKey(requireOrganizationId(), entity.getId());
        // the id never changes after creation, so an application whose API host label exceeds DNS's limit could
        // never be reached, and one too long for a site label could never publish a UI
        Validate.isTrue(HostLabelUtil.label(applicationKey).length() <= HostLabelUtil.MAX_HOST_LABEL_LENGTH,
                        "The application's API host label '%s' exceeds %d characters; shorten the application name",
                        HostLabelUtil.label(applicationKey), HostLabelUtil.MAX_HOST_LABEL_LENGTH);
        Validate.isTrue(entity.getId().length() + HostLabelUtil.HOST_LABEL_SEPARATOR.length() + MIN_UI_NAME_LENGTH <= HostLabelUtil.MAX_SITE_LABEL_LENGTH,
                        "The application id '%s' leaves no room for a UI name in its sites' labels, which are held to"
                                + " %d characters so a tenant's name fits in front; shorten the application name",
                        entity.getId(), HostLabelUtil.MAX_SITE_LABEL_LENGTH);
        entity.setUpdated(new Date());
        // the mark is the delete job's alone, which a save neither sets nor, storing an application without it, clears
        entity.setDeleting(false);
        return super.findById(entity.getId()).compose(stored -> {
            Validate.validState(stored == null || !stored.isDeleting(), "Application %s is being deleted", entity.getId());
            entity.setCreated(stored != null ? stored.getCreated() : entity.getUpdated());
            requireUseEntitlement(entity, stored);
            return requireRoomForApplication(stored).compose(v -> resolvePrimaryUiUrl(entity, stored, applicationKey));
        });
    }

    // Only turning it on needs the license, so an application that already has it on can still be edited once the license lapses
    private void requireUseEntitlement(Application entity, Application stored) {
        boolean turningOn = entity.isUseEnabled() && (stored == null || !stored.isUseEnabled());
        Validate.validState(!turningOn || entitlementService.allows(EnterpriseFeature.USER_SPECIFIC_EXPERIENCE),
                            "Turning on the User Specific Experience needs a Kinotic Enterprise License that turns on %s",
                            EnterpriseFeature.USER_SPECIFIC_EXPERIENCE);
    }

    // Only a new application counts against the cap, so a stored one can always be updated
    private Future<Void> requireRoomForApplication(Application stored) {
        Integer max = betaLimits.getMaxApplicationsPerOrganization();
        Future<Void> ret;
        if (max == null || stored != null) {
            ret = Future.succeededFuture();
        } else {
            // an application being deleted is not counted
            ret = applicationRepository.countNotDeleting(requireOrganizationId()).compose(count -> count >= max
                    ? Future.failedFuture(new BetaLimitException(
                            "Your organization already has " + count + " applications, the most it can have."
                                    + " Build in one of its existing applications instead, or delete one it no longer needs."))
                    : Future.<Void>succeededFuture());
        }
        return ret;
    }

    private Future<Void> resolvePrimaryUiUrl(Application entity, Application stored, ApplicationKey applicationKey) {
        Future<String> primaryUiUrl;
        if (entity.getPrimaryUiId() == null) {
            primaryUiUrl = Future.succeededFuture();
        } else if (stored != null && entity.getPrimaryUiId().equals(stored.getPrimaryUiId())) {
            // resolved only when it changes, so removing the primary UI's deployment never fails the application's other edits
            primaryUiUrl = Future.succeededFuture(stored.getPrimaryUiUrl());
        } else {
            primaryUiUrl = publishedUiUrl(applicationKey, entity.getPrimaryUiId());
        }
        return primaryUiUrl.compose(url -> {
            entity.setPrimaryUiUrl(url);
            return Future.succeededFuture();
        });
    }

    private Future<String> publishedUiUrl(ApplicationKey applicationKey, String uiName) {
        // a site's id names its organization, application and UI, so a site with this id is one of this application's UIs
        return uiDeploymentRepository.findById(HostLabelUtil.siteId(applicationKey, uiName))
                .map(site -> {
                    Validate.isTrue(site != null, "The application '%s' has no published UI named '%s'",
                                    applicationKey.applicationId(), uiName);
                    return site.getUrl();
                });
    }

    @Override
    public Future<List<ApplicationLoginProvider>> getLoginMethods(String applicationId) {
        Validate.notNull(applicationId, "applicationId cannot be null");
        return super.findById(applicationId).compose(application -> {
            Validate.isTrue(application != null, "The organization has no application %s", applicationId);
            return applicationSignUpService.findLoginProviders(new LoginScope(application, null));
        });
    }

    @Override
    public Future<PasswordConfiguration> savePasswordLogin(String applicationId, boolean signUp) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        return passwordConfigurationService.save(new PasswordConfiguration().setOrganizationId(requireOrganizationId())
                                                                            .setApplicationId(applicationId)
                                                                            .setEnabled(true)
                                                                            .setCreateUserOnSignIn(signUp));
    }

    @Override
    public Future<ApplicationOidcConfiguration> createManagedLoginProviderIfNotExist(String applicationId, OidcProviderType provider, boolean signUp) {
        return oidcConfigurationService.createManagedIfNotExist(applicationId, provider, signUp);
    }

}
