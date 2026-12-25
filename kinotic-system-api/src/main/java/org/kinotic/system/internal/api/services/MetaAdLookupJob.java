package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.HttpResponse;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.crud.Order;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.management.api.config.MetaProperties;
import org.kinotic.system.api.model.MetaAd;
import org.kinotic.system.api.model.OrganizationActivity;
import org.kinotic.system.internal.api.repositories.MetaAdRepository;
import org.kinotic.system.internal.api.repositories.OrganizationActivityRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * The hourly lookup of the ads that brought founders to Kinotic as a system job. A run asks Meta for the name, ad set
 * and campaign of each ad an {@link OrganizationActivity} names by id and keeps them as a {@link MetaAd}, once per ad.
 * An id Meta knows no ad by is logged and asked for again on the next run. A run asks nothing while
 * {@code kinotic.managementApi.meta.accessToken} is unset, and fails when Meta refuses the token or cannot be reached.
 * An operator can run it ahead of the schedule.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MetaAdLookupJob {

    private static final String API_HOST = "graph.facebook.com";
    private static final String AD_FIELDS = "name,adset{name},campaign{id,name}";
    // Meta's code for an id that names nothing the token can read, or an object without the fields of an ad
    private static final int INVALID_PARAMETER = 100;
    private static final int ACTIVITY_PAGE_SIZE = 500;
    private static final long REQUEST_TIMEOUT_MS = 30_000;
    // the id comes from the link a visitor followed, which anyone can write, and becomes a path of the request
    private static final Pattern AD_ID = Pattern.compile("[0-9]{1,30}");

    private final KinoticManagementApiProperties properties;
    private final OrganizationActivityRepository activityRepository;
    private final MetaAdRepository adRepository;
    private final Vertx vertx;
    private WebClient webClient;

    @PostConstruct
    public void start() {
        webClient = WebClient.create(vertx, new WebClientOptions().setDefaultHost(API_HOST)
                                                                  .setDefaultPort(443)
                                                                  .setSsl(true)
                                                                  .setFollowRedirects(false));
    }

    @PreDestroy
    public void stop() {
        webClient.close();
    }

    @Bean
    public JobDefinition metaAdLookup() {
        return JobDefinition.create("Asks Meta for the names of the ads that brought founders to Kinotic")
                            .name("meta-ad-lookup")
                            .version("1")
                            .every(Duration.ofHours(1))
                            .task(Tasks.fromCallable("Look up the ads not yet known", this::lookUp));
    }

    /** Completes with the number of ads found. */
    private Future<Long> lookUp() {
        MetaProperties meta = properties.getManagementApi().getMeta();
        if (meta.getAccessToken() == null || meta.getAccessToken().isBlank()) {
            return Future.succeededFuture(0L);
        }
        AtomicLong found = new AtomicLong();
        return findUnknownAdIds().compose(adIds -> {
            Future<Void> lookups = Future.succeededFuture();
            for (String adId : adIds) {
                lookups = lookups.compose(v -> lookUp(adId, meta, found));
            }
            return lookups;
        }).map(v -> found.get());
    }

    private Future<Set<String>> findUnknownAdIds() {
        Set<String> adIds = new HashSet<>();
        return CursorPaging.forEachPage(pageable -> activityRepository.search(null, null, null, pageable),
                                        ACTIVITY_PAGE_SIZE, Sort.by(Order.asc("id")),
                                        activities -> {
                                            for (OrganizationActivity activity : activities) {
                                                String adId = activity.getMetaAdClick() != null ? activity.getMetaAdClick().getAdId() : null;
                                                if (adId != null && AD_ID.matcher(adId).matches()) {
                                                    adIds.add(adId);
                                                }
                                            }
                                            return Future.succeededFuture();
                                        })
                           // a multi-get refuses an empty list of ids
                           .compose(v -> adIds.isEmpty() ? Future.succeededFuture(adIds) : adRepository.findAllById(adIds).map(known -> {
                               known.forEach(ad -> adIds.remove(ad.getId()));
                               return adIds;
                           }));
    }

    private Future<Void> lookUp(String adId, MetaProperties meta, AtomicLong found) {
        return webClient.get("/" + meta.getApiVersion() + "/" + adId)
                        .addQueryParam("fields", AD_FIELDS)
                        .timeout(REQUEST_TIMEOUT_MS)
                        .bearerTokenAuthentication(meta.getAccessToken())
                        .send()
                        .compose(response -> {
                            Future<Void> ret;
                            if (response.statusCode() == 200) {
                                ret = adRepository.save(toAd(adId, response.bodyAsJsonObject()))
                                                  .onSuccess(ad -> found.incrementAndGet())
                                                  .mapEmpty();
                            } else if (isUnknownAd(response)) {
                                log.warn("Meta knows no ad {} that the access token can read", adId);
                                ret = Future.succeededFuture();
                            } else {
                                ret = Future.failedFuture("Meta answered the lookup of ad " + adId + " with HTTP "
                                                          + response.statusCode() + ": " + response.bodyAsString());
                            }
                            return ret;
                        });
    }

    private static boolean isUnknownAd(HttpResponse<Buffer> response) {
        return response.statusCode() == 400
               && response.bodyAsJsonObject().getJsonObject("error", new JsonObject()).getInteger("code", 0) == INVALID_PARAMETER;
    }

    private static MetaAd toAd(String adId, JsonObject body) {
        JsonObject campaign = body.getJsonObject("campaign", new JsonObject());
        return new MetaAd().setId(adId)
                           .setName(body.getString("name"))
                           .setAdSetName(body.getJsonObject("adset", new JsonObject()).getString("name"))
                           .setCampaignId(campaign.getString("id"))
                           .setCampaignName(campaign.getString("name"));
    }
}
