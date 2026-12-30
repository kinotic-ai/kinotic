package org.kinotic.test.tests.system;

import io.vertx.core.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.common.api.oidc.OidcProviderType;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.ee.repositories.UseBuildSpendRepository;
import org.kinotic.domain.api.ee.repositories.UseMessageCountRepository;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.MetaAdClick;
import org.kinotic.domain.api.model.MetaSignUpAttribution;
import org.kinotic.domain.api.model.OrganizationActivity;
import org.kinotic.domain.api.model.OrganizationActivitySnapshot;
import org.kinotic.domain.api.model.OrganizationSignUp;
import org.kinotic.domain.api.model.UtmTags;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.WatchEvent;
import org.kinotic.domain.api.model.WatchEventType;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.model.security.OrganizationOidcConfiguration;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultSystemParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.MetaSignUpAttributionRepository;
import org.kinotic.domain.api.repositories.OrganizationActivityRepository;
import org.kinotic.domain.api.repositories.OrganizationActivitySnapshotRepository;
import org.kinotic.domain.api.repositories.OrganizationSignUpRepository;
import org.kinotic.domain.api.repositories.WatchEventRepository;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.InviteService;
import org.kinotic.domain.api.services.security.OidcConfigurationService;
import org.kinotic.domain.api.services.security.PasswordConfigurationService;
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
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.JobMonitoringService;
import org.kinotic.management.api.services.OrganizationFeatureFlagService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.security.MemberService;
import org.kinotic.system.api.services.SystemOrganizationService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that a system user deleting an organization starts a job, owned by the system, that deletes everything
 * kept for it: its application with its project, as steps of the same run; its member and the invitation sent to
 * them; its sign-in providers; its feature flag; the message count and build spend the User Specific Experience kept;
 * its Meta sign-up attribution; its deployment history; and a job run made for it earlier. The customer insights are
 * kept under an id that names nothing, without what identifies a person. The run outlives the organization, deleting
 * an organization that no longer exists starts nothing, and a new organization of the same name gets a new id. A
 * member of the organization cannot delete it.
 */
@SpringBootTest
public class OrganizationDeleteTests extends KinoticTestBase {

    @Autowired
    private SystemOrganizationService systemOrganizations;

    @Autowired
    private OrganizationService organizations;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private MemberService members;

    @Autowired
    private InviteService invites;

    @Autowired
    private OidcConfigurationService oidcConfigurations;

    @Autowired
    private PasswordConfigurationService passwordConfigurations;

    @Autowired
    private OrganizationFeatureFlagService featureFlags;

    @Autowired
    private UseMessageCountRepository useMessageCounts;

    @Autowired
    private UseBuildSpendRepository useBuildSpends;

    @Autowired
    private OrganizationActivityRepository activities;

    @Autowired
    private OrganizationSignUpRepository signUps;

    @Autowired
    private OrganizationActivitySnapshotRepository snapshots;

    @Autowired
    private MetaSignUpAttributionRepository metaSignUpAttributions;

    @Autowired
    private WatchEventRepository watchEvents;

    @Autowired
    private JobMonitoringService jobMonitoring;

    @Autowired
    private JobService jobService;

    private Organization organization;
    private OrganizationParticipant administrator;
    private DefaultSystemParticipant systemUser;

    @BeforeEach
    public void createOrganization() throws Exception {
        organization = await(organizations.create(new Organization().setName("Organization delete " + suffix())
                                                                    .setDescription("Organization of one organization delete test")));
        administrator = new DefaultOrganizationParticipant("org-delete-admin-" + suffix(), organization.getId(),
                                                           Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER,
                                                                  "displayName", "Organization Admin"),
                                                           List.of("ADMIN"));
        systemUser = new DefaultSystemParticipant("org-delete-system-user-" + suffix(),
                                                  Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                  List.of());
    }

    private <T> Future<T> asAdministrator(Supplier<Future<T>> call) {
        return runAs(administrator, call);
    }

    @Test
    public void deletingAnOrganizationDeletesEverythingKeptForIt() throws Exception {
        String orgId = organization.getId();
        String applicationName = "Doomed " + suffix();
        Application application = await(asAdministrator(() -> applicationService.createApplicationIfNotExist(applicationName, "Deleted with its organization", TenantManagement.TENANT_ADMINISTRATORS)));
        String appId = application.getId();
        Project project = await(asAdministrator(() -> projectService.createSync(project(appId, "Main"))));

        PasswordConfiguration password = await(asAdministrator(() -> passwordConfigurations.save(new PasswordConfiguration().setOrganizationId(orgId)
                                                                                                                             .setEnabled(true))));
        OrganizationOidcConfiguration provider = await(asAdministrator(() -> oidcConfigurations.save(google(new OrganizationOidcConfiguration()), null)));
        FeatureFlag flag = await(asAdministrator(() -> featureFlags.save(new FeatureFlag().setName("billing.newPlans").setEnabled(true))));

        String email = "member-" + suffix() + "@example.test";
        String memberId = await(asAdministrator(() -> members.addOrganizationUser(email, "Pat Member", true))).getId();
        assertNotNull(await(invites.findPendingInvite(email, orgId, null)));
        await(useMessageCounts.countMessage(orgId, memberId, LocalDate.now(), 10));
        // the count is a search, which sees the scripted update once the index refreshes
        eventually(() -> await(useMessageCounts.count(orgId)), found -> found == 1L);
        await(useBuildSpends.addSpend(orgId, "2026-W51", 1_500_000L));
        assertEquals(1_500_000L, await(useBuildSpends.findSpend(orgId, "2026-W51")));
        // the campaign finds the insights again once the delete has moved them to an id of their own
        String campaign = "launch" + suffix();
        await(signUps.saveSync(new OrganizationSignUp().setId(orgId)
                                                       .setCreated(new Date())
                                                       .setCountry("US")
                                                       .setUtmTags(new UtmTags().setCampaign(campaign))
                                                       .setMetaAdClick(metaAdClick())));
        await(activities.saveSync(new OrganizationActivity().setId(orgId)
                                                            .setOrganizationName(organization.getName())
                                                            .setCreated(new Date())
                                                            .setFounderEmail("founder-" + suffix() + "@example.test")
                                                            .setFounderName("Doomed Founder")
                                                            .setCountry("US")
                                                            .setUtmTags(new UtmTags().setCampaign(campaign))
                                                            .setMetaAdClick(metaAdClick())
                                                            .setApplicationCount(1)
                                                            .setActive(true)
                                                            .setRolledUp(new Date())));
        Date day = Date.from(Instant.parse("2026-12-01T00:00:00Z"));
        await(snapshots.record(new OrganizationActivitySnapshot().setId(orgId + ":2026-12-01")
                                                                 .setOrganizationId(orgId)
                                                                 .setDay(day)
                                                                 .setActive(true)
                                                                 .setApplicationCount(1)));
        eventually(() -> await(snapshots.findSince(orgId, new Date(0), Pageable.ofSize(10))).getContent(), found -> found.size() == 1);
        await(metaSignUpAttributions.saveSync(new MetaSignUpAttribution().setId(orgId)
                                                                         .setFbp("fb.1.1700000000000.123")
                                                                         .setClientIp("203.0.113.7")
                                                                         .setCreated(new Date())));
        String deploymentId = "deployment-" + suffix();
        await(watchEvents.record(UUID.randomUUID().toString(),
                                 new WatchEvent(new Date(), WatchedType.PROJECT_DEPLOYMENT, deploymentId, null, orgId, null,
                                                WatchEventType.OBSERVED_REPORTED, "delete test", "test-node", null,
                                                "deployed", null)));
        eventually(() -> await(watchEvents.findHistoryOfAll(WatchedType.PROJECT_DEPLOYMENT, orgId,
                                                            List.of(WatchEventType.OBSERVED_REPORTED), Pageable.ofSize(10))).getContent(),
                   found -> found.size() == 1);

        await(jobService.run(JobDefinition.create("Earlier work").name("earlier-work-" + suffix())
                                          .task(Tasks.fromCallable("Do nothing", () -> null)),
                             JobOwner.ofOrganization(orgId, null))
                        .completion());

        JobRun run = await(runAs(systemUser, () -> systemOrganizations.startOrganizationDelete(orgId)));
        assertEquals("organization-delete-" + orgId, run.getName());
        assertNull(run.getOrganizationId());
        // a watch attaches to the run while it executes, replays its events from the start and ends with it; the
        // task records are read from the replay because a search sees them only once the index refreshes
        List<JobRunEvent> events = jobService.watchRun(run.getId()).collectList().block(Duration.ofMinutes(3));
        assertFalse(events.isEmpty(), "the run ended before the watch attached");
        List<String> tasks = events.stream()
                                   .filter(TasksDiscoveredEvent.class::isInstance)
                                   .flatMap(event -> ((TasksDiscoveredEvent) event).tasks().stream())
                                   .map(TaskRecord::getDescription)
                                   .toList();
        assertTrue(tasks.contains("Delete application " + applicationName), tasks.toString());
        assertTrue(tasks.contains("Delete project Main"), tasks.toString());

        assertNull(await(organizations.findById(orgId)));
        assertNull(await(applicationRepository.findById(appId, orgId)));
        assertNull(await(projectRepository.findById(project.getId(), orgId)));
        assertEquals(0L, totalOf(asAdministrator(() -> members.findMembers(Pageable.ofSize(1)))));
        assertNull(await(invites.findPendingInvite(email, orgId, null)));
        assertNull(await(passwordConfigurations.findById(password.getId(), orgId)));
        assertNull(await(oidcConfigurations.findOwnedById(provider.getId(), orgId)));
        assertTrue(await(asAdministrator(() -> featureFlags.findAll(Pageable.ofSize(10)))).getContent()
                           .stream().noneMatch(found -> found.getId().equals(flag.getId())));
        assertEquals(0L, await(useMessageCounts.count(orgId)));
        assertEquals(0L, await(useBuildSpends.findSpend(orgId, "2026-W51")));
        assertNull(await(metaSignUpAttributions.findById(orgId)));
        eventually(() -> await(watchEvents.findHistoryOfAll(WatchedType.PROJECT_DEPLOYMENT, orgId,
                                                            List.of(WatchEventType.OBSERVED_REPORTED), Pageable.ofSize(10))).getContent(),
                   List::isEmpty);

        // the customer insights keep the organization's activity, sign-up and snapshots under an id that names
        // nothing, without what identifies a person
        assertNull(await(activities.findById(orgId)));
        assertNull(await(signUps.findById(orgId)));
        assertTrue(await(snapshots.findSince(orgId, new Date(0), Pageable.ofSize(10))).getContent().isEmpty());
        List<OrganizationActivity> kept = await(activities.search(campaign, null, null, Pageable.ofSize(10))).getContent();
        assertEquals(1, kept.size());
        OrganizationActivity activity = kept.getFirst();
        String anonymousId = activity.getId();
        assertTrue(anonymousId.startsWith("deleted-"), anonymousId);
        assertNotNull(activity.getDeleted());
        assertNull(activity.getOrganizationName());
        assertNull(activity.getFounderEmail());
        assertNull(activity.getFounderName());
        assertNull(activity.getMetaAdClick().getClickId());
        assertEquals("120200000000001", activity.getMetaAdClick().getCampaignId());
        assertEquals("US", activity.getCountry());
        assertEquals(1L, activity.getApplicationCount());
        assertFalse(activity.isActive());
        OrganizationSignUp signUp = await(signUps.findById(anonymousId));
        assertNotNull(signUp);
        assertNull(signUp.getMetaAdClick().getClickId());
        assertEquals("120200000000001", signUp.getMetaAdClick().getCampaignId());
        assertEquals("US", signUp.getCountry());
        OrganizationActivitySnapshot snapshot = eventually(() -> await(snapshots.findSince(anonymousId, new Date(0), Pageable.ofSize(10))).getContent(),
                                                           found -> found.size() == 1).getFirst();
        assertEquals(anonymousId + ":2026-12-01", snapshot.getId());
        assertEquals(day, snapshot.getDay());

        // the run made earlier goes with the organization, and the delete's run outlives it as the system's
        assertTrue(await(asAdministrator(() -> jobMonitoring.findJobRuns(new JobRunFilter().setOrganizationId(orgId), Pageable.ofSize(10))))
                           .getContent().isEmpty());
        JobRun deleteRun = await(runAs(systemUser, () -> jobMonitoring.findJobRun(run.getId())));
        assertEquals(ExecutionStatus.COMPLETED, deleteRun.getStatus());
        assertNull(await(runAs(systemUser, () -> systemOrganizations.startOrganizationDelete(orgId))));

        // the name is free for a new organization, which gets an id of its own
        Organization recreated = await(organizations.create(new Organization().setName(organization.getName())));
        assertNotEquals(orgId, recreated.getId());
        JobRun cleanup = await(runAs(systemUser, () -> systemOrganizations.startOrganizationDelete(recreated.getId())));
        jobService.watchRun(cleanup.getId()).blockLast(Duration.ofMinutes(3));
    }

    @Test
    public void aMemberCannotDeleteTheirOrganization() throws Exception {
        ExecutionException refused = assertThrows(ExecutionException.class,
                                                  () -> await(asAdministrator(() -> systemOrganizations.startOrganizationDelete(organization.getId()))));
        assertInstanceOf(AuthorizationException.class, refused.getCause());
        assertNotNull(await(organizations.findById(organization.getId())));
        JobRun cleanup = await(runAs(systemUser, () -> systemOrganizations.startOrganizationDelete(organization.getId())));
        jobService.watchRun(cleanup.getId()).blockLast(Duration.ofMinutes(3));
    }

    // what the read returns once it is ready, tried for as long as a refresh of a data stream or of the job run
    // index may take
    private static <T> T eventually(Callable<T> read, Predicate<T> ready) throws Exception {
        long deadline = System.currentTimeMillis() + Duration.ofSeconds(20).toMillis();
        T ret = null;
        while (ret == null && System.currentTimeMillis() < deadline) {
            T found = read.call();
            if (ready.test(found)) {
                ret = found;
            } else {
                Thread.sleep(250);
            }
        }
        assertNotNull(ret, "Nothing ready was read in time");
        return ret;
    }

    private static MetaAdClick metaAdClick() {
        return new MetaAdClick().setClickId("IwAR-" + suffix())
                                .setCampaignId("120200000000001")
                                .setAdId("120200000000003");
    }

    private static long totalOf(Future<? extends Page<?>> page) throws Exception {
        return await(page).getTotalElements();
    }

    private Project project(String applicationId, String name) {
        Project ret = new Project();
        ret.setOrganizationId(organization.getId());
        ret.setApplicationId(applicationId);
        ret.setName(name);
        return ret;
    }

    private OrganizationOidcConfiguration google(OrganizationOidcConfiguration configuration) {
        configuration.setOrganizationId(organization.getId());
        configuration.setName("Google")
                     .setProvider(OidcProviderType.GOOGLE)
                     .setClientId("org-delete-google-client")
                     .setEnabled(true);
        return configuration;
    }
}
