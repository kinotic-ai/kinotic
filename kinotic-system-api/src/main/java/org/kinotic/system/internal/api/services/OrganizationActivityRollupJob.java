package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Order;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.domain.api.ee.repositories.UseConversationRepository;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.OrganizationSignUp;
import org.kinotic.domain.api.model.security.identity.OrganizationIdentitySummary;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentityType;
import org.kinotic.domain.api.model.security.identity.UserParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.repositories.OrganizationSignUpRepository;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.system.api.model.OrganizationActivity;
import org.kinotic.system.api.model.OrganizationActivitySnapshot;
import org.kinotic.system.internal.api.repositories.OrganizationActivityRepository;
import org.kinotic.system.internal.api.repositories.OrganizationActivitySnapshotRepository;
import org.kinotic.system.internal.api.services.deployment.ProjectDeployJobDefinitionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The daily rollup of each organization's {@link OrganizationActivity} as a system job. A run records
 * every organization's activity while the system's {@link FeatureFlag#KINOTIC_CLOUD} flag is on and
 * records nothing while it is off. An operator can run it ahead of the schedule.
 */
@Component
@RequiredArgsConstructor
public class OrganizationActivityRollupJob {

    // each organization of a page is rolled up concurrently, with fourteen queries apiece
    private static final int PAGE_SIZE = 20;

    private final FeatureFlagService featureFlagService;
    private final OrganizationService organizationService;
    private final OrganizationSignUpRepository signUpRepository;
    private final ApplicationRepository applicationRepository;
    private final ProjectRepository projectRepository;
    private final ParticipantIdentityService participantIdentityService;
    private final JobRunRepository jobRunRepository;
    private final EntityDefinitionRepository entityDefinitionRepository;
    private final UseConversationRepository conversationRepository;
    private final OrganizationActivityRepository activityRepository;
    private final OrganizationActivitySnapshotRepository snapshotRepository;

    @Bean
    public JobDefinition organizationActivityRollup() {
        return JobDefinition.create("Records how far each organization has come with Kinotic and how active it is, while the kinotic.cloud flag is on")
                            .name("organization-activity-rollup")
                            .version("1")
                            .every(Duration.ofDays(1))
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
        return CursorPaging.forEachPage(organizationService::findAll, PAGE_SIZE, Sort.by(Order.asc("id")),
                                        organizations -> {
                                            rolledUp.addAndGet(organizations.size());
                                            return rollUpPage(organizations, now);
                                        })
                           .map(v -> rolledUp.get());
    }

    private Future<Void> rollUpPage(List<Organization> organizations, Date now) {
        List<Future<OrganizationActivity>> saved = organizations.stream()
                                                       .map(organization -> rollUpOrganization(organization, now))
                                                       .toList();
        return Future.all(saved).mapEmpty();
    }

    private Future<OrganizationActivity> rollUpOrganization(Organization organization, Date now) {
        String organizationId = organization.getId();
        Date weekAgo = Date.from(now.toInstant().minus(Duration.ofDays(7)));
        Date monthAgo = Date.from(now.toInstant().minus(Duration.ofDays(30)));
        Future<OrganizationActivity> previous = activityRepository.findById(organizationId);
        Future<OrganizationSignUp> signUp = signUpRepository.findById(organizationId);
        Future<ParticipantIdentity> founder = signUp.compose(record -> record != null
                ? participantIdentityService.findById(record.getFounderId())
                : Future.succeededFuture());
        Future<Long> applications = applicationRepository.countNotDeleting(organizationId);
        Future<Long> projects = projectRepository.count(organizationId);
        Future<Long> entityDefinitions = entityDefinitionRepository.count(organizationId);
        Future<OrganizationIdentitySummary> identities = participantIdentityService.summarizeOrganization(organizationId);
        Future<Long> activeMembers = participantIdentityService.countUsersSignedInSince(organizationId, ParticipantIdentityType.ORGANIZATION_USER, weekAgo);
        Future<Long> activeApplicationUsersWeek = participantIdentityService.countUsersSignedInSince(organizationId, ParticipantIdentityType.APPLICATION_USER, weekAgo);
        Future<Long> activeApplicationUsersMonth = participantIdentityService.countUsersSignedInSince(organizationId, ParticipantIdentityType.APPLICATION_USER, monthAgo);
        Future<Long> conversationsWeek = conversationRepository.countUpdatedSince(organizationId, weekAgo);
        Future<Long> conversationsMonth = conversationRepository.countUpdatedSince(organizationId, monthAgo);
        Future<Long> deploysWeek = countDeploys(organizationId, weekAgo, now);
        Future<Long> deploysMonth = countDeploys(organizationId, monthAgo, now);
        Future<JobRun> firstDeploy = jobRunRepository.findEarliestRun(ProjectDeployJobDefinitionFactory.JOB_NAME_PREFIX, organizationId);
        return Future.all(List.of(previous, signUp, founder, applications, projects, entityDefinitions, identities, activeMembers,
                                  activeApplicationUsersWeek, activeApplicationUsersMonth, conversationsWeek, conversationsMonth,
                                  deploysWeek, deploysMonth, firstDeploy))
                     .compose(v -> {
                         OrganizationIdentitySummary identitySummary = identities.result();
                         OrganizationActivity before = previous.result();
                         OrganizationActivity activity = new OrganizationActivity()
                                 .setId(organizationId)
                                 .setOrganizationName(organization.getName())
                                 .setCreated(organization.getCreated())
                                 .setApplicationCount(applications.result())
                                 .setProjectCount(projects.result())
                                 .setEntityDefinitionCount(entityDefinitions.result())
                                 .setMemberCount(identitySummary.memberCount())
                                 .setActiveMembersLast7Days(activeMembers.result())
                                 .setApplicationUserCount(identitySummary.applicationUserCount())
                                 .setActiveApplicationUsersLast7Days(activeApplicationUsersWeek.result())
                                 .setActiveApplicationUsersLast30Days(activeApplicationUsersMonth.result())
                                 .setConversationsLast7Days(conversationsWeek.result())
                                 .setConversationsLast30Days(conversationsMonth.result())
                                 .setLlmConnectionCount(identitySummary.mcpClientCount())
                                 .setLlmFirstConnected(identitySummary.firstMcpClientAuthorized())
                                 .setLastSignedIn(identitySummary.lastSignedIn())
                                 .setDeploysLast7Days(deploysWeek.result())
                                 .setDeploysLast30Days(deploysMonth.result())
                                 .setFirstApplicationUserCreated(identitySummary.firstApplicationUser())
                                 .setRolledUp(now);
                         activity.setActive(activity.getActiveMembersLast7Days() > 0
                                            || activity.getActiveApplicationUsersLast7Days() > 0
                                            || activity.getConversationsLast7Days() > 0
                                            || activity.getDeploysLast7Days() > 0);
                         // applications carry no creation time, so the first rollup that counts one dates it
                         activity.setFirstApplicationCreated(firstOf(before != null ? before.getFirstApplicationCreated() : null,
                                                                     activity.getApplicationCount() > 0 ? now : null));
                         // deploy runs are swept after 30 days, so the earliest one still kept may be later than one recorded before
                         activity.setFirstDeployed(firstOf(before != null ? before.getFirstDeployed() : null,
                                                           firstDeploy.result() != null ? firstDeploy.result().getStarted() : null));
                         // an organization that signed up before kinotic.cloud was on has no sign-up record
                         if (signUp.result() != null) {
                             activity.setCountry(signUp.result().getCountry())
                                     .setRegion(signUp.result().getRegion())
                                     .setDeviceType(signUp.result().getDeviceType());
                         }
                         if (founder.result() instanceof UserParticipantIdentity user) {
                             activity.setFounderEmail(user.getEmail())
                                     .setFounderName(user.getDisplayName());
                         }
                         return activityRepository.save(activity)
                                                  .compose(saved -> snapshotRepository.save(snapshotOf(saved)).map(saved));
                     });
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
                                                 .setActiveMembersLast7Days(activity.getActiveMembersLast7Days())
                                                 .setActiveApplicationUsersLast7Days(activity.getActiveApplicationUsersLast7Days())
                                                 .setLlmConnectionCount(activity.getLlmConnectionCount())
                                                 .setDeploysLast7Days(activity.getDeploysLast7Days())
                                                 .setConversationsLast7Days(activity.getConversationsLast7Days());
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

    private Future<Long> countDeploys(String organizationId, Date from, Date to) {
        return jobRunRepository.countStartedBetween(ProjectDeployJobDefinitionFactory.JOB_NAME_PREFIX, organizationId, from, to);
    }

}
