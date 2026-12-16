package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Order;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.domain.api.model.DeviceType;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.system.api.model.OrganizationActivity;
import org.kinotic.system.api.model.OrganizationActivitySummary;
import org.kinotic.system.api.services.OrganizationActivityService;
import org.kinotic.system.internal.api.repositories.OrganizationActivityRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class DefaultOrganizationActivityService implements OrganizationActivityService {

    private static final int SUMMARY_PAGE_SIZE = 500;

    private static final Duration ACTIVE_WINDOW = Duration.ofDays(7);

    private final FeatureFlagService featureFlagService;
    private final OrganizationActivityRepository activityRepository;

    @Override
    public Future<Page<OrganizationActivity>> findAll(Date signedUpSince, Pageable pageable) {
        return activityRepository.search(null, signedUpSince, pageable);
    }

    @Override
    public Future<Page<OrganizationActivity>> search(String searchText, Date signedUpSince, Pageable pageable) {
        return activityRepository.search(searchText, signedUpSince, pageable);
    }

    @Override
    public Future<OrganizationActivitySummary> findSummary(Date signedUpSince) {
        Future<Boolean> enabled = featureFlagService.isEnabled(ParticipantScope.SYSTEM, FeatureFlag.KINOTIC_CLOUD);
        Future<List<OrganizationActivity>> activities = readAll(signedUpSince, 0, new ArrayList<>());
        return Future.all(enabled, activities)
                     .map(v -> summarize(activities.result()).setEnabled(enabled.result()));
    }

    private Future<List<OrganizationActivity>> readAll(Date signedUpSince, int pageNumber, List<OrganizationActivity> collected) {
        return activityRepository.search(null, signedUpSince, Pageable.create(pageNumber, SUMMARY_PAGE_SIZE, Sort.by(Order.asc("id"))))
                                 .compose(page -> {
                                     collected.addAll(page.getContent());
                                     Future<List<OrganizationActivity>> ret;
                                     if (page.getContent().size() < SUMMARY_PAGE_SIZE) {
                                         ret = Future.succeededFuture(collected);
                                     } else {
                                         ret = readAll(signedUpSince, pageNumber + 1, collected);
                                     }
                                     return ret;
                                 });
    }

    private static OrganizationActivitySummary summarize(List<OrganizationActivity> activities) {
        long llmConnected = 0;
        long withApplication = 0;
        long activeLast7Days = 0;
        Date rolledUp = null;
        Map<String, Long> countByCountry = new HashMap<>();
        Map<DeviceType, Long> countByDeviceType = new EnumMap<>(DeviceType.class);
        for (OrganizationActivity activity : activities) {
            if (activity.getLlmConnectionCount() > 0) {
                llmConnected++;
            }
            if (activity.getApplicationCount() > 0) {
                withApplication++;
            }
            if (isActive(activity)) {
                activeLast7Days++;
            }
            if (activity.getCountry() != null) {
                countByCountry.merge(activity.getCountry(), 1L, Long::sum);
            }
            if (activity.getDeviceType() != null) {
                countByDeviceType.merge(activity.getDeviceType(), 1L, Long::sum);
            }
            if (rolledUp == null || (activity.getRolledUp() != null && activity.getRolledUp().after(rolledUp))) {
                rolledUp = activity.getRolledUp();
            }
        }
        return new OrganizationActivitySummary().setOrganizationCount(activities.size())
                                                .setLlmConnectedCount(llmConnected)
                                                .setWithApplicationCount(withApplication)
                                                .setActiveLast7DaysCount(activeLast7Days)
                                                .setCountByCountry(countByCountry)
                                                .setCountByDeviceType(countByDeviceType)
                                                .setRolledUp(rolledUp);
    }

    // active means a user signed in, or a project deploy started, in the 7 days before the rollup
    private static boolean isActive(OrganizationActivity activity) {
        boolean ret;
        if (activity.getDeploysLast7Days() > 0) {
            ret = true;
        } else if (activity.getLastSignedIn() != null && activity.getRolledUp() != null) {
            ret = !activity.getLastSignedIn().toInstant().isBefore(activity.getRolledUp().toInstant().minus(ACTIVE_WINDOW));
        } else {
            ret = false;
        }
        return ret;
    }

}
