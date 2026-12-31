package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Order;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.ee.services.use.UseReviewService;
import org.kinotic.domain.api.model.DeviceType;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.MetaAdClick;
import org.kinotic.domain.api.model.UtmTags;
import org.kinotic.domain.api.model.security.DelegateType;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.management.api.model.telemetry.TelemetryTenant;
import org.kinotic.management.api.services.telemetry.MimirClient;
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

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DefaultOrganizationActivityService implements OrganizationActivityService {

    private static final int SUMMARY_PAGE_SIZE = 500;
    private static final long DAY_SECONDS = Duration.ofDays(1).toSeconds();
    // the organizations whose connected LLM assistants called a tool, from the span metrics Tempo derives from the
    // servers' invocation spans; %d is the window in seconds
    private static final String LLM_BUILDERS_QUERY = "sum by (kinotic_organization_id) (increase(traces_spanmetrics_calls_total{span_kind=\"SPAN_KIND_SERVER\", "
            + "kinotic_organization_id!=\"\", kinotic_participant_type=\"" + ParticipantConstants.PARTICIPANT_TYPE_DELEGATE
            + "\", kinotic_delegate_type=\"" + DelegateType.MCP_CLIENT.name() + "\"}[%ds])) > 0";

    private final FeatureFlagService featureFlagService;
    private final OrganizationActivityRepository activityRepository;
    private final OrganizationActivitySnapshotRepository snapshotRepository;
    private final MetaAdRepository metaAdRepository;
    private final UseReviewService reviewService;
    private final MimirClient mimirClient;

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
        Instant now = Instant.now();
        LocalDate today = now.atOffset(ZoneOffset.UTC).toLocalDate();
        LocalDate sinceDay = since.toInstant().atOffset(ZoneOffset.UTC).toLocalDate();
        // a day the time falls within is only partly at or after it
        LocalDate first = startOf(sinceDay).isBefore(since.toInstant()) ? sinceDay.plusDays(1) : sinceDay;
        Future<List<OrganizationActivity>> activities = CursorPaging.readAll(pageable -> activityRepository.search(null, null, null, pageable),
                                                                               SUMMARY_PAGE_SIZE, Sort.by(Order.asc("id")));
        Future<Map<LocalDate, Set<String>>> builtWithKin = reviewService.findOrganizationsByBuildDay(Date.from(startOf(first)));
        Future<Map<LocalDate, Set<String>>> builtWithLlm = findLlmBuildersByDay(first, today, now);
        return Future.all(activities, builtWithKin, builtWithLlm)
                     .map(v -> {
                         Map<LocalDate, Set<String>> buildersByDay = builtWithKin.result();
                         builtWithLlm.result().forEach((day, builders) -> buildersByDay.computeIfAbsent(day, d -> new HashSet<>())
                                                                                       .addAll(builders));
                         return trendOf(activities.result(), buildersByDay, today);
                     });
    }

    // the organizations whose connected LLM assistants called a tool on each UTC day from the first through today
    private Future<Map<LocalDate, Set<String>>> findLlmBuildersByDay(LocalDate first, LocalDate today, Instant now) {
        Map<LocalDate, Set<String>> ret = new HashMap<>();
        // a sample covers the window before it, so each past day is read at the midnight that ends it
        Future<Void> pastDays = first.isBefore(today)
                ? collectLlmBuilders(startOf(first.plusDays(1)), startOf(today), DAY_SECONDS, ret)
                : Future.succeededFuture();
        long secondsToday = Duration.between(startOf(today), now).toSeconds();
        // PromQL refuses an empty window
        Future<Void> soFarToday = !first.isAfter(today) && secondsToday > 0
                ? collectLlmBuilders(now, now, secondsToday, ret)
                : Future.succeededFuture();
        return Future.all(pastDays, soFarToday).map(v -> ret);
    }

    // evaluates the window before each midnight from start through end, or before the one instant both are
    private Future<Void> collectLlmBuilders(Instant start, Instant end, long windowSeconds, Map<LocalDate, Set<String>> buildersByDay) {
        return mimirClient.queryRange(TelemetryTenant.SYSTEM, LLM_BUILDERS_QUERY.formatted(windowSeconds),
                                      start.toEpochMilli(), end.toEpochMilli(), DAY_SECONDS)
                          .map(body -> {
                              for (Object entry : body.toJsonObject().getJsonObject("data").getJsonArray("result")) {
                                  JsonObject series = (JsonObject) entry;
                                  String organizationId = series.getJsonObject("metric").getString("kinotic_organization_id");
                                  for (Object sample : series.getJsonArray("values")) {
                                      // a midnight ends the day before it, so the day is that of the second before the sample
                                      long lastSecond = ((JsonArray) sample).getLong(0) - 1;
                                      LocalDate day = Instant.ofEpochSecond(lastSecond).atOffset(ZoneOffset.UTC).toLocalDate();
                                      buildersByDay.computeIfAbsent(day, d -> new HashSet<>()).add(organizationId);
                                  }
                              }
                              return null;
                          });
    }

    private static Instant startOf(LocalDate day) {
        return day.atStartOfDay(ZoneOffset.UTC).toInstant();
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

    // starts at the first day with a build: builds were not recorded on the days before Kinotic kept them, which
    // would read as days nobody built
    private static List<OrganizationActivityTrendPoint> trendOf(List<OrganizationActivity> activities,
                                                                Map<LocalDate, Set<String>> buildersByDay,
                                                                LocalDate today) {
        List<OrganizationActivityTrendPoint> ret = new ArrayList<>();
        LocalDate first = buildersByDay.keySet().stream().min(Comparator.naturalOrder()).orElse(null);
        if (first != null) {
            for (LocalDate day = first; !day.isAfter(today); day = day.plusDays(1)) {
                Date dayEnd = Date.from(startOf(day.plusDays(1)));
                Set<String> builders = buildersByDay.getOrDefault(day, Set.of());
                OrganizationActivityTrendPoint point = new OrganizationActivityTrendPoint().setDay(Date.from(startOf(day)));
                for (OrganizationActivity activity : activities) {
                    if (activity.getCreated() == null || activity.getCreated().before(dayEnd)) {
                        point.setOrganizationCount(point.getOrganizationCount() + 1);
                        if (builders.contains(activity.getId())) {
                            point.setActiveCount(point.getActiveCount() + 1);
                        }
                    }
                }
                ret.add(point);
            }
        }
        return ret;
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
