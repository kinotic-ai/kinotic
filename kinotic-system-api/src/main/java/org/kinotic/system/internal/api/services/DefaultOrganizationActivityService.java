package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Order;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.domain.api.model.DeviceType;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.MetaAdClick;
import org.kinotic.domain.api.model.UtmTags;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.system.api.model.ActivityFunnel;
import org.kinotic.system.api.model.ActivityFunnelStepType;
import org.kinotic.system.api.model.CampaignFunnel;
import org.kinotic.system.api.model.MetaAd;
import org.kinotic.system.api.model.OrganizationActivity;
import org.kinotic.system.api.model.OrganizationActivitySnapshot;
import org.kinotic.system.api.model.OrganizationActivitySummary;
import org.kinotic.system.api.model.OrganizationActivityTrendPoint;
import org.kinotic.system.api.model.DailySignUpCount;
import org.kinotic.system.api.services.OrganizationActivityService;
import org.kinotic.system.internal.api.repositories.MetaAdRepository;
import org.kinotic.system.internal.api.repositories.OrganizationActivityRepository;
import org.kinotic.system.internal.api.repositories.OrganizationActivitySnapshotRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DefaultOrganizationActivityService implements OrganizationActivityService {

    private static final int SUMMARY_PAGE_SIZE = 500;

    private final FeatureFlagService featureFlagService;
    private final OrganizationActivityRepository activityRepository;
    private final OrganizationActivitySnapshotRepository snapshotRepository;
    private final MetaAdRepository metaAdRepository;

    @Override
    public Future<Page<OrganizationActivity>> findAll(Date signedUpSince, ActivityFunnelStepType reached, Pageable pageable) {
        return activityRepository.search(null, signedUpSince, reached, pageable);
    }

    @Override
    public Future<Page<OrganizationActivity>> search(String searchText, Date signedUpSince, ActivityFunnelStepType reached, Pageable pageable) {
        return activityRepository.search(searchText, signedUpSince, reached, pageable);
    }

    @Override
    public Future<OrganizationActivitySummary> findSummary(Date signedUpSince, String timeZone) {
        Validate.notBlank(timeZone, "timeZone cannot be blank");
        ZoneId zone = ZoneId.of(timeZone);
        Future<Boolean> enabled = featureFlagService.isEnabled(ParticipantScope.SYSTEM, FeatureFlag.KINOTIC_CLOUD);
        Future<List<OrganizationActivity>> activities = CursorPaging.readAll(pageable -> activityRepository.search(null, signedUpSince, null, pageable),
                                                                               SUMMARY_PAGE_SIZE, Sort.by(Order.asc("id")));
        Future<Map<String, MetaAd>> metaAds = CursorPaging.readAll(metaAdRepository::findAll, SUMMARY_PAGE_SIZE, Sort.by(Order.asc("id")))
                                                          .map(ads -> ads.stream().collect(Collectors.toMap(MetaAd::getId, ad -> ad)));
        return Future.all(enabled, activities, metaAds)
                     .map(v -> summarize(activities.result(), metaAds.result())
                             .setEnabled(enabled.result())
                             .setSignUpsByDay(signUpsByDay(activities.result(), signedUpSince, zone)));
    }

    @Override
    public Future<List<OrganizationActivitySnapshot>> findHistory(String organizationId, Date since) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Validate.notNull(since, "since cannot be null");
        return CursorPaging.readAll(pageable -> snapshotRepository.findSince(organizationId, since, pageable),
                                    SUMMARY_PAGE_SIZE, Sort.by(Order.asc("id")))
                           .map(snapshots -> oneOfEachDay(snapshots).stream()
                                                                     .sorted(Comparator.comparing(OrganizationActivitySnapshot::getDay))
                                                                     .toList());
    }

    @Override
    public Future<List<OrganizationActivityTrendPoint>> findActiveTrend(Date since) {
        Validate.notNull(since, "since cannot be null");
        return CursorPaging.readAll(pageable -> snapshotRepository.findSince(null, since, pageable),
                                    SUMMARY_PAGE_SIZE, Sort.by(Order.asc("id")))
                           .map(snapshots -> trendOf(oneOfEachDay(snapshots)));
    }

    // the stream refuses a repeated id only within its write index, so a rerun after a rollover can append a
    // second snapshot of the same organization and day; the first one read is kept
    private static Collection<OrganizationActivitySnapshot> oneOfEachDay(List<OrganizationActivitySnapshot> snapshots) {
        Map<String, OrganizationActivitySnapshot> byId = new LinkedHashMap<>();
        for (OrganizationActivitySnapshot snapshot : snapshots) {
            byId.putIfAbsent(snapshot.getId(), snapshot);
        }
        return byId.values();
    }

    private static List<OrganizationActivityTrendPoint> trendOf(Collection<OrganizationActivitySnapshot> snapshots) {
        Map<Date, OrganizationActivityTrendPoint> byDay = new TreeMap<>();
        for (OrganizationActivitySnapshot snapshot : snapshots) {
            OrganizationActivityTrendPoint point = byDay.computeIfAbsent(snapshot.getDay(),
                                                                         day -> new OrganizationActivityTrendPoint().setDay(day));
            point.setOrganizationCount(point.getOrganizationCount() + 1);
            if (snapshot.isActive()) {
                point.setActiveCount(point.getActiveCount() + 1);
            }
        }
        return new ArrayList<>(byDay.values());
    }

    private static List<DailySignUpCount> signUpsByDay(List<OrganizationActivity> activities, Date signedUpSince, ZoneId zone) {
        Map<LocalDate, Long> countByDay = new HashMap<>();
        LocalDate first = signedUpSince != null ? signedUpSince.toInstant().atZone(zone).toLocalDate() : null;
        for (OrganizationActivity activity : activities) {
            if (activity.getCreated() != null) {
                LocalDate day = activity.getCreated().toInstant().atZone(zone).toLocalDate();
                countByDay.merge(day, 1L, Long::sum);
                if (first == null || day.isBefore(first)) {
                    first = day;
                }
            }
        }
        List<DailySignUpCount> ret = new ArrayList<>();
        if (first != null) {
            LocalDate today = LocalDate.now(zone);
            for (LocalDate day = first; !day.isAfter(today); day = day.plusDays(1)) {
                ret.add(new DailySignUpCount().setDay(Date.from(day.atStartOfDay(zone).toInstant()))
                                              .setCount(countByDay.getOrDefault(day, 0L)));
            }
        }
        return ret;
    }

    private static OrganizationActivitySummary summarize(List<OrganizationActivity> activities, Map<String, MetaAd> metaAds) {
        ActivityFunnel funnel = new ActivityFunnel();
        Map<List<String>, CampaignFunnel> byCampaign = new HashMap<>();
        Date rolledUp = null;
        long entityDefinitionCount = 0;
        long builderCount = 0;
        long returningBuilderCount = 0;
        Map<String, Long> countByCountry = new HashMap<>();
        Map<DeviceType, Long> countByDeviceType = new EnumMap<>(DeviceType.class);
        for (OrganizationActivity activity : activities) {
            count(funnel, activity);
            entityDefinitionCount += activity.getEntityDefinitionCount();
            builderCount += activity.getBuilderCount();
            returningBuilderCount += activity.getReturningBuilderCount();
            if (activity.getUtmTags() != null || activity.getMetaAdClick() != null) {
                CampaignFunnel ad = adOf(activity, metaAds);
                // Arrays.asList keeps the null values a List.of would refuse, and a list compares by its elements
                CampaignFunnel counted = byCampaign.computeIfAbsent(Arrays.asList(ad.getSource(), ad.getCampaign(), ad.getContent(),
                                                                                  ad.getMetaCampaignId(), ad.getMetaAdId()),
                                                                    key -> ad);
                count(counted.getFunnel(), activity);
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
        List<CampaignFunnel> funnelByCampaign = new ArrayList<>(byCampaign.values());
        funnelByCampaign.sort(Comparator.comparingLong((CampaignFunnel ad) -> ad.getFunnel().getOrganizationCount()).reversed());
        return new OrganizationActivitySummary().setFunnel(funnel)
                                                .setFunnelByCampaign(funnelByCampaign)
                                                .setCountByCountry(countByCountry)
                                                .setCountByDeviceType(countByDeviceType)
                                                .setEntityDefinitionCount(entityDefinitionCount)
                                                .setBuilderCount(builderCount)
                                                .setReturningBuilderCount(returningBuilderCount)
                                                .setRolledUp(rolledUp);
    }

    // an empty funnel of the ad that brought the activity's founder
    private static CampaignFunnel adOf(OrganizationActivity activity, Map<String, MetaAd> metaAds) {
        UtmTags tags = activity.getUtmTags();
        MetaAdClick ids = activity.getMetaAdClick();
        CampaignFunnel ret = new CampaignFunnel().setSource(tags != null ? tags.getSource() : null)
                                                 .setCampaign(tags != null ? tags.getCampaign() : null)
                                                 .setContent(tags != null ? tags.getContent() : null)
                                                 .setMetaCampaignId(ids != null ? ids.getCampaignId() : null)
                                                 .setMetaAdId(ids != null ? ids.getAdId() : null)
                                                 .setFunnel(new ActivityFunnel());
        MetaAd metaAd = metaAds.get(ret.getMetaAdId());
        if (metaAd != null) {
            ret.setCampaign(metaAd.getCampaignName())
               .setContent(metaAd.getName())
               .setMetaCampaignId(metaAd.getCampaignId());
        }
        return ret;
    }

    private static void count(ActivityFunnel funnel, OrganizationActivity activity) {
        funnel.setOrganizationCount(funnel.getOrganizationCount() + 1);
        if (activity.getLlmConnectionCount() > 0) {
            funnel.setLlmConnectedCount(funnel.getLlmConnectedCount() + 1);
        }
        if (activity.getFirstBuiltWithKin() != null) {
            funnel.setBuiltWithKinCount(funnel.getBuiltWithKinCount() + 1);
        }
        if (activity.getApplicationCount() > 0) {
            funnel.setWithApplicationCount(funnel.getWithApplicationCount() + 1);
        }
        if (activity.getProjectCount() > 0) {
            funnel.setWithProjectCount(funnel.getWithProjectCount() + 1);
        }
        if (activity.getFirstDeployed() != null) {
            funnel.setDeployedCount(funnel.getDeployedCount() + 1);
        }
        if (activity.isActive()) {
            funnel.setActiveLast7DaysCount(funnel.getActiveLast7DaysCount() + 1);
        }
    }

}
