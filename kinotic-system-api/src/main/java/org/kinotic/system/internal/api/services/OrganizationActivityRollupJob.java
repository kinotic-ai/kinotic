package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Order;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.OrganizationSignUp;
import org.kinotic.domain.api.model.security.identity.OrganizationIdentitySummary;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.OrganizationSignUpRepository;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.system.api.model.OrganizationActivity;
import org.kinotic.system.internal.api.repositories.OrganizationActivityRepository;
import org.kinotic.system.internal.api.services.deployment.ProjectDeployJobDefinitionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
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

    // each organization of a page is rolled up concurrently, with six queries apiece
    private static final int PAGE_SIZE = 20;

    private final FeatureFlagService featureFlagService;
    private final OrganizationService organizationService;
    private final OrganizationSignUpRepository signUpRepository;
    private final ApplicationRepository applicationRepository;
    private final ProjectRepository projectRepository;
    private final ParticipantIdentityService participantIdentityService;
    private final JobRunRepository jobRunRepository;
    private final OrganizationActivityRepository activityRepository;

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
        Future<OrganizationSignUp> signUp = signUpRepository.findById(organizationId);
        Future<Long> applications = applicationRepository.countNotDeleting(organizationId);
        Future<Long> projects = projectRepository.count(organizationId);
        Future<OrganizationIdentitySummary> identities = participantIdentityService.summarizeOrganization(organizationId);
        Future<Long> deploysLast7Days = countDeploysSince(organizationId, now, 7);
        Future<Long> deploysLast30Days = countDeploysSince(organizationId, now, 30);
        return Future.all(signUp, applications, projects, identities, deploysLast7Days, deploysLast30Days)
                     .compose(v -> {
                         OrganizationIdentitySummary identitySummary = identities.result();
                         OrganizationActivity activity = new OrganizationActivity()
                                 .setId(organizationId)
                                 .setOrganizationName(organization.getName())
                                 .setCreated(organization.getCreated())
                                 .setApplicationCount(applications.result())
                                 .setProjectCount(projects.result())
                                 .setMemberCount(identitySummary.memberCount())
                                 .setApplicationUserCount(identitySummary.applicationUserCount())
                                 .setLlmConnectionCount(identitySummary.mcpClientCount())
                                 .setLlmFirstConnected(identitySummary.firstMcpClientAuthorized())
                                 .setLastSignedIn(identitySummary.lastSignedIn())
                                 .setDeploysLast7Days(deploysLast7Days.result())
                                 .setDeploysLast30Days(deploysLast30Days.result())
                                 .setRolledUp(now);
                         // an organization that signed up before kinotic.cloud was on has no sign-up record
                         if (signUp.result() != null) {
                             activity.setCountry(signUp.result().getCountry())
                                     .setRegion(signUp.result().getRegion())
                                     .setDeviceType(signUp.result().getDeviceType());
                         }
                         return activityRepository.save(activity);
                     });
    }

    private Future<Long> countDeploysSince(String organizationId, Date now, int days) {
        Date since = Date.from(now.toInstant().minus(Duration.ofDays(days)));
        return jobRunRepository.countStartedBetween(ProjectDeployJobDefinitionFactory.JOB_NAME_PREFIX, organizationId, since, now);
    }

}
