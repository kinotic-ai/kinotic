package org.kinotic.managementserver.internal.api.services.meta;

import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.managementserver.api.config.ManagementServerProperties;
import org.kinotic.managementserver.api.config.MetaConversionsProperties;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Tells Meta's Conversions API that a new organization signed up, as one {@code CompleteRegistration} event, while the
 * system's {@link FeatureFlag#KINOTIC_CLOUD} flag is on, {@code kinotic.managementServer.metaConversions.*} names a
 * dataset and its access token, and {@link MetaConversionPolicy} allows it for the visitor. The event carries the time, the portal's sign-up page, the visitor's IP address and user agent, and Meta's
 * {@code _fbc} and {@code _fbp} cookies when the browser has them; never a name, email address or phone number.
 * <p>
 * Reporting never holds up or fails a sign-up: it is sent after the sign-up has succeeded, without waiting for an
 * answer, and a failure is only logged.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MetaConversionsReporter {

    private static final String EVENT_NAME = "CompleteRegistration";
    private static final long SEND_TIMEOUT_MS = 10_000;
    private static final int MAX_USER_AGENT_LENGTH = 1_000;

    private final ManagementServerProperties properties;
    private final KinoticDomainProperties domainProperties;
    private final FeatureFlagService featureFlagService;
    private final Vertx vertx;
    private WebClient webClient;

    @PostConstruct
    public void start() {
        if (isConfigured()) {
            webClient = WebClient.create(vertx, new WebClientOptions().setFollowRedirects(false));
        } else if (notBlank(properties.getMetaConversions().getDatasetId())) {
            log.warn("Meta conversions name a dataset without an access token; sign-ups will not be reported");
        }
    }

    @PreDestroy
    public void stop() {
        if (webClient != null) {
            webClient.close();
        }
    }

    /**
     * Reports the sign-up that created {@code founder}'s organization, with what the request's body carries as
     * {@code adAttribution}. Returns at once; never throws.
     *
     * @param ctx     the request that completed the sign-up, whose user agent is reported
     * @param body    the request's JSON body
     * @param founder the organization's first user, just created
     */
    public void reportCompleteRegistration(RoutingContext ctx, JsonObject body, Participant founder) {
        if (webClient == null) {
            return;
        }
        String userAgent = ctx.request().getHeader("User-Agent");
        featureFlagService.isEnabled(ParticipantScope.SYSTEM, FeatureFlag.KINOTIC_CLOUD)
                          .onSuccess(cloud -> {
                              if (cloud) {
                                  report(body, founder, userAgent);
                              }
                          })
                          .onFailure(err -> log.warn("Could not read the {} flag, so a sign-up is not reported to Meta: {}",
                                                     FeatureFlag.KINOTIC_CLOUD, err.getMessage()));
    }

    private void report(JsonObject body, Participant founder, String userAgent) {
        try {
            AdAttribution attribution = AdAttribution.fromRequestBody(body);
            MetaConversionPolicy.Decision decision = MetaConversionPolicy.decide(attribution);
            if (decision == MetaConversionPolicy.Decision.SKIP) {
                log.debug("Not reporting a sign-up to Meta: the visitor's choice and location do not allow it");
                return;
            }
            String eventId = founder instanceof OrganizationParticipant org ? org.getOrganizationId() : founder.getId();
            JsonObject payload = buildPayload(eventId, attribution, decision, userAgent, System.currentTimeMillis() / 1000);
            send(payload);
        } catch (Exception e) {
            log.warn("Could not report a sign-up to Meta: {}", e.getMessage());
        }
    }

    /** The Conversions API request body for one sign-up. Package-visible for its test. */
    JsonObject buildPayload(String eventId, AdAttribution attribution, MetaConversionPolicy.Decision decision,
                            String userAgent, long eventTimeSeconds) {
        JsonObject userData = new JsonObject();
        putIfPresent(userData, "client_ip_address", attribution.clientIp());
        if (userAgent != null && !userAgent.isBlank()) {
            userData.put("client_user_agent", userAgent.length() > MAX_USER_AGENT_LENGTH
                    ? userAgent.substring(0, MAX_USER_AGENT_LENGTH) : userAgent);
        }
        putIfPresent(userData, "fbc", attribution.fbc());
        putIfPresent(userData, "fbp", attribution.fbp());

        JsonObject event = new JsonObject().put("event_name", EVENT_NAME)
                                           .put("event_time", eventTimeSeconds)
                                           .put("event_id", eventId)
                                           .put("action_source", "website")
                                           .put("user_data", userData);
        String portalBaseUrl = domainProperties.getDomain().getPortalBaseUrl();
        if (portalBaseUrl != null && !portalBaseUrl.isBlank()) {
            event.put("event_source_url", portalBaseUrl.replaceAll("/+$", "") + "/signup");
        }
        if (decision == MetaConversionPolicy.Decision.SEND_LIMITED) {
            // country 0 and state 0 let Meta decide the visitor's location from their IP address
            event.put("data_processing_options", new JsonArray().add("LDU"))
                 .put("data_processing_options_country", 0)
                 .put("data_processing_options_state", 0);
        } else {
            event.put("data_processing_options", new JsonArray());
        }

        JsonObject ret = new JsonObject().put("data", new JsonArray().add(event));
        String testEventCode = properties.getMetaConversions().getTestEventCode();
        if (testEventCode != null && !testEventCode.isBlank()) {
            ret.put("test_event_code", testEventCode);
        }
        return ret;
    }

    private void send(JsonObject payload) {
        MetaConversionsProperties meta = properties.getMetaConversions();
        // the URL carries the access token, so it is never logged
        String url = "https://graph.facebook.com/" + encode(meta.getApiVersion()) + "/" + encode(meta.getDatasetId())
                     + "/events?access_token=" + encode(meta.getAccessToken());
        // A JSON body goes out in one end(Buffer), as TurnstileVerifier's does, so the OpenTelemetry agent cannot
        // race the event loop writing the headers
        webClient.postAbs(url)
                 .timeout(SEND_TIMEOUT_MS)
                 .sendJsonObject(payload)
                 .onSuccess(response -> {
                     if (response.statusCode() == 200) {
                         log.debug("Reported a sign-up to Meta");
                     } else {
                         JsonObject error = safeError(response.bodyAsString());
                         log.warn("Meta refused a sign-up event: HTTP {} {}", response.statusCode(), error != null ? error.encode() : "");
                     }
                 })
                 .onFailure(err -> log.warn("Could not report a sign-up to Meta: {}", err.getMessage()));
    }

    private boolean isConfigured() {
        MetaConversionsProperties meta = properties.getMetaConversions();
        return notBlank(meta.getDatasetId()) && notBlank(meta.getAccessToken()) && notBlank(meta.getApiVersion());
    }

    // only the error's message, type and code, which carry no token
    private static JsonObject safeError(String body) {
        JsonObject ret = null;
        try {
            JsonObject error = body != null ? new JsonObject(body).getJsonObject("error") : null;
            if (error != null) {
                ret = new JsonObject().put("message", error.getValue("message"))
                                      .put("type", error.getValue("type"))
                                      .put("code", error.getValue("code"));
            }
        } catch (Exception ignored) {
            // an unreadable body is left out of the log
        }
        return ret;
    }

    private static void putIfPresent(JsonObject json, String key, String value) {
        if (value != null) {
            json.put(key, value);
        }
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
