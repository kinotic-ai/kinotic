package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Order;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.ee.services.use.UseBuildBudgetService;
import org.kinotic.domain.api.ee.services.use.UseReviewService;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.OrganizationSignUp;
import org.kinotic.domain.api.model.security.DelegateType;
import org.kinotic.domain.api.model.security.identity.OrganizationIdentitySummary;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.UserParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.ee.model.use.UseBuilderSummary;
import org.kinotic.domain.api.ee.model.use.UseTurnSummary;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.repositories.OrganizationSignUpRepository;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.management.api.model.telemetry.TelemetryTenant;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.services.OrganizationDeletionJobDefinitionFactory;
import org.kinotic.management.api.services.telemetry.MimirClient;
import org.kinotic.domain.api.model.OrganizationActivity;
import org.kinotic.domain.api.model.OrganizationActivitySnapshot;
import org.kinotic.domain.api.repositories.OrganizationActivityRepository;
import org.kinotic.domain.api.repositories.OrganizationActivitySnapshotRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The hourly rollup of each organization's {@link OrganizationActivity} as a system job. A run records
 * every organization's activity while the system's {@link FeatureFlag#KINOTIC_CLOUD} flag is on and
 * records nothing while it is off. An operator can run it ahead of the schedule.
 */
@Component
@RequiredArgsConstructor
public class OrganizationActivityRollupJob {

    // each organization of a page is rolled up concurrently, with fourteen queries apiece
    private static final int PAGE_SIZE = 20;
    private static final Duration WEEK = Duration.ofDays(7);
    private static final Duration MONTH = Duration.ofDays(30);
    // the service calls each participant of an organization made, from the span metrics Tempo derives from the
    // servers' invocation spans; %s is the window
    private static final String CALLS_QUERY = "sum by (kinotic_organization_id, kinotic_participant_type, kinotic_participant_scope, kinotic_delegate_type) "
            + "(increase(traces_spanmetrics_calls_total{span_kind=\"SPAN_KIND_SERVER\", kinotic_organization_id!=\"\"}[%s]))";

    private final FeatureFlagService featureFlagService;
    private final OrganizationService organizationService;
    private final OrganizationSignUpRepository signUpRepository;
    private final ApplicationRepository applicationRepository;
    private final ProjectRepository projectRepository;
    private final ParticipantIdentityService participantIdentityService;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final EntityDefinitionRepository entityDefinitionRepository;
    private final MimirClient mimirClient;
    private final OrganizationActivityRepository activityRepository;
    private final OrganizationActivitySnapshotRepository snapshotRepository;
    private final JobRunRepository jobRunRepository;
    private final UseReviewService reviewService;
    private final UseBuildBudgetService buildBudgetService;

    @Bean
    public JobDefinition organizationActivityRollup() {
        return JobDefinition.create("Records how far each organization has come with Kinotic and how active it is, while the kinotic.cloud flag is on")
                            .name("organization-activity-rollup")
                            .version("1")
                            .every(Duration.ofHours(1))
                            .task(Tasks.fromCallable("Roll up the activity of every organization", this::rollUp));
    }

    /** Completes with the number of organizations whose activity was recorded. */
    private Future<Long> rollUp() {
        return featureFlagService.isEnabled(ParticipantScope.SYSTEM, FeatureFlag.KINOTIC_CLOUD)
                                 .compose(enabled -> {
                                     Future<Long> ret;
                                     if (enabled) {
                                         ret = rollUpAll(new Date());
                                     } else {
                                         ret = Future.succeededFuture(0L);
                                     }
                                     return ret;
                                 });
    }

    private Future<Long> rollUpAll(Date now) {
        AtomicLong rolledUp = new AtomicLong();
        Future<Map<String, OrganizationCalls>> week = findCalls(WEEK, now);
        Future<Map<String, OrganizationCalls>> month = findCalls(MONTH, now);
        return Future.all(week, month)
                     .compose(v -> CursorPaging.forEachPage(organizationService::findAll, PAGE_SIZE, Sort.by(Order.asc("id")),
                                                            organizations -> {
                                                                rolledUp.addAndGet(organizations.size());
                                                                return rollUpPage(organizations, now, week.result(), month.result());
                                                            }))
                     .map(v -> rolledUp.get());
    }

    private Future<Void> rollUpPage(List<Organization> organizations,
                                    Date now,
                                    Map<String, OrganizationCalls> week,
                                    Map<String, OrganizationCalls> month) {
        List<Future<OrganizationActivity>> saved = organizations.stream()
                                                       .map(organization -> rollUpOrganization(organization,
                                                                                               now,
                                                                                               week.getOrDefault(organization.getId(), OrganizationCalls.NONE),
                                                                                               month.getOrDefault(organization.getId(), OrganizationCalls.NONE)))
                                                       .toList();
        // join, so a failed page waits for its other organizations' saves before the run's lock is released
        return Future.join(saved).mapEmpty();
    }

    private Future<OrganizationActivity> rollUpOrganization(Organization organization,
                                                            Date now,
                                                            OrganizationCalls week,
                                                            OrganizationCalls month) {
        String organizationId = organization.getId();
        Future<OrganizationActivity> previous = activityRepository.findById(organizationId);
        Future<OrganizationSignUp> signUp = signUpRepository.findById(organizationId);
        Future<ParticipantIdentity> founder = organization.getCreatedBy() != null
                ? participantIdentityService.findById(organization.getCreatedBy())
                : Future.succeededFuture();
        Future<Long> applications = applicationRepository.countNotDeleting(organizationId);
        Future<Long> projects = projectRepository.count(organizationId);
        // one created before creation times were kept has none, and sorts after every one that has
        Future<Application> firstApplication = applicationRepository.findAll(organizationId, Pageable.create(0, 1, Sort.by(Order.asc("created"))))
                                                                    .map(page -> page.getContent().isEmpty() ? null : page.getContent().getFirst());
        Future<Project> firstProject = projectRepository.findAll(organizationId, Pageable.create(0, 1, Sort.by(Order.asc("created"))))
                                                        .map(page -> page.getContent().isEmpty() ? null : page.getContent().getFirst());
        Future<Long> entityDefinitions = entityDefinitionRepository.count(organizationId);
        Future<OrganizationIdentitySummary> identities = participantIdentityService.summarizeOrganization(organizationId);
        Future<ProjectDeployment> firstDeploy = projectDeploymentRepository.findAll(organizationId, Pageable.create(0, 1, Sort.by(Order.asc("firstDeployed"))))
                                                                           .map(page -> page.getContent().isEmpty() ? null : page.getContent().getFirst());
        Future<UseTurnSummary> builtInWeek = reviewService.summarizeTurns(organizationId, Date.from(now.toInstant().minus(WEEK)));
        Future<UseTurnSummary> builtInMonth = reviewService.summarizeTurns(organizationId, Date.from(now.toInstant().minus(MONTH)));
        Future<UseBuilderSummary> builders = reviewService.summarizeBuilders(organizationId);
        Future<Long> buildSpend = buildBudgetService.findSpendThisWeek(organizationId);
        return Future.all(List.of(previous, signUp, founder, applications, projects, firstApplication, firstProject,
                                  entityDefinitions, identities, firstDeploy, builtInWeek, builtInMonth, builders, buildSpend))
                     .compose(v -> {
                         OrganizationIdentitySummary identitySummary = identities.result();
                         // an organization rolled up for the first time has recorded none of its firsts
                         OrganizationActivity before = previous.result() != null ? previous.result() : new OrganizationActivity();
                         OrganizationActivity activity = new OrganizationActivity()
                                 .setId(organizationId)
                                 .setOrganizationName(organization.getName())
                                 .setCreated(organization.getCreated())
                                 .setApplicationCount(applications.result())
                                 .setProjectCount(projects.result())
                                 .setEntityDefinitionCount(entityDefinitions.result())
                                 .setMemberCount(identitySummary.memberCount())
                                 .setApplicationUserCount(identitySummary.applicationUserCount())
                                 .setMemberCallsLast7Days(week.member())
                                 .setMemberCallsLast30Days(month.member())
                                 .setApplicationUserCallsLast7Days(week.applicationUser())
                                 .setApplicationUserCallsLast30Days(month.applicationUser())
                                 .setLlmCallsLast7Days(week.llm())
                                 .setLlmCallsLast30Days(month.llm())
                                 .setBuilderTurnsLast7Days(builtInWeek.result().turns())
                                 .setBuilderTurnsLast30Days(builtInMonth.result().turns())
                                 .setFlaggedBuilderTurnsLast7Days(builtInWeek.result().flaggedTurns())
                                 .setFlaggedBuilderTurnsLast30Days(builtInMonth.result().flaggedTurns())
                                 .setBuilderTokensLast7Days(builtInWeek.result().tokens())
                                 .setBuilderTokensLast30Days(builtInMonth.result().tokens())
                                 .setBuildSpendThisWeekMicroDollars(buildSpend.result())
                                 .setActive(!week.equals(OrganizationCalls.NONE))
                                 .setLlmConnectionCount(identitySummary.mcpClientCount())
                                 .setLlmFirstConnected(identitySummary.firstMcpClientAuthorized())
                                 .setLastSignedIn(identitySummary.lastSignedIn())
                                 .setFirstApplicationUserCreated(identitySummary.firstApplicationUser())
                                 .setRolledUp(now);
                         Date applicationCreated = firstApplication.result() != null ? firstApplication.result().getCreated() : null;
                         Date projectCreated = firstProject.result() != null ? firstProject.result().getCreated() : null;
                         activity.setFirstApplicationCreated(firstOf(before.getFirstApplicationCreated(),
                                                                     firstCreated(applicationCreated, activity.getApplicationCount(), now)));
                         activity.setFirstProjectCreated(firstOf(before.getFirstProjectCreated(),
                                                                 firstCreated(projectCreated, activity.getProjectCount(), now)));
                         // a deployment is deleted with its project, so the earliest one still kept may be later than one recorded before
                         activity.setFirstDeployed(firstOf(before.getFirstDeployed(),
                                                           firstDeploy.result() != null ? firstDeploy.result().getFirstDeployed() : null));
                         // a review is deleted with its conversation, so the earliest turn still kept may be later than one recorded before
                         activity.setFirstBuiltWithKin(firstOf(before.getFirstBuiltWithKin(), builtInMonth.result().firstStarted()));
                         // the count of the reviews still kept may likewise be lower than one recorded before
                         activity.setBuilderCount(Math.max(before.getBuilderCount(), builders.result().builders()))
                                 .setReturningBuilderCount(Math.max(before.getReturningBuilderCount(), builders.result().returningBuilders()));
                         // an organization that signed up before kinotic.cloud was on has no sign-up record
                         if (signUp.result() != null) {
                             activity.setCountry(signUp.result().getCountry())
                                     .setRegion(signUp.result().getRegion())
                                     .setDeviceType(signUp.result().getDeviceType())
                                     .setUtmTags(signUp.result().getUtmTags())
                                     .setMetaAdClick(signUp.result().getMetaAdClick());
                         }
                         if (founder.result() instanceof UserParticipantIdentity user) {
                             activity.setFounderEmail(user.getEmail())
                                     .setFounderName(user.getDisplayName());
                         }
                         // read just before the save, since a delete started while this rollup read moves the
                         // organization's insights to an id that names nothing
                         return isBeingDeleted(organizationId)
                                 .compose(deleting -> deleting
                                         ? Future.<OrganizationActivity>succeededFuture()
                                         : activityRepository.save(activity)
                                                             .compose(saved -> snapshotRepository.record(snapshotOf(saved)).map(saved))
                                                             .compose(saved -> removeIfDeleted(organizationId, saved)));
                     });
    }

    // The delete's last step removes what is kept under the id of the organization it deleted, so a save that lands
    // after that step is removed here: its organization is gone by then. A save that lands before it is the step's.
    private Future<OrganizationActivity> removeIfDeleted(String organizationId, OrganizationActivity saved) {
        return organizationService.findById(organizationId)
                                  .compose(organization -> organization == null
                                          ? activityRepository.deleteByIdSync(organizationId)
                                                              .compose(v -> snapshotRepository.deleteAllForOrganization(organizationId))
                                                              .<OrganizationActivity>map((OrganizationActivity) null)
                                          : Future.succeededFuture(saved));
    }

    // no organization is given an id another has had, so an organization with a delete run, whatever its state,
    // is being deleted or is gone
    private Future<Boolean> isBeingDeleted(String organizationId) {
        return jobRunRepository.findLatestRun(OrganizationDeletionJobDefinitionFactory.organizationJobName(organizationId), null)
                               .compose(run -> run != null
                                       ? Future.succeededFuture(true)
                                       : organizationService.findById(organizationId).map(Objects::isNull));
    }

    private static OrganizationActivitySnapshot snapshotOf(OrganizationActivity activity) {
        Instant day = activity.getRolledUp().toInstant().truncatedTo(ChronoUnit.DAYS);
        return new OrganizationActivitySnapshot().setId(activity.getId() + ":" + day.atOffset(ZoneOffset.UTC).toLocalDate())
                                                 .setOrganizationId(activity.getId())
                                                 .setDay(Date.from(day))
                                                 .setActive(activity.isActive())
                                                 .setApplicationCount(activity.getApplicationCount())
                                                 .setMemberCount(activity.getMemberCount())
                                                 .setApplicationUserCount(activity.getApplicationUserCount())
                                                 .setLlmConnectionCount(activity.getLlmConnectionCount())
                                                 .setMemberCallsLast7Days(activity.getMemberCallsLast7Days())
                                                 .setApplicationUserCallsLast7Days(activity.getApplicationUserCallsLast7Days())
                                                 .setLlmCallsLast7Days(activity.getLlmCallsLast7Days())
                                                 .setBuilderTurnsLast7Days(activity.getBuilderTurnsLast7Days())
                                                 .setFlaggedBuilderTurnsLast7Days(activity.getFlaggedBuilderTurnsLast7Days());
    }

    // when the first of an organization's applications or projects was created. One created before creation times
    // were kept has none, so the first rollup that counts it dates it.
    private static Date firstCreated(Date created, long count, Date now) {
        Date ret;
        if (created != null) {
            ret = created;
        } else if (count > 0) {
            ret = now;
        } else {
            ret = null;
        }
        return ret;
    }

    private static Date firstOf(Date a, Date b) {
        Date ret;
        if (a == null) {
            ret = b;
        } else if (b == null || a.before(b)) {
            ret = a;
        } else {
            ret = b;
        }
        return ret;
    }

    /** The calls of each organization, by its id, in the {@code window} before {@code now}. */
    private Future<Map<String, OrganizationCalls>> findCalls(Duration window, Date now) {
        String range = window.toDays() + "d";
        return queryAt(CALLS_QUERY.formatted(range), now).map(calls -> {
            Map<String, OrganizationCalls> ret = new HashMap<>();
            for (Object entry : calls) {
                JsonObject series = (JsonObject) entry;
                JsonObject labels = series.getJsonObject("metric");
                ret.merge(labels.getString("kinotic_organization_id"), callsOf(labels, valueOf(series)), OrganizationCalls::plus);
            }
            return ret;
        });
    }

    // a participant's type, scope layer and delegate type tell an organization's members, the users of its applications
    // and its connected LLM assistants apart; a microservice's or the CLI's calls are none of them
    private static OrganizationCalls callsOf(JsonObject labels, long count) {
        String type = labels.getString("kinotic_participant_type", "");
        boolean inApplication = "application".equals(labels.getString("kinotic_participant_scope"));
        OrganizationCalls ret;
        if (ParticipantConstants.PARTICIPANT_TYPE_DELEGATE.equals(type)
                && DelegateType.MCP_CLIENT.name().equals(labels.getString("kinotic_delegate_type"))) {
            ret = new OrganizationCalls(0, 0, count);
        } else if (ParticipantConstants.PARTICIPANT_TYPE_USER.equals(type)) {
            ret = inApplication ? new OrganizationCalls(0, count, 0) : new OrganizationCalls(count, 0, 0);
        } else {
            ret = OrganizationCalls.NONE;
        }
        return ret;
    }

    // evaluates the expression at the single instant now: a range query whose start and end are the same instant
    // answers one sample per series
    private Future<JsonArray> queryAt(String query, Date now) {
        return mimirClient.queryRange(TelemetryTenant.SYSTEM, query, now.getTime(), now.getTime(), 60)
                          .map(body -> body.toJsonObject().getJsonObject("data").getJsonArray("result"));
    }

    // increase() extrapolates, so a count comes back fractional and is rounded to the nearest call
    private static long valueOf(JsonObject series) {
        JsonArray values = series.getJsonArray("values");
        return Math.round(Double.parseDouble(values.getJsonArray(values.size() - 1).getString(1)));
    }

}
