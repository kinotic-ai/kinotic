package org.kinotic.test.tests.system;

import io.vertx.core.Future;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.ee.services.use.UseReviewService;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.DeviceType;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.MetaAdClick;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.OrganizationSignUp;
import org.kinotic.domain.api.model.TenantManagement;
import org.kinotic.domain.api.model.UtmTags;
import org.kinotic.domain.api.model.security.DelegateType;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultSystemParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.domain.api.model.use.UseTurnRecord;
import org.kinotic.domain.api.repositories.OrganizationSignUpRepository;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.TaskRecord;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.grind.api.repositories.TaskRecordRepository;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.telemetry.TelemetryTenant;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.OrganizationFeatureFlagService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.system.api.model.CampaignFunnel;
import org.kinotic.system.api.model.MetaAd;
import org.kinotic.system.api.model.OrganizationActivity;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.system.api.model.ActivityFunnelStepType;
import org.kinotic.system.api.model.OrganizationActivitySnapshot;
import org.kinotic.system.api.model.OrganizationActivitySummary;
import org.kinotic.system.api.model.OrganizationActivityTrendPoint;
import org.kinotic.system.api.model.DailySignUpCount;
import org.kinotic.system.api.services.OrganizationActivityService;
import org.kinotic.system.api.services.SystemJobService;
import org.kinotic.system.internal.api.repositories.MetaAdRepository;
import org.kinotic.system.internal.api.repositories.OrganizationActivityRepository;
import org.kinotic.system.internal.api.repositories.OrganizationActivitySnapshotRepository;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.kinotic.KinoticTestComposeBoostrap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The daily {@code organization-activity-rollup} system job as the system console's Customer Insights page reads it:
 * every organization's activity is recorded while the system's {@code kinotic.cloud} flag is on, and nothing is
 * recorded while it is off.
 */
@SpringBootTest
public class OrganizationActivityRollupTests extends KinoticTestBase {

    private static final String ROLLUP = "organization-activity-rollup";
    private static final String REVIEW_INDEX = "kinotic_use_conversation_review";

    @Autowired
    private SystemJobService systemJobs;

    @Autowired
    private JobRunRepository jobRuns;

    @Autowired
    private OrganizationService organizations;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private OrganizationFeatureFlagService organizationFeatureFlags;

    @Autowired
    private OrganizationActivityService organizationActivities;

    @Autowired
    private OrganizationActivityRepository activityRepository;

    @Autowired
    private MetaAdRepository metaAds;

    @Autowired
    private CrudServiceTemplate crudServiceTemplate;

    @Autowired
    private TaskRecordRepository taskRecords;

    @Autowired
    private OrganizationSignUpRepository signUps;

    @Autowired
    private ParticipantIdentityService identities;

    @Autowired
    private UseReviewService reviews;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ProjectDeploymentRepository projectDeployments;

    private final List<String> started = new ArrayList<>();

    private Organization organization;

    private OrganizationParticipant administrator;

    private Application application;

    @BeforeEach
    public void createOrganizationWithAnApplication() throws Exception {
        organization = await(organizations.create(new Organization().setName("Activity " + suffix())
                                                                    .setDescription("Organization of one activity rollup test")));
        administrator = new DefaultOrganizationParticipant("activity-admin-" + suffix(), organization.getId(),
                                                                                   Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                                                          ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                                                   List.of("ADMIN"));
        application = await(runAs(administrator, () -> applicationService.createApplicationIfNotExist("Activity " + suffix(), "Is counted", TenantManagement.TENANT_ADMINISTRATORS)));
        // the rollup searches the applications, so the fixture's application must be visible to it
        await(runAs(administrator, () -> applicationService.syncIndex()));
    }

    @AfterEach
    public void turnKinoticCloudOffAndRemoveTheActivity() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.deleteById(FeatureFlag.idOf(DomainUtil.SYSTEM_ID, null, null, FeatureFlag.KINOTIC_CLOUD))));
        await(activityRepository.deleteByIdSync(organization.getId()));
        await(crudServiceTemplate.deleteByQuerySync(OrganizationActivitySnapshotRepository.DATA_STREAM,
                                                    b -> b.query(crudServiceTemplate.termFilter("organizationId", organization.getId()))));
        await(crudServiceTemplate.deleteByQuerySync(REVIEW_INDEX,
                                                    b -> b.query(crudServiceTemplate.termFilter("organizationId", organization.getId()))));
        for (String id : started) {
            for (TaskRecord record : await(jobRuns.findTasks(id))) {
                await(taskRecords.deleteByIdSync(record.getId()));
            }
            await(jobRuns.deleteByIdSync(id));
        }
        started.clear();
    }

    @Test
    public void everyOrganizationsActivityIsRecordedWhileKinoticCloudIsOn() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));

        runRollup();

        OrganizationActivity activity = await(activityRepository.findById(organization.getId()));
        assertNotNull(activity, "the organization's activity is recorded");
        assertEquals(organization.getName(), activity.getOrganizationName());
        assertEquals(1, activity.getApplicationCount());
        assertEquals(0, activity.getLlmConnectionCount());
        assertNull(activity.getLlmFirstConnected());
        assertNotNull(activity.getRolledUp());
        assertNotNull(application.getCreated(), "creating the application records when");
        assertEquals(application.getCreated(), activity.getFirstApplicationCreated(), "the first application is dated by its creation");
        assertNull(activity.getFirstProjectCreated(), "the organization has no project");
        assertFalse(activity.isActive(), "nobody in the organization made a call");
        assertEquals(0, activity.getMemberCallsLast7Days());

        List<OrganizationActivitySnapshot> history = await(organizationActivities.findHistory(organization.getId(), new Date(0)));
        assertEquals(1, history.size(), "the rollup records one snapshot of the day");
        assertEquals(1, history.getFirst().getApplicationCount());
        assertTrue(reached(ActivityFunnelStepType.WITH_APPLICATION), "the organization is listed among those with an application");
        assertFalse(reached(ActivityFunnelStepType.WITH_PROJECT), "it is not listed among those with a project");
        assertFalse(reached(ActivityFunnelStepType.ACTIVE_LAST_7_DAYS), "it is not listed among the active ones");
        assertFalse(reached(ActivityFunnelStepType.BUILT_WITH_KIN), "Kin took no turn building for it");
        OrganizationActivitySummary summary = await(organizationActivities.findSummary(null, "UTC"));
        assertTrue(summary.isEnabled());
        assertTrue(summary.getFunnel().getWithApplicationCount() >= 1);
        assertNotNull(summary.getRolledUp());
    }

    @Test
    public void anOrganizationsFirstProjectIsDatedAndListsItAmongThoseWithAProject() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));
        Project project = new Project();
        project.setOrganizationId(organization.getId());
        project.setApplicationId(application.getId());
        project.setName("Main");
        Project created = await(runAs(administrator, () -> projectService.createSync(project)));

        runRollup();

        OrganizationActivity activity = await(activityRepository.findById(organization.getId()));
        assertEquals(1, activity.getProjectCount());
        assertNotNull(created.getCreated(), "creating the project records when");
        assertEquals(created.getCreated(), activity.getFirstProjectCreated(), "the first project is dated by its creation");
        assertTrue(reached(ActivityFunnelStepType.WITH_PROJECT), "the organization is listed among those with a project");
        assertTrue(await(organizationActivities.findSummary(null, "UTC")).getFunnel().getWithProjectCount() >= 1);
    }

    @Test
    public void onlyADeploymentPastTheStarterTemplateIsTheOrganizationsFirst() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));
        String projectId = application.getId() + "-main";
        // a deployment of the starter template alone has no firstDeployed
        await(projectDeployments.saveSync(new ProjectDeployment().setId(projectId)
                                                                 .setOrganizationId(organization.getId())
                                                                 .setApplicationId(application.getId()),
                                          organization.getId()));
        try {
            runRollup();
            assertNull(await(activityRepository.findById(organization.getId())).getFirstDeployed());

            Date firstDeployed = Date.from(Instant.now().truncatedTo(ChronoUnit.MILLIS));
            await(projectDeployments.recordFirstDeployed(projectId, organization.getId(), firstDeployed));
            runRollup();
            assertEquals(firstDeployed, await(activityRepository.findById(organization.getId())).getFirstDeployed());
        } finally {
            await(projectDeployments.deleteByIdSync(projectId, organization.getId()));
        }
    }

    @Test
    public void theTurnsKinTookBuildingAreCountedOnTheActivity() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));
        UseConversation conversation = new UseConversation().setId("built-" + suffix())
                                                            .setOrganizationId(organization.getId())
                                                            .setApplicationId("built")
                                                            .setOwnerId("builder")
                                                            .setTitle("Build it");
        Instant now = Instant.now();
        // recorded in the order they ran: one before the rollup's 30 days, one within them and one within its 7 days.
        // The one within the 30 days carries a flag that describes it and is no problem
        await(reviews.recordTurn(conversation, turn(now.minus(Duration.ofDays(40)), 1_000).setFlags(List.of(UseTurnFlagType.FAILED)), List.of()));
        await(reviews.recordTurn(conversation, turn(now.minus(Duration.ofDays(10)), 200)
                .setFlags(List.of(UseTurnFlagType.REPEATED_CALL)), List.of()));
        await(reviews.recordTurn(conversation, turn(now.minus(Duration.ofHours(1)), 30).setFlags(List.of(UseTurnFlagType.TOOL_FAILED)), List.of()));
        await(crudServiceTemplate.syncIndex(REVIEW_INDEX));

        runRollup();

        OrganizationActivity activity = await(activityRepository.findById(organization.getId()));
        assertEquals(1, activity.getBuilderTurnsLast7Days());
        assertEquals(1, activity.getFlaggedBuilderTurnsLast7Days());
        assertEquals(30, activity.getBuilderTokensLast7Days());
        assertEquals(2, activity.getBuilderTurnsLast30Days());
        assertEquals(1, activity.getFlaggedBuilderTurnsLast30Days());
        assertEquals(230, activity.getBuilderTokensLast30Days());
        assertEquals(Date.from(now.minus(Duration.ofDays(10))), activity.getFirstBuiltWithKin(),
                     "the earliest turn of the 30 days dates the organization's first build");
        assertTrue(await(organizationActivities.findSummary(null, "UTC")).getFunnel().getBuiltWithKinCount() >= 1);
        assertTrue(reached(ActivityFunnelStepType.BUILT_WITH_KIN), "the organization is listed among those that built with Kin");
        assertFalse(reached(ActivityFunnelStepType.LLM_CONNECTED), "none of its users connected an LLM assistant");
        List<OrganizationActivitySnapshot> history = await(organizationActivities.findHistory(organization.getId(), new Date(0)));
        assertEquals(1, history.size());
        assertEquals(1, history.getFirst().getBuilderTurnsLast7Days(), "the day's snapshot carries the week's builder turns");
        assertEquals(1, history.getFirst().getFlaggedBuilderTurnsLast7Days());
        assertTrue(activity.isActive(), "Kin built for it in the last 7 days");
        assertTrue(reached(ActivityFunnelStepType.ACTIVE_LAST_7_DAYS));

        await(activityRepository.saveSync(activity.setCreated(Date.from(now.minus(Duration.ofDays(20))))));
        LocalDate built = now.minus(Duration.ofDays(10)).atOffset(ZoneOffset.UTC).toLocalDate();
        assertEquals(1, trendOn(built).getActiveCount(), "the organization is active on the day Kin built for it");
        OrganizationActivityTrendPoint dayAfter = trendOn(built.plusDays(1));
        assertEquals(0, dayAfter.getActiveCount(), "it is not active on the days after");
        assertTrue(dayAfter.getOrganizationCount() >= 1, "it still counts among the organizations of those days");
    }

    @Test
    public void onlyTheCallsOfAConnectedLlmMakeAnOrganizationActive() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        // the calls are all made today, and lately: Mimir answers samples older than hours only from the blocks it stored
        Instant midnight = today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant minutesAgo = Instant.now().minus(Duration.ofMinutes(5));
        Instant first = minutesAgo.isAfter(midnight) ? minutesAgo : midnight.plusSeconds(1);
        // Mimir is asked as of a whole second, so a sample of the current second could come after it
        Instant last = Instant.now().minusSeconds(2);
        pushCalls(ParticipantConstants.PARTICIPANT_TYPE_USER, null, Map.of(first, 0, last, 5));

        runRollup();

        OrganizationActivity activity = await(activityRepository.findById(organization.getId()));
        assertTrue(activity.getMemberCallsLast7Days() > 0, "its members used the console");
        assertFalse(activity.isActive(), "using the console builds nothing");
        long activeToday = activeOn(today);

        pushCalls(ParticipantConstants.PARTICIPANT_TYPE_DELEGATE, DelegateType.MCP_CLIENT, Map.of(first, 0, last, 5));
        runRollup();

        assertTrue(await(activityRepository.findById(organization.getId())).isActive(), "its LLM called tools in the last 7 days");
        assertEquals(activeToday + 1, activeOn(today), "its LLM called tools today");
    }

    // the number of organizations active on the day, which is none on a day before the first build
    private long activeOn(LocalDate day) throws Exception {
        OrganizationActivityTrendPoint point = trendOn(day);
        return point != null ? point.getActiveCount() : 0;
    }

    private OrganizationActivityTrendPoint trendOn(LocalDate day) throws Exception {
        Date start = Date.from(day.atStartOfDay(ZoneOffset.UTC).toInstant());
        return await(organizationActivities.findActiveTrend(Date.from(Instant.now().minus(Duration.ofDays(30))))).stream()
                .filter(point -> point.getDay().equals(start))
                .findFirst()
                .orElse(null);
    }

    // Writes the running total of the calls the organization's participants of a type made, at each time, as the span
    // metric Tempo writes for the servers' invocation spans
    private void pushCalls(String participantType, DelegateType delegateType, Map<Instant, Integer> totals) throws Exception {
        JsonArray attributes = new JsonArray().add(attribute("span_kind", "SPAN_KIND_SERVER"))
                                              .add(attribute("kinotic_organization_id", organization.getId()))
                                              .add(attribute("kinotic_participant_scope", "organization"))
                                              .add(attribute("kinotic_participant_type", participantType));
        if (delegateType != null) {
            attributes.add(attribute("kinotic_delegate_type", delegateType.name()));
        }
        JsonArray points = new JsonArray();
        totals.entrySet().stream().sorted(Map.Entry.comparingByKey())
              .forEach(total -> points.add(new JsonObject().put("attributes", attributes)
                                                           .put("timeUnixNano", total.getKey().toEpochMilli() + "000000")
                                                           .put("asDouble", total.getValue())));
        // Mimir adds the _total suffix to a monotonic sum
        JsonObject metric = new JsonObject().put("name", "traces_spanmetrics_calls")
                                            .put("sum", new JsonObject().put("aggregationTemporality", 2)
                                                                        .put("isMonotonic", true)
                                                                        .put("dataPoints", points));
        JsonObject body = new JsonObject().put("resourceMetrics", new JsonArray().add(new JsonObject().put(
                "scopeMetrics", new JsonArray().add(new JsonObject().put("metrics", new JsonArray().add(metric))))));
        HttpRequest request = HttpRequest.newBuilder(URI.create(KinoticTestComposeBoostrap.getMimirUrl() + "/otlp/v1/metrics"))
                                         .header("Content-Type", "application/json")
                                         .header("X-Scope-OrgID", TelemetryTenant.SYSTEM)
                                         .POST(HttpRequest.BodyPublishers.ofString(body.encode()))
                                         .build();
        try (HttpClient http = HttpClient.newHttpClient()) {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode(), response.body());
        }
    }

    private static JsonObject attribute(String key, String value) {
        return new JsonObject().put("key", key).put("value", new JsonObject().put("stringValue", value));
    }

    @Test
    public void onlyABuilderWithALaterSessionIsCountedAsReturning() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));
        Instant first = Instant.now().minus(Duration.ofDays(40));
        // this builder pauses for a few hours and goes on in another conversation, all in one session
        UseConversation oneSession = builderConversation("once");
        await(reviews.recordTurn(oneSession, turn(first, 1), List.of()));
        await(reviews.recordTurn(builderConversation("once"), turn(first.plus(Duration.ofHours(7)), 1), List.of()));
        await(reviews.recordTurn(oneSession, turn(first.plus(Duration.ofHours(14)), 1), List.of()));
        await(crudServiceTemplate.syncIndex(REVIEW_INDEX));

        runRollup();

        OrganizationActivity activity = await(activityRepository.findById(organization.getId()));
        assertEquals(1, activity.getBuilderCount());
        assertEquals(0, activity.getReturningBuilderCount(), "breaks shorter than eight hours are part of the session");
        assertFalse(reached(ActivityFunnelStepType.RETURNED_TO_BUILD));

        // this one comes back the next day, to build in another conversation
        await(reviews.recordTurn(builderConversation("back"), turn(first, 1), List.of()));
        await(reviews.recordTurn(builderConversation("back"), turn(first.plus(Duration.ofHours(20)), 1), List.of()));
        await(crudServiceTemplate.syncIndex(REVIEW_INDEX));

        runRollup();

        activity = await(activityRepository.findById(organization.getId()));
        assertEquals(2, activity.getBuilderCount(), "a builder is counted once however many conversations they hold");
        assertEquals(1, activity.getReturningBuilderCount());
        assertTrue(reached(ActivityFunnelStepType.RETURNED_TO_BUILD), "the organization is listed among those with a returning builder");
        // a sign-up after every other organization's makes this the period's only organization
        Date signedUp = Date.from(Instant.now().plus(Duration.ofDays(3650)));
        await(activityRepository.saveSync(activity.setCreated(signedUp)));
        OrganizationActivitySummary summary = await(organizationActivities.findSummary(signedUp, "UTC"));
        assertEquals(2, summary.getBuilderCount());
        assertEquals(1, summary.getReturningBuilderCount());

        // the conversations are deleted
        await(crudServiceTemplate.deleteByQuerySync(REVIEW_INDEX,
                                                    b -> b.query(crudServiceTemplate.termFilter("organizationId", organization.getId()))));
        runRollup();

        activity = await(activityRepository.findById(organization.getId()));
        assertEquals(2, activity.getBuilderCount());
        assertEquals(1, activity.getReturningBuilderCount(), "a recorded return outlives its conversations");
    }

    @Test
    public void aConversationIsAbandonedWhenItsOneMessageGotNoCommitAndItsUserStayedAway() throws Exception {
        Instant yesterday = Instant.now().minus(Duration.ofDays(1));
        UseConversation left = builderConversation("left");
        await(reviews.recordTurn(left, turn(yesterday, 1).setCommits(0), List.of()));
        // a turn from before commits were counted has no count
        UseConversation leftEarlier = builderConversation("left-earlier");
        await(reviews.recordTurn(leftEarlier, turn(yesterday.minus(Duration.ofDays(1)), 1), List.of()));

        await(reviews.recordTurn(builderConversation("built"), turn(yesterday, 1).setCommits(2), List.of()));
        await(reviews.recordTurn(builderConversation("still-here"), turn(Instant.now().minus(Duration.ofHours(1)), 1).setCommits(0), List.of()));
        UseConversation answered = builderConversation("answered");
        await(reviews.recordTurn(answered, turn(yesterday, 1).setCommits(0), List.of()));
        await(reviews.recordTurn(answered, turn(yesterday.plusSeconds(60), 1).setCommits(0).setMessageIndex(2), List.of()));
        await(crudServiceTemplate.syncIndex(REVIEW_INDEX));

        assertEquals(List.of(left.getId(), leftEarlier.getId()),
                     await(reviews.findAbandonedReviews(organization.getId(), Pageable.create(0, 100, null)))
                             .getContent().stream().map(UseConversationReview::getId).toList());
    }

    private UseConversation builderConversation(String ownerId) {
        return new UseConversation().setId("built-" + suffix())
                                    .setOrganizationId(organization.getId())
                                    .setApplicationId("built")
                                    .setOwnerId(ownerId)
                                    .setTitle("Build it");
    }

    // whether the list of the organizations that reached the step names the fixture's organization
    private boolean reached(ActivityFunnelStepType step) throws Exception {
        return await(organizationActivities.search(organization.getName(), null, step, Pageable.create(0, 100, null)))
                .getContent().stream().anyMatch(activity -> activity.getId().equals(organization.getId()));
    }

    private static UseTurnRecord turn(Instant started, long outputTokens) {
        return new UseTurnRecord().setStarted(Date.from(started))
                                  .setEnded(Date.from(started.plusSeconds(30)))
                                  .setOutputTokens(outputTokens);
    }

    @Test
    public void theFounderAndTheirSignUpAreCopiedOntoTheActivity() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));
        OrganizationParticipantIdentity founder = new OrganizationParticipantIdentity();
        founder.setOrganizationId(organization.getId());
        founder.setEmail("founder-" + suffix() + "@example.com");
        founder.setDisplayName("Activity Founder");
        founder = await(identities.createUser(founder, null));
        organization = await(organizations.save(organization.setCreatedBy(founder.getId())));
        await(signUps.saveSync(new OrganizationSignUp().setId(organization.getId())
                                                       .setCreated(new Date())
                                                       .setCountry("US")
                                                       .setRegion("CO")
                                                       .setDeviceType(DeviceType.MOBILE)
                                                       .setUtmTags(new UtmTags().setSource("meta")
                                                                                .setCampaign("launch-" + suffix())
                                                                                .setContent("video-a"))
                                                       .setMetaAdClick(new MetaAdClick().setCampaignId("120200000000001")
                                                                                        .setAdId("120200000000003"))));
        try {
            runRollup();

            OrganizationActivity activity = await(activityRepository.findById(organization.getId()));
            assertEquals(founder.getEmail(), activity.getFounderEmail());
            assertEquals("Activity Founder", activity.getFounderName());
            assertEquals("US", activity.getCountry());
            assertEquals(DeviceType.MOBILE, activity.getDeviceType());
            assertEquals("video-a", activity.getUtmTags().getContent());

            CampaignFunnel campaign = await(organizationActivities.findSummary(null, "UTC")).getFunnelByCampaign().stream()
                                                                                      .filter(ad -> activity.getUtmTags().getCampaign().equals(ad.getCampaign()))
                                                                                      .findFirst()
                                                                                      .orElseThrow();
            assertEquals("meta", campaign.getSource());
            assertEquals("120200000000003", campaign.getMetaAdId());
            assertEquals("120200000000001", activity.getMetaAdClick().getCampaignId());
            assertEquals(1, campaign.getFunnel().getOrganizationCount());
        } finally {
            await(signUps.deleteByIdSync(organization.getId()));
            await(identities.deleteById(founder.getId()));
        }
    }

    @Test
    public void anAdMetaNamedIsListedByItsNameWithTheOrganizationsThatDeployed() throws Exception {
        String adId = String.valueOf(System.nanoTime());
        await(metaAds.saveSync(new MetaAd().setId(adId).setName("Ad A").setAdSetName("Wide").setCampaignId("77").setCampaignName("Developers")));
        try {
            await(activityRepository.saveSync(new OrganizationActivity().setId(organization.getId())
                                                                        .setUtmTags(new UtmTags().setSource("facebook"))
                                                                        .setMetaAdClick(new MetaAdClick().setAdId(adId))
                                                                        .setFirstDeployed(new Date())));

            CampaignFunnel ad = await(organizationActivities.findSummary(null, "UTC")).getFunnelByCampaign().stream()
                                                                                      .filter(campaign -> adId.equals(campaign.getMetaAdId()))
                                                                                      .findFirst()
                                                                                      .orElseThrow();
            assertEquals("facebook", ad.getSource());
            assertEquals("Developers", ad.getCampaign());
            assertEquals("Ad A", ad.getContent());
            assertEquals("77", ad.getMetaCampaignId());
            assertEquals(1, ad.getFunnel().getDeployedCount());
        } finally {
            await(metaAds.deleteByIdSync(adId));
        }
    }

    @Test
    public void nothingIsRecordedWhileKinoticCloudIsOff() throws Exception {
        runRollup();

        assertNull(await(activityRepository.findById(organization.getId())), "no activity is recorded while the flag is off");
        assertTrue(await(organizationActivities.findHistory(organization.getId(), new Date(0))).isEmpty());
        assertFalse(await(organizationActivities.findSummary(null, "UTC")).isEnabled());
    }

    @Test
    public void theActivityIsFilteredByWhenTheOrganizationSignedUp() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));

        runRollup();

        Date beforeSignUp = Date.from(organization.getCreated().toInstant().minus(Duration.ofMinutes(1)));
        Date afterSignUp = Date.from(Instant.now().plus(Duration.ofDays(1)));
        Pageable pageable = Pageable.create(0, 100, null);

        assertTrue(await(organizationActivities.findAll(beforeSignUp, null, pageable)).getContent().stream()
                                                                                 .anyMatch(a -> a.getId().equals(organization.getId())),
                   "a period that starts before the sign-up includes the organization");
        assertTrue(await(organizationActivities.findAll(afterSignUp, null, pageable)).getContent().isEmpty(),
                   "a period that starts after every sign-up includes no organization");
        assertTrue(await(organizationActivities.search(organization.getName(), beforeSignUp, null, pageable)).getContent().stream()
                                                                                                         .anyMatch(a -> a.getId().equals(organization.getId())));
        assertEquals(0, await(organizationActivities.findSummary(afterSignUp, "UTC")).getFunnel().getOrganizationCount());
        assertTrue(await(organizationActivities.findSummary(beforeSignUp, "UTC")).getFunnel().getOrganizationCount() >= 1);
    }

    @Test
    public void theSummaryTotalsTheEntityDefinitionsOfThePeriodsOrganizations() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));

        runRollup();

        // a sign-up after every other organization's makes this the period's only organization
        Date signedUp = Date.from(Instant.now().plus(Duration.ofDays(3650)));
        OrganizationActivity activity = await(activityRepository.findById(organization.getId()));
        await(activityRepository.saveSync(activity.setCreated(signedUp).setEntityDefinitionCount(3)));

        OrganizationActivitySummary summary = await(organizationActivities.findSummary(Date.from(signedUp.toInstant().minus(Duration.ofMinutes(1))), "UTC"));
        assertEquals(1, summary.getFunnel().getOrganizationCount());
        assertEquals(3, summary.getEntityDefinitionCount());
    }

    @Test
    public void theSignUpsAreCountedOnEachDayOfThePeriod() throws Exception {
        await(asSystem(() -> organizationFeatureFlags.save(new FeatureFlag().setName(FeatureFlag.KINOTIC_CLOUD).setEnabled(true))));

        runRollup();

        // at any instant one of UTC+14 and UTC-11 is on another date than UTC, so counting in UTC fails the test
        Instant signedUpAt = organization.getCreated().toInstant();
        String timeZone = signedUpAt.atZone(ZoneId.of("Pacific/Kiritimati")).toLocalDate().equals(signedUpAt.atZone(ZoneOffset.UTC).toLocalDate())
                ? "Pacific/Pago_Pago" : "Pacific/Kiritimati";
        ZoneId zone = ZoneId.of(timeZone);
        LocalDate signUpDay = organization.getCreated().toInstant().atZone(zone).toLocalDate();
        Date since = Date.from(signUpDay.minusDays(2).atStartOfDay(zone).toInstant());
        // today is read before and after the call, so a run that crosses midnight in the zone accepts either day
        LocalDate todayBefore = LocalDate.now(zone);
        List<DailySignUpCount> days = await(organizationActivities.findSummary(since, timeZone)).getSignUpsByDay();
        LocalDate todayAfter = LocalDate.now(zone);

        long daysBefore = ChronoUnit.DAYS.between(signUpDay.minusDays(2), todayBefore) + 1;
        long daysAfter = ChronoUnit.DAYS.between(signUpDay.minusDays(2), todayAfter) + 1;
        assertTrue(days.size() == daysBefore || days.size() == daysAfter,
                   "every day from the start of the period through today is counted");
        assertEquals(since, days.getFirst().getDay(), "the first day starts the period");
        assertEquals(0, days.getFirst().getCount(), "a day without a sign-up is counted as none");
        DailySignUpCount signedUp = days.stream()
                                        .filter(point -> point.getDay().equals(Date.from(signUpDay.atStartOfDay(zone).toInstant())))
                                        .findFirst()
                                        .orElseThrow();
        assertTrue(signedUp.getCount() >= 1, "the organization is counted on the day it signed up in the time zone");
    }

    private void runRollup() throws Exception {
        // the rollup searches the organizations, so the fixture's writes must be visible to it
        await(organizations.syncIndex());
        awaitScheduledRun();
        JobRun run = await(systemJobs.startSystemJob(ROLLUP));
        started.add(run.getId());
        assertEquals(ExecutionStatus.COMPLETED, awaitFinished(run.getId()).getStatus());
        await(activityRepository.syncIndex());
        await(crudServiceTemplate.syncIndex(OrganizationActivitySnapshotRepository.DATA_STREAM));
    }

    // the job manager starts the rollup when this context starts, and a run started while that one executes is refused
    private void awaitScheduledRun() throws Exception {
        long deadline = System.currentTimeMillis() + 30_000;
        JobRun latest = await(jobRuns.findLatestRun(ROLLUP, null));
        while ((latest == null || latest.getStatus() == ExecutionStatus.RUNNING) && System.currentTimeMillis() < deadline) {
            Thread.sleep(250);
            latest = await(jobRuns.findLatestRun(ROLLUP, null));
        }
        assertTrue(latest != null && latest.getStatus() != ExecutionStatus.RUNNING, "the manager's first run of the rollup did not end in time");
    }

    private JobRun awaitFinished(String jobRunId) throws Exception {
        long deadline = System.currentTimeMillis() + 30_000;
        JobRun ret = await(jobRuns.findRun(jobRunId));
        while (ret.getStatus() == ExecutionStatus.RUNNING && System.currentTimeMillis() < deadline) {
            Thread.sleep(200);
            ret = await(jobRuns.findRun(jobRunId));
        }
        return ret;
    }

    private <T> Future<T> asSystem(Supplier<Future<T>> call) {
        return runAs(new DefaultSystemParticipant("activity-system-" + suffix(), Map.of(), List.of()), call);
    }

}
