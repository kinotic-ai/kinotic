package org.kinotic.test.tests.core.application;

import io.vertx.core.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.RoleDefinition;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.common.api.oidc.OidcProviderType;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.InviteEmailTemplate;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.Tenant;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.NamedQueriesDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.model.persistence.idl.decorators.QueryDecorator;
import org.kinotic.domain.api.model.security.AccessOwner;
import org.kinotic.domain.api.model.security.ApplicationOidcConfiguration;
import org.kinotic.domain.api.model.security.Group;
import org.kinotic.domain.api.model.security.KinoticAudience;
import org.kinotic.domain.api.model.security.OwnedOidcConfiguration;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.api.model.security.TenantOidcConfiguration;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseMessageRole;
import org.kinotic.domain.api.model.use.UseMessage;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.domain.api.model.use.UseTranscriptEntry;
import org.kinotic.domain.api.model.use.UseTranscriptEntryType;
import org.kinotic.domain.api.model.use.UseTurnTranscript;
import org.kinotic.domain.api.model.use.UseView;
import org.kinotic.domain.api.ee.model.use.UseViewHistory;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.GroupRepository;
import org.kinotic.domain.api.repositories.ServiceDirectoryEntryRepository;
import org.kinotic.domain.api.ee.repositories.UseConversationRepository;
import org.kinotic.domain.api.ee.repositories.UseConversationReviewRepository;
import org.kinotic.domain.api.ee.repositories.UseTurnTranscriptRepository;
import org.kinotic.domain.api.ee.repositories.UsePreferenceRepository;
import org.kinotic.domain.api.ee.repositories.UseViewHistoryRepository;
import org.kinotic.domain.api.repositories.UseViewRepository;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.InviteService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.PasswordConfigurationService;
import org.kinotic.domain.api.services.security.RefreshTokenService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.JobRunFilter;
import org.kinotic.grind.api.model.TaskRecord;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.grind.api.model.events.JobRunEvent;
import org.kinotic.grind.api.model.events.TasksDiscoveredEvent;
import org.kinotic.grind.api.services.JobService;
import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.ServiceDefinition;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.model.AddApplicationUserRequest;
import org.kinotic.management.api.model.MigrationDefinition;
import org.kinotic.management.api.model.MigrationRequest;
import org.kinotic.management.api.model.MigrationResult;
import org.kinotic.management.api.config.BetaLimitsProperties;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.MicroserviceFailingAlert;
import org.kinotic.management.api.repositories.AlertRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.InviteEmailTemplateService;
import org.kinotic.management.api.services.JobMonitoringService;
import org.kinotic.management.api.services.MigrationService;
import org.kinotic.management.api.services.NamedQueriesDefinitionService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.OrganizationFeatureFlagService;
import org.kinotic.management.api.services.TenantService;
import org.kinotic.management.api.services.security.ApplicationAccessService;
import org.kinotic.management.api.services.security.MachineService;
import org.kinotic.management.api.services.security.MemberService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.sample.TestDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that deleting an application runs a job, listed among its organization's job runs, that deletes
 * everything kept for the application: its project, as a step of the same run; its user, machine and invitation;
 * its groups, the default group among them;
 * the view, conversation and preference the User Specific Experience kept for a user;
 * its sign-in providers and feature flags, and its tenant with theirs; its named queries; its entity definitions with
 * their data, one left by a project that no longer exists among them; the record of the migrations applied to its project; the
 * service directory entry of a service it registered; the record of a workload that ran for it and has ended; and a
 * job run made for it earlier, leaving the run of the delete as its only one. An
 * application created again under the same name starts with none of them. An application being deleted takes
 * nothing new, holds no place against the organization's limit of applications, and is still deleted. Starting
 * the delete answers with the recorded run, which goes on to delete the application. Deleting a
 * project on its own runs a job that deletes its named queries, its entity definitions with their data, the
 * record of its migrations, its service directory entry and its earlier job run, and leaves its application with
 * what is kept for its other project; a project being deleted takes no writes and no migrations
 * and is still deleted; and a project is created only in an application that exists.
 */
@SpringBootTest
public class ApplicationDeleteTests extends KinoticTestBase {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private KinoticManagementApiProperties properties;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private TenantService tenantService;

    @Autowired
    private MemberService members;

    @Autowired
    private MachineService machines;

    @Autowired
    private ApplicationAccessService applicationAccess;

    @Autowired
    private GroupRepository groups;

    @Autowired
    private InviteService invites;

    @Autowired
    private InviteEmailTemplateService inviteEmailTemplates;

    @Autowired
    private OidcConfigurationService oidcConfigurations;

    @Autowired
    private PasswordConfigurationService passwordConfigurations;

    @Autowired
    private OrganizationFeatureFlagService featureFlags;

    @Autowired
    private EntityDefinitionService entityDefinitionService;

    @Autowired
    private NamedQueriesDefinitionService namedQueriesDefinitionService;

    @Autowired
    private MigrationService migrationService;

    @Autowired
    private JobMonitoringService jobMonitoring;

    @Autowired
    private OrganizationService organizations;

    @Autowired
    private TestDataService testDataService;

    @Autowired
    private UseViewRepository useViews;

    @Autowired
    private UseViewHistoryRepository useViewHistories;

    @Autowired
    private UseConversationRepository useConversations;

    @Autowired
    private UseConversationReviewRepository useConversationReviews;

    @Autowired
    private UseTurnTranscriptRepository useTurnTranscripts;

    @Autowired
    private UsePreferenceRepository usePreferences;

    @Autowired
    private ServiceDirectoryEntryRepository serviceDirectory;

    @Autowired
    private WorkloadRepository workloads;

    @Autowired
    private AlertRepository alerts;

    @Autowired
    private JobService jobService;

    @Autowired
    private RefreshTokenService refreshTokens;

    @Autowired
    private RelationshipService relationships;

    private Organization organization;
    private OrganizationParticipant administrator;

    @BeforeEach
    public void createOrganization() throws Exception {
        organization = await(organizations.create(new Organization().setName("Application delete " + suffix())
                                                                    .setDescription("Organization of one application delete test")));
        administrator = new DefaultOrganizationParticipant("app-delete-admin-" + suffix(), organization.getId(),
                                                           Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER,
                                                                  "displayName", "Application Admin"),
                                                           List.of("ADMIN"));
        // the administrator binding a sign-up writes for the organization's founder
        await(relationships.bind(AuthzStoreService.SYSTEM, AuthzConstants.ORGANIZATION_ADMIN_ROLE,
                                 AuthzGraphUtil.authzUser(administrator.getId()),
                                 AuthzNameUtil.object(AuthzConstants.ORGANIZATION_TYPE, organization.getId())));
    }

    private <T> Future<T> asAdministrator(Supplier<Future<T>> call) {
        return runAs(administrator, call);
    }

    @Test
    public void deletingAnApplicationDeletesEverythingKeptForIt() throws Exception {
        String name = "Doomed " + suffix();
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist(name, "Deleted with all it has", TenantManagement.TENANT_ADMINISTRATORS)));
        String appId = application.getId();

        Project project = await(asAdministrator(() -> projectService.createSync(project(appId, "Main"))));
        Tenant tenant = await(asAdministrator(() -> tenantService.createTenantIfNotExist(appId, "Globex", "A customer")));

        ApplicationOidcConfiguration applicationProvider = await(asAdministrator(() -> oidcConfigurations.save(google(new ApplicationOidcConfiguration().setApplicationId(appId)), null)));
        TenantOidcConfiguration tenantProvider = await(asAdministrator(() -> oidcConfigurations.save(google(new TenantOidcConfiguration().setApplicationId(appId)
                                                                                                                                      .setTenantId(tenant.getId())), null)));
        PasswordConfiguration applicationPassword = await(asAdministrator(() -> passwordConfigurations.save(password(appId, null))));
        PasswordConfiguration tenantPassword = await(asAdministrator(() -> passwordConfigurations.save(password(appId, tenant.getId()))));
        FeatureFlag applicationFlag = await(asAdministrator(() -> featureFlags.save(new FeatureFlag().setName("checkout.newFlow")
                                                                                                    .setApplicationId(appId)
                                                                                                    .setEnabled(true))));
        FeatureFlag tenantFlag = await(asAdministrator(() -> featureFlags.save(new FeatureFlag().setName("checkout.newFlow")
                                                                                               .setApplicationId(appId)
                                                                                               .setTenantId(tenant.getId())
                                                                                               .setEnabled(false))));
        // a flag of another application of the organization stays
        String keptAppId = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Kept " + suffix(), "Keeps its flags", TenantManagement.TENANT_ADMINISTRATORS))).getId();
        FeatureFlag keptFlag = await(asAdministrator(() -> featureFlags.save(new FeatureFlag().setName("checkout.newFlow")
                                                                                             .setApplicationId(keptAppId)
                                                                                             .setEnabled(true))));
        await(asAdministrator(() -> inviteEmailTemplates.save(new InviteEmailTemplate().setApplicationId(appId)
                                                                                       .setSubject("Join {{applicationName}}")
                                                                                       .setHtmlBody("<a href=\"{{acceptUrl}}\">Join</a>")
                                                                                       .setTextBody("Join at {{acceptUrl}}"))));

        String email = "doomed-" + suffix() + "@example.test";
        await(asAdministrator(() -> members.addApplicationUser(new AddApplicationUserRequest().setEmail(email)
                                                                                              .setDisplayName("Pat Doomed")
                                                                                              .setApplicationId(appId)
                                                                                              .setTenantId(tenant.getId())
                                                                                              .setSendInvitation(true))));
        assertNotNull(await(invites.findPendingInvite(email, organization.getId(), appId)));
        // a session of that user, kept as a refresh token
        String userId = await(asAdministrator(() -> members.findApplicationUsers(appId, Pageable.ofSize(1)))).getContent().getFirst().getId();
        String refreshToken = await(refreshTokens.issue(userId, KinoticAudience.PUBLISHED_SERVICES, "laptop"));
        await(asAdministrator(() -> machines.createMachine("API client", appId)));
        // a group of its users, beside the default group it was created with
        await(asAdministrator(() -> applicationAccess.saveGroup(appId, new Group().setName("Managers"))));
        AccessOwner groupsOwner = new AccessOwner(organization.getId(), appId);
        assertEquals(2L, totalOf(groups.findAllOf(groupsOwner, Pageable.ofSize(1))));

        EntityDefinition published = await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, project.getId(), "PersonPublished"))));
        await(asAdministrator(() -> entityDefinitionService.publish(published.getId())));
        await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, project.getId(), "PersonDraft"))));
        await(asAdministrator(() -> namedQueriesDefinitionService.create(countQuery(published))));
        MigrationResult migrated = await(asAdministrator(() -> migrationService.executeMigrations(seedMigration(project.getId(), "PersonPublished"))));
        assertTrue(migrated.success(), migrated.errorMessage());
        assertEquals(1, await(asAdministrator(() -> migrationService.getLastAppliedMigrationVersion(project.getId()))));

        // what the User Specific Experience keeps for a user of the application
        ApplicationKey applicationKey = new ApplicationKey(organization.getId(), appId);
        String ownerId = "owner-" + suffix();
        String viewId = "view-" + suffix();
        await(useViews.saveSync(new UseView().setId(viewId)
                                             .setOrganizationId(organization.getId())
                                             .setApplicationId(appId)
                                             .setOwnerId(ownerId)
                                             .setName("Open orders")
                                             .setSource("export default {}")));
        await(useViewHistories.saveSync(new UseViewHistory().setId(viewId)
                                                            .setOrganizationId(organization.getId())
                                                            .setApplicationId(appId),
                                        organization.getId()));
        await(useConversations.saveSync(new UseConversation().setId("conversation-" + suffix())
                                                             .setOrganizationId(organization.getId())
                                                             .setApplicationId(appId)
                                                             .setOwnerId(ownerId)
                                                             .setTitle("Show my open orders")
                                                             .setMessages(new ArrayList<>(List.of(new UseMessage(UseMessageRole.USER, "Show my open orders", new Date(),
                                                                                                                 List.of(), List.of(), null, null)))),
                                        organization.getId()));
        String reviewedConversationId = "conversation-" + suffix();
        await(useConversationReviews.saveSync(new UseConversationReview().setId(reviewedConversationId)
                                                                         .setOrganizationId(organization.getId())
                                                                         .setApplicationId(appId)
                                                                         .setOwnerId(ownerId),
                                              organization.getId()));
        await(useTurnTranscripts.record(new UseTurnTranscript()
                                                .setId(reviewedConversationId + ":0")
                                                .setOrganizationId(organization.getId())
                                                .setApplicationId(appId)
                                                .setConversationId(reviewedConversationId)
                                                .setStarted(new Date())
                                                .setEntries(List.of(new UseTranscriptEntry().setType(UseTranscriptEntryType.ANSWER)
                                                                                            .setStarted(new Date())
                                                                                            .setText("Your orders page is ready.")))));
        assertNotNull(await(useTurnTranscripts.findByTurn(organization.getId(), reviewedConversationId, 0)));
        await(usePreferences.saveSync(new UsePreference().setId("preference-" + suffix())
                                                         .setOrganizationId(organization.getId())
                                                         .setApplicationId(appId)
                                                         .setOwnerId(ownerId)
                                                         .setText("Dates as day, month, year"),
                                      organization.getId()));
        assertEquals(1L, totalOf(useViews.findAllForApplication(applicationKey, Pageable.ofSize(1))));

        // what running the application leaves: a service it registered, a workload that ran for it, and a job run
        await(serviceDirectory.upsertEntry(directoryEntry(appId, project.getId())));
        Workload ended = await(workloads.saveSync(endedWorkload(appId)));
        runJob(appId, project.getId());
        assertEquals(1L, totalOf(serviceDirectory.findEntriesScopedTo(organization.getId(), appId, Pageable.ofSize(1))));

        // an alert of a project, and one of a project that no longer exists
        await(alerts.saveSync(failingAlert(appId, project.getId()), organization.getId()));
        await(alerts.saveSync(failingAlert(appId, appId + "-gone"), organization.getId()));
        assertEquals(2L, totalOf(alerts.findAllOfTypesForApplication(appId, organization.getId(), List.of(), Pageable.ofSize(1))));

        // an entity definition of a project that no longer exists stays with the application
        EntityDefinition stray = strayDefinition(appId);
        await(asAdministrator(() -> entityDefinitionService.publish(stray.getId())));

        await(asAdministrator(() -> applicationService.deleteById(appId)));

        assertNull(await(asAdministrator(() -> applicationService.findById(appId))));
        assertEquals(0L, await(asAdministrator(() -> projectService.countForApplication(appId))));
        assertEquals(0L, totalOf(asAdministrator(() -> members.findApplicationUsers(appId, Pageable.ofSize(1)))));
        assertEquals(0L, totalOf(asAdministrator(() -> machines.findMachines(appId, Pageable.ofSize(1)))));
        assertEquals(0L, totalOf(groups.findAllOf(groupsOwner, Pageable.ofSize(1))));
        // a token that was deleted is unknown, where one that was only revoked would be a reuse
        ExecutionException unknownToken = assertThrows(ExecutionException.class, () -> await(refreshTokens.rotate(refreshToken)));
        assertTrue(unknownToken.getCause().getMessage().contains("Unknown refresh token"), unknownToken.getCause().getMessage());
        assertNull(await(invites.findPendingInvite(email, organization.getId(), appId)));
        assertNull(await(asAdministrator(() -> inviteEmailTemplates.findByApplication(appId))));
        assertNull(await(oidcConfigurations.findOwnedById(applicationProvider.getId(), organization.getId())));
        assertNull(await(oidcConfigurations.findOwnedById(tenantProvider.getId(), organization.getId())));
        assertNull(await(passwordConfigurations.findById(applicationPassword.getId(), organization.getId())));
        assertNull(await(passwordConfigurations.findById(tenantPassword.getId(), organization.getId())));
        List<String> flagsLeft = await(asAdministrator(() -> featureFlags.findAll(Pageable.ofSize(10)))).getContent()
                                                                                                    .stream().map(FeatureFlag::getId).toList();
        assertFalse(flagsLeft.contains(applicationFlag.getId()), flagsLeft.toString());
        assertFalse(flagsLeft.contains(tenantFlag.getId()), flagsLeft.toString());
        assertTrue(flagsLeft.contains(keptFlag.getId()), flagsLeft.toString());
        assertEquals(0L, await(asAdministrator(() -> tenantService.countForApplication(appId))));
        assertEquals(0L, await(asAdministrator(() -> namedQueriesDefinitionService.countForApplication(appId))));
        assertEquals(0L, await(asAdministrator(() -> entityDefinitionService.countForApplication(appId))));
        assertEquals(0L, totalOf(useViews.findAllForApplication(applicationKey, Pageable.ofSize(1))));
        assertEquals(0L, await(useViewHistories.countForApplication(appId, organization.getId())));
        assertEquals(0L, await(useConversations.countForApplication(appId, organization.getId())));
        assertEquals(0L, await(useConversationReviews.countForApplication(appId, organization.getId())));
        assertNull(await(useTurnTranscripts.findByTurn(organization.getId(), reviewedConversationId, 0)));
        assertEquals(0L, await(usePreferences.countForApplication(appId, organization.getId())));
        assertEquals(0L, totalOf(serviceDirectory.findEntriesScopedTo(organization.getId(), appId, Pageable.ofSize(1))));
        assertEquals(0L, totalOf(alerts.findAllOfTypesForApplication(appId, organization.getId(), List.of(), Pageable.ofSize(1))));
        assertNull(await(workloads.findById(ended.getId())));

        Page<JobRun> runs = await(asAdministrator(() -> jobMonitoring.findJobRuns(new JobRunFilter().setApplicationId(appId), Pageable.ofSize(10))));
        assertEquals(1, runs.getContent().size());
        JobRun run = runs.getContent().getFirst();
        assertEquals("application-delete", run.getName());
        assertEquals(appId, run.getApplicationId());
        assertEquals(organization.getId(), run.getOrganizationId());
        assertEquals(ExecutionStatus.COMPLETED, run.getStatus());
        // the project is deleted by steps of the application's run, and the run made earlier is deleted by it, which
        // is why the run above is the only one
        List<String> tasks = await(asAdministrator(() -> jobMonitoring.findTasks(run.getId(), Pageable.ofSize(100))))
                .getContent().stream().map(TaskRecord::getDescription).toList();
        assertTrue(tasks.contains("Delete project Main"), tasks.toString());

        // publishing creates the definition's index, which succeeds only where the deleted application's index is
        // gone, and the project's migrations are applied again only where the record of them is
        Application again = await(asAdministrator(() -> applicationService.createApplicationIfNotExist(name, "Created again under the same name", TenantManagement.TENANT_ADMINISTRATORS)));
        try {
            assertEquals(appId, again.getId());
            Project projectAgain = await(asAdministrator(() -> projectService.createSync(project(appId, "Main"))));
            assertEquals(project.getId(), projectAgain.getId());
            EntityDefinition republished = await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, projectAgain.getId(), "PersonPublished"))));
            await(asAdministrator(() -> entityDefinitionService.publish(republished.getId())));
            assertNull(await(asAdministrator(() -> migrationService.getLastAppliedMigrationVersion(projectAgain.getId()))));
            EntityDefinition strayAgain = strayDefinition(appId);
            await(asAdministrator(() -> entityDefinitionService.publish(strayAgain.getId())));
        } finally {
            await(asAdministrator(() -> applicationService.deleteById(appId)));
        }
    }

    @Test
    public void deletingAProjectDeletesEverythingKeptForItAndLeavesItsApplication() throws Exception {
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Keeper " + suffix(), "Outlives its project", TenantManagement.TENANT_ADMINISTRATORS)));
        String appId = application.getId();
        try {
            Project project = await(asAdministrator(() -> projectService.createSync(project(appId, "Main"))));
            Project other = await(asAdministrator(() -> projectService.createSync(project(appId, "Other"))));
            EntityDefinition published = await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, project.getId(), "PersonPublished"))));
            await(asAdministrator(() -> entityDefinitionService.publish(published.getId())));
            await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, project.getId(), "PersonDraft"))));
            await(asAdministrator(() -> namedQueriesDefinitionService.create(countQuery(published))));
            MigrationResult migrated = await(asAdministrator(() -> migrationService.executeMigrations(seedMigration(project.getId(), "PersonPublished"))));
            assertTrue(migrated.success(), migrated.errorMessage());
            EntityDefinition kept = await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, other.getId(), "PersonKept"))));
            await(serviceDirectory.upsertEntry(directoryEntry(appId, project.getId())));
            await(serviceDirectory.upsertEntry(directoryEntry(appId, other.getId())));
            runJob(appId, project.getId());
            runJob(appId, other.getId());
            await(alerts.saveSync(failingAlert(appId, project.getId()), organization.getId()));
            await(alerts.saveSync(failingAlert(appId, other.getId()), organization.getId()));

            await(asAdministrator(() -> projectService.deleteById(project.getId())));

            assertNull(await(asAdministrator(() -> projectService.findById(project.getId()))));
            assertEquals(0L, await(asAdministrator(() -> entityDefinitionService.countForProject(project.getId()))));
            assertEquals(0L, await(asAdministrator(() -> namedQueriesDefinitionService.countForProject(project.getId()))));
            // the application and its other project keep what is theirs
            assertNotNull(await(asAdministrator(() -> applicationService.findById(appId))));
            assertNotNull(await(asAdministrator(() -> projectService.findById(other.getId()))));
            assertNotNull(await(asAdministrator(() -> entityDefinitionService.findById(kept.getId()))));
            List<ServiceDirectoryEntry> entries = await(serviceDirectory.findEntriesScopedTo(organization.getId(), appId, Pageable.ofSize(10))).getContent();
            assertEquals(List.of(other.getId()), entries.stream().map(ServiceDirectoryEntry::getProjectId).toList());
            assertEquals(0L, totalOf(alerts.findAllOfTypesForProject(project.getId(), organization.getId(), List.of(), Pageable.ofSize(1))));
            assertEquals(1L, totalOf(alerts.findAllOfTypesForProject(other.getId(), organization.getId(), List.of(), Pageable.ofSize(1))));
            assertEquals(1, await(asAdministrator(() -> jobMonitoring.findJobRuns(new JobRunFilter().setProjectId(other.getId()), Pageable.ofSize(10))))
                    .getContent().size());

            Page<JobRun> runs = await(asAdministrator(() -> jobMonitoring.findJobRuns(new JobRunFilter().setProjectId(project.getId()), Pageable.ofSize(10))));
            assertEquals(1, runs.getContent().size());
            assertEquals("project-delete", runs.getContent().getFirst().getName());
            assertEquals(appId, runs.getContent().getFirst().getApplicationId());
            assertEquals(ExecutionStatus.COMPLETED, runs.getContent().getFirst().getStatus());

            // publishing creates the definition's index, which succeeds only where the deleted project's index is
            // gone, and the project's migrations are applied again only where the record of them is
            Project projectAgain = await(asAdministrator(() -> projectService.createSync(project(appId, "Main"))));
            assertEquals(project.getId(), projectAgain.getId());
            EntityDefinition republished = await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, projectAgain.getId(), "PersonPublished"))));
            await(asAdministrator(() -> entityDefinitionService.publish(republished.getId())));
            assertNull(await(asAdministrator(() -> migrationService.getLastAppliedMigrationVersion(projectAgain.getId()))));
        } finally {
            await(asAdministrator(() -> applicationService.deleteById(appId)));
        }
    }

    @Test
    public void aProjectAdministratorDeletesTheDefinitionsItMayNotRead() throws Exception {
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Shared " + suffix(), "Holds a project another member administers", TenantManagement.TENANT_ADMINISTRATORS)));
        String appId = application.getId();
        try {
            Project project = await(asAdministrator(() -> projectService.createSync(project(appId, "Main"))));
            EntityDefinition published = await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, project.getId(), "PersonPublished"))));
            await(asAdministrator(() -> entityDefinitionService.publish(published.getId())));
            await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, project.getId(), "PersonDraft"))));
            // holds the project and nothing of its application, so it reads none of the project's definitions
            OrganizationParticipant projectAdministrator = new DefaultOrganizationParticipant("project-delete-admin-" + suffix(), organization.getId(),
                                                                                              Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER,
                                                                                                     "displayName", "Project Admin"),
                                                                                              List.of());
            await(relationships.bind(AuthzStoreService.SYSTEM, AuthzNameUtil.roleId(ProjectService.RESOURCE_TYPE, AuthzConstants.ADMIN),
                                     AuthzGraphUtil.authzUser(projectAdministrator.getId()),
                                     AuthzGraphUtil.authzObject(organization.getId(), new Resource(ProjectService.RESOURCE_TYPE, project.getId()))));
            assertEquals(0L, await(runAs(projectAdministrator, () -> entityDefinitionService.countForProject(project.getId()))));

            await(runAs(projectAdministrator, () -> projectService.deleteById(project.getId())));

            assertNull(await(asAdministrator(() -> projectService.findById(project.getId()))));
            assertEquals(0L, await(asAdministrator(() -> entityDefinitionService.countForProject(project.getId()))));
        } finally {
            await(asAdministrator(() -> applicationService.deleteById(appId)));
        }
    }

    @Test
    public void anApplicationBeingDeletedTakesNothingNewAndIsStillDeleted() throws Exception {
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Closing " + suffix(), "Marked as being deleted", TenantManagement.TENANT_ADMINISTRATORS)));
        String appId = application.getId();
        Tenant tenant = await(asAdministrator(() -> tenantService.createTenantIfNotExist(appId, "Globex", "A customer")));
        await(asAdministrator(() -> passwordConfigurations.save(password(appId, null))));

        // what the delete job does first
        await(applicationRepository.markDeleting(new ApplicationKey(organization.getId(), appId)));

        assertBeingDeleted(() -> projectService.createSync(project(appId, "Main")));
        assertBeingDeleted(() -> projectService.createProjectIfNotExist(project(appId, "Main")));
        assertBeingDeleted(() -> tenantService.createTenantIfNotExist(appId, "Initech", "Another customer"));
        // a named query kept for no project has only the application's mark to refuse it
        NamedQueriesDefinition unowned = countQuery(personDefinition(appId, null, "PersonUnowned").setId("unowned-" + suffix()));
        assertBeingDeleted(() -> namedQueriesDefinitionService.create(unowned));
        // an entity definition for a project the application does not have has only the application's mark as well
        assertBeingDeleted(() -> entityDefinitionService.create(personDefinition(appId, appId + "-gone", "PersonLate")));
        assertBeingDeleted(() -> machines.createMachine("API client", appId));
        assertBeingDeleted(() -> applicationAccess.saveGroup(appId, new Group().setName("Latecomers")));
        assertBeingDeleted(() -> applicationAccess.saveRole(appId, new RoleDefinition(null, "Late role", null, false, null, null, Set.of(), Map.of(), false)));
        assertBeingDeleted(() -> members.addApplicationUser(new AddApplicationUserRequest().setEmail("late-" + suffix() + "@example.test")
                                                                                             .setDisplayName("Pat Late")
                                                                                             .setApplicationId(appId)
                                                                                             .setTenantId(tenant.getId())
                                                                                             .setSendInvitation(false)));
        assertBeingDeleted(() -> oidcConfigurations.save(google(new ApplicationOidcConfiguration().setApplicationId(appId)), null));
        assertBeingDeleted(() -> passwordConfigurations.save(password(appId, null)));
        assertBeingDeleted(() -> applicationService.save(application.setDescription("Edited while being deleted")));
        assertTrue(await(asAdministrator(() -> applicationService.findById(appId))).isDeleting());

        // the organization's only application is being deleted, so a limit of one leaves room for another
        betaLimits().setMaxApplicationsPerOrganization(1);
        try {
            Application replacement = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Replacement " + suffix(), "Made while the other is deleted", null)));
            await(asAdministrator(() -> applicationService.deleteById(replacement.getId())));
        } finally {
            betaLimits().setMaxApplicationsPerOrganization(null);
        }

        await(asAdministrator(() -> applicationService.deleteById(appId)));
        assertNull(await(asAdministrator(() -> applicationService.findById(appId))));
        assertEquals(0L, await(asAdministrator(() -> tenantService.countForApplication(appId))));
    }

    @Test
    public void startingADeleteAnswersWithItsRunAndTheRunDeletesTheApplication() throws Exception {
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Started " + suffix(), "Deleted by a started job", TenantManagement.TENANT_ADMINISTRATORS)));
        String appId = application.getId();
        await(asAdministrator(() -> projectService.createSync(project(appId, "Main"))));

        JobRun run = await(asAdministrator(() -> applicationService.startDelete(appId)));

        assertEquals("application-delete", run.getName());
        assertEquals(appId, run.getApplicationId());

        // a watch attaches to the run while it executes, replays its events from the start and ends with it; the
        // task records are read from the replay because a search sees them only once the index refreshes
        List<JobRunEvent> events = jobService.watchRun(run.getId()).collectList().block(Duration.ofMinutes(2));
        assertFalse(events.isEmpty(), "the run ended before the watch attached");
        TasksDiscoveredEvent discovered = assertInstanceOf(TasksDiscoveredEvent.class, events.getFirst());
        List<String> tasks = discovered.tasks().stream().map(TaskRecord::getDescription).toList();
        assertTrue(tasks.contains("Close the application"), tasks.toString());
        assertEquals(ExecutionStatus.COMPLETED, await(asAdministrator(() -> jobMonitoring.findJobRun(run.getId()))).getStatus());
        assertNull(await(asAdministrator(() -> applicationService.findById(appId))));
        assertEquals(0L, totalOf(projectRepository.findAllForApplication(appId, organization.getId(), Pageable.ofSize(1))));

        assertNull(await(asAdministrator(() -> applicationService.startDelete(appId))));
    }

    @Test
    public void aProjectBeingDeletedTakesNoWritesAndIsStillDeleted() throws Exception {
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist("Host " + suffix(), "Keeps a project being deleted", TenantManagement.TENANT_ADMINISTRATORS)));
        String appId = application.getId();
        try {
            ExecutionException noApplication = assertThrows(ExecutionException.class,
                                                            () -> await(asAdministrator(() -> projectService.createSync(project("no-such-app-" + suffix(), "Main")))));
            assertInstanceOf(IllegalArgumentException.class, noApplication.getCause());

            Project project = await(asAdministrator(() -> projectService.createSync(project(appId, "Main"))));
            EntityDefinition published = await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, project.getId(), "PersonPublished"))));
            await(asAdministrator(() -> entityDefinitionService.publish(published.getId())));
            EntityDefinition draft = await(asAdministrator(() -> entityDefinitionService.create(personDefinition(appId, project.getId(), "PersonDraft"))));
            await(asAdministrator(() -> namedQueriesDefinitionService.create(countQuery(published))));

            // what the delete job does first
            await(projectRepository.markDeleting(project.getId(), organization.getId()));

            assertBeingDeleted(() -> entityDefinitionService.create(personDefinition(appId, project.getId(), "PersonLate")));
            assertBeingDeleted(() -> entityDefinitionService.save(published.setDescription("Edited while being deleted")));
            assertBeingDeleted(() -> entityDefinitionService.publish(draft.getId()));
            assertBeingDeleted(() -> namedQueriesDefinitionService.create(countQuery(draft)));
            assertBeingDeleted(() -> namedQueriesDefinitionService.save(countQuery(published)));
            // a save that names no project still replaces the queries kept for this one
            NamedQueriesDefinition unowned = countQuery(published);
            unowned.setProjectId(null);
            assertBeingDeleted(() -> namedQueriesDefinitionService.save(unowned));
            assertBeingDeleted(() -> projectService.save(project));
            assertBeingDeleted(() -> projectService.retryRepoInitialization(project.getId()));
            MigrationResult refused = await(asAdministrator(() -> migrationService.executeMigrations(seedMigration(project.getId(), "PersonPublished"))));
            assertTrue(!refused.success() && refused.errorMessage().contains("is being deleted"), refused.errorMessage());

            await(asAdministrator(() -> projectService.deleteById(project.getId())));
            assertNull(await(asAdministrator(() -> projectService.findById(project.getId()))));
            assertEquals(0L, await(asAdministrator(() -> entityDefinitionService.countForProject(project.getId()))));
        } finally {
            await(asAdministrator(() -> applicationService.deleteById(appId)));
        }
    }

    private ServiceDirectoryEntry directoryEntry(String applicationId, String projectId) {
        String namespace = "org.example.reports";
        String serviceName = "ReportService";
        return new ServiceDirectoryEntry().setId("directory-entry-" + projectId + "-" + suffix())
                                          .setOrganizationId(organization.getId())
                                          .setApplicationId(applicationId)
                                          .setProjectId(projectId)
                                          .setNamespace(namespace)
                                          .setName(serviceName)
                                          .setVersion("1.0.0")
                                          .setZone(DomainUtil.applicationZone(organization.getId(), applicationId))
                                          .setServiceDefinition(new ServiceDefinition().setNamespace(namespace)
                                                                                       .setName(serviceName)
                                                                                       .addFunction(new FunctionDefinition().setName("findReports")));
    }

    private Workload endedWorkload(String applicationId) {
        Workload workload = new Workload("delete-test-" + suffix(), "alpine:latest");
        workload.setOrganizationId(organization.getId());
        workload.setApplicationId(applicationId);
        workload.setStatus(WorkloadStatus.STOPPED);
        return workload;
    }

    /** Runs a job for the project to its end, which leaves its run and task record. */
    private void runJob(String applicationId, String projectId) throws Exception {
        await(jobService.run(JobDefinition.create("Earlier work").name("earlier-work-" + suffix())
                                          .task(Tasks.fromCallable("Do nothing", () -> null)),
                             JobOwner.ofApplication(organization.getId(), applicationId, projectId))
                        .completion());
    }

    private BetaLimitsProperties betaLimits() {
        return properties.getManagementApi().getBetaLimits();
    }

    private void assertBeingDeleted(Supplier<Future<?>> call) {
        ExecutionException refused = assertThrows(ExecutionException.class, () -> await(asAdministrator(call::get)));
        assertInstanceOf(IllegalStateException.class, refused.getCause());
        assertTrue(refused.getCause().getMessage().contains("is being deleted"), refused.getCause().getMessage());
    }

    private Alert failingAlert(String applicationId, String projectId) {
        String deploymentId = "deployment-" + suffix();
        return new MicroserviceFailingAlert().setId(AlertRepository.alertId(AlertType.MICROSERVICE_FAILING, deploymentId))
                                             .setOrganizationId(organization.getId())
                                             .setApplicationId(applicationId)
                                             .setProjectId(projectId)
                                             .setSubjectId(deploymentId)
                                             .setReason("Exited with code 1")
                                             .setCreated(new Date());
    }

    private static long totalOf(Future<? extends Page<?>> page) throws Exception {
        return await(page).getTotalElements();
    }

    // A definition is created only in a project that exists, and the project delete job deletes the project's
    // definitions before the project, so one outlives its project when its create raced the job, as here
    private EntityDefinition strayDefinition(String applicationId) throws Exception {
        Project gone = await(asAdministrator(() -> projectService.createSync(project(applicationId, "Gone"))));
        EntityDefinition ret = await(asAdministrator(() -> entityDefinitionService.create(personDefinition(applicationId, gone.getId(), "PersonStray"))));
        await(projectRepository.deleteByIdSync(gone.getId(), organization.getId()));
        await(relationships.removeObject(AuthzStoreService.SYSTEM,
                                         AuthzGraphUtil.authzObject(organization.getId(), new Resource(ProjectService.RESOURCE_TYPE, gone.getId()))));
        return ret;
    }

    private Project project(String applicationId, String name) {
        Project ret = new Project();
        ret.setOrganizationId(organization.getId());
        ret.setApplicationId(applicationId);
        ret.setName(name);
        return ret;
    }

    private PasswordConfiguration password(String applicationId, String tenantId) {
        return new PasswordConfiguration().setOrganizationId(organization.getId())
                                          .setApplicationId(applicationId)
                                          .setTenantId(tenantId)
                                          .setEnabled(true);
    }

    private <C extends OwnedOidcConfiguration> C google(C configuration) {
        configuration.setOrganizationId(organization.getId());
        configuration.setName("Google")
                     .setProvider(OidcProviderType.GOOGLE)
                     .setClientId("app-delete-google-client")
                     .setEnabled(true);
        return configuration;
    }

    private EntityDefinition personDefinition(String applicationId, String projectId, String name) {
        return new EntityDefinition().setName(name)
                                     .setOrganizationId(organization.getId())
                                     .setApplicationId(applicationId)
                                     .setProjectId(projectId)
                                     .setDescription("Defines a Person")
                                     .setSchema(testDataService.createPersonSchema(MultiTenancyType.NONE, false));
    }

    private NamedQueriesDefinition countQuery(EntityDefinition definition) {
        FunctionDefinition countPeople = new FunctionDefinition().setName("countPeople");
        countPeople.setDecorators(List.of(new QueryDecorator().setStatements("SELECT COUNT(firstName) AS count FROM %s".formatted(definition.getName()))));

        NamedQueriesDefinition ret = new NamedQueriesDefinition();
        ret.setId(definition.getId());
        ret.setOrganizationId(definition.getOrganizationId());
        ret.setApplicationId(definition.getApplicationId());
        ret.setProjectId(definition.getProjectId());
        ret.setEntityDefinitionName(definition.getName());
        ret.setNamedQueries(List.of(countPeople));
        return ret;
    }

    private static MigrationRequest seedMigration(String projectId, String entityName) {
        return new MigrationRequest(projectId,
                                    List.of(new MigrationDefinition(1, "seed-people",
                                                                    "INSERT INTO %s (id, firstName, lastName) VALUES ('p-1', 'Jane', 'Doe') WITH REFRESH;".formatted(entityName))));
    }
}
