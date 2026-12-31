package org.kinotic.management.internal.api.services;

import io.vertx.core.Context;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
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
import org.kinotic.domain.internal.api.services.AbstractOrganizationScopedService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.api.exceptions.BetaLimitException;
import org.kinotic.grind.api.model.ExclusiveJobRunningException;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.grind.api.services.JobService;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.management.api.config.BetaLimitsProperties;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.management.api.repositories.UiDeploymentRepository;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.domain.api.services.EntitlementService;
import org.kinotic.domain.api.services.security.ApplicationSignUpService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.PasswordConfigurationService;
import org.kinotic.management.api.services.OrganizationDeletionJobDefinitionFactory;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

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
    private final ApplicationSignUpService applicationSignUpService;
    private final OidcConfigurationService oidcConfigurationService;
    private final PasswordConfigurationService passwordConfigurationService;
    private final UiDeploymentRepository uiDeploymentRepository;
    private final OrganizationDeletionJobDefinitionFactory jobDefinitionFactory;
    private final JobService jobService;
    private final JobRunRepository jobRunRepository;
    private final Vertx vertx;
    private final EntitlementService entitlementService;
    private final BetaLimitsProperties betaLimits;

    public DefaultApplicationService(ApplicationRepository repository,
                                     ApplicationSignUpService applicationSignUpService,
                                     OidcConfigurationService oidcConfigurationService,
                                     PasswordConfigurationService passwordConfigurationService,
                                     UiDeploymentRepository uiDeploymentRepository,
                                     OrganizationDeletionJobDefinitionFactory jobDefinitionFactory,
                                     JobService jobService,
                                     JobRunRepository jobRunRepository,
                                     Vertx vertx,
                                     EntitlementService entitlementService,
                                     KinoticManagementApiProperties properties,
                                     SecurityContext securityContext) {
        super(repository, securityContext);
        this.applicationRepository = repository;
        this.applicationSignUpService = applicationSignUpService;
        this.oidcConfigurationService = oidcConfigurationService;
        this.passwordConfigurationService = passwordConfigurationService;
        this.uiDeploymentRepository = uiDeploymentRepository;
        this.jobDefinitionFactory = jobDefinitionFactory;
        this.jobService = jobService;
        this.jobRunRepository = jobRunRepository;
        this.vertx = vertx;
        this.entitlementService = entitlementService;
        this.betaLimits = properties.getManagementApi().getBetaLimits();
    }

    @Override
    public Future<Application> createApplicationIfNotExist(String name, String description, TenantManagement tenantManagement) {
        String applicationId = DomainUtil.slugifyId(name);
        String organizationId = requireOrganizationId();
        return findById(applicationId)
                .compose(application -> {
                    Future<Application> ret;
                    if(application != null){
                        // an existing application keeps its tenant policy: flipping it here would
                        // split its users into tenanted and untenanted halves, since only users
                        // created while it is enabled receive a tenant
                        ret = Future.succeededFuture(application);
                    }else{
                        Application newApplication = new Application(name, description);
                        newApplication.setOrganizationId(organizationId);
                        // a caller with no tenancy opinion, such as the CLI ensuring the app row exists,
                        // omits the argument and leaves tenants to their administrators
                        newApplication.setTenantManagement(tenantManagement != null ? tenantManagement : TenantManagement.TENANT_ADMINISTRATORS);
                        ret = save(newApplication);
                    }
                    return ret;
                });
    }

    @Override
    public Future<Application> create(Application entity) {
        // Force the id to derive from the name; beforeSave mints it from the slug.
        entity.setId(null);
        return failOnDuplicateName(super.create(entity), entity);
    }

    @Override
    public Future<Application> createSync(Application entity) {
        entity.setId(null);
        return failOnDuplicateName(super.createSync(entity), entity);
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
        return findById(id).compose(application -> application == null
                ? Future.succeededFuture()
                : startDeletion(application, participant));
    }

    private Future<JobRun> startDeletion(Application application, OrganizationParticipant participant) {
        Context context = vertx.getOrCreateContext();
        JobRunHandle handle = jobService.run(jobDefinitionFactory.createApplicationJobDefinition(application, participant),
                                             deletionOwner(application));
        String jobRunId = handle.getJobRunId();
        // the subscription is what starts the run, and its outcome is recorded on the run; a refusal reaches the
        // caller through the first event below
        handle.completion().onFailure(error -> {
            if (!(error instanceof ExclusiveJobRunningException)) {
                log.warn("Run {} deleting application {} failed", jobRunId, application.getId(), error);
            }
        });
        // the run and its PENDING task records are written before its first event is emitted
        return Future.fromCompletionStage(handle.getEvents().next().toFuture(), context)
                     .compose(firstEvent -> jobRunRepository.findRun(jobRunId));
    }

    private Future<Void> runDeleteJob(String id) {
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        return findById(id).compose(application -> application == null
                ? Future.succeededFuture()
                : runDeletion(application, participant));
    }

    private Future<Void> runDeletion(Application application, OrganizationParticipant participant) {
        Context context = vertx.getOrCreateContext();
        // the run completes on its own thread
        return Future.fromCompletionStage(jobService.run(jobDefinitionFactory.createApplicationJobDefinition(application, participant),
                                                         deletionOwner(application))
                                                    .completion()
                                                    .toCompletionStage(),
                                          context);
    }

    private static JobOwner deletionOwner(Application application) {
        return JobOwner.ofApplication(application.getOrganizationId(), application.getId(), null);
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
        return findById(entity.getId()).compose(stored -> {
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
        return findById(applicationId).compose(application -> {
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
