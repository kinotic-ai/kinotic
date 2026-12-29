package org.kinotic.managementserver.internal.api.services.meta;

import io.vertx.core.Future;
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
import org.kinotic.core.api.annotations.KinoticConsumer;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.management.api.config.MetaProperties;
import org.kinotic.management.api.model.deployment.ProjectPushEvent;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.managementserver.api.config.ManagementServerProperties;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Tells Meta's Conversions API how a new organization's founder came to build on Kinotic, while the system's
 * {@link FeatureFlag#KINOTIC_CLOUD} flag is on, {@code kinotic.managementServer.metaConversions.datasetId} and
 * {@code kinotic.managementApi.meta.accessToken} are set, and {@link MetaConversionPolicy} allows it for the visitor who signed up: a {@code Lead} event when
 * the organization is created, and a {@code CompleteRegistration} event at the organization's first push of its own code
 * to one of its projects' repositories, the push that starts its first deployment. The push of the starter template a
 * new repository is initialized with is not one. Both events carry the time, a portal page, the
 * IP address and user agent of the browser that signed up, and Meta's {@code _fbc} and {@code _fbp} cookies when that
 * browser had them; never a name, email address or phone number.
 * <p>
 * Reporting never holds up or fails a sign-up or a deployment: it is sent without waiting for an answer, and a
 * failure is only logged.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MetaConversionsReporter {

    private static final String SIGN_UP_EVENT_NAME = "Lead";
    private static final String FIRST_DEPLOYMENT_EVENT_NAME = "CompleteRegistration";
    private static final String SIGN_UP_PAGE = "/signup";
    private static final String FIRST_DEPLOYMENT_PAGE = "/onboarding";
    private static final long SEND_TIMEOUT_MS = 10_000;
    private static final int MAX_USER_AGENT_LENGTH = 1_000;

    private final ManagementServerProperties properties;
    private final KinoticManagementApiProperties managementApiProperties;
    private final KinoticDomainProperties domainProperties;
    private final FeatureFlagService featureFlagService;
    private final MetaSignUpAttributionRepository attributionRepository;
    private final ProjectRepository projectRepository;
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
     * Reports the sign-up that created {@code founder}'s organization as a {@code Lead}, with what the request's body
     * carries as {@code adAttribution}, and keeps what it told Meta for the organization's
     * {@code CompleteRegistration}. Returns at once; never throws.
     *
     * @param ctx     the request that completed the sign-up, whose user agent is reported
     * @param body    the request's JSON body
     * @param founder the organization's first user, just created
     */
    public void reportSignUp(RoutingContext ctx, JsonObject body, OrganizationParticipant founder) {
        if (webClient == null) {
            return;
        }
        String userAgent = ctx.request().getHeader("User-Agent");
        isKinoticCloud().onSuccess(cloud -> {
                            if (cloud) {
                                report(body, founder.getOrganizationId(), userAgent);
                            }
                        })
                        .onFailure(err -> log.warn("Could not read the {} flag, so a sign-up is not reported to Meta: {}",
                                                   FeatureFlag.KINOTIC_CLOUD, err.getMessage()));
    }

    private void report(JsonObject body, String organizationId, String userAgent) {
        try {
            AdAttribution attribution = AdAttribution.fromRequestBody(body);
            MetaConversionPolicy.Decision decision = MetaConversionPolicy.decide(attribution);
            if (decision == MetaConversionPolicy.Decision.SKIP) {
                log.debug("Not reporting a sign-up to Meta: the visitor's choice and location do not allow it");
                return;
            }
            MetaSignUpAttribution signUp = new MetaSignUpAttribution()
                    .setId(organizationId)
                    .setFbc(attribution.fbc())
                    .setFbp(attribution.fbp())
                    .setClientIp(attribution.clientIp())
                    .setUserAgent(userAgent != null && userAgent.length() > MAX_USER_AGENT_LENGTH
                                  ? userAgent.substring(0, MAX_USER_AGENT_LENGTH) : userAgent)
                    .setLimitedDataUse(decision == MetaConversionPolicy.Decision.SEND_LIMITED)
                    .setCreated(new Date());
            send(buildPayload(SIGN_UP_EVENT_NAME, SIGN_UP_PAGE, signUp, System.currentTimeMillis() / 1000));
            attributionRepository.save(signUp)
                                 .onFailure(err -> log.warn("Could not keep the sign-up of {} for its first deployment's report to Meta: {}",
                                                            signUp.getId(), err.getMessage()));
        } catch (Exception e) {
            log.warn("Could not report a sign-up to Meta: {}", e.getMessage());
        }
    }

    // A push starts the deployment of the commit pushed; the organization's first one is reported
    @KinoticConsumer
    void onPush(ProjectPushEvent event) {
        if (webClient == null) {
            return;
        }
        String organizationId = event.getOrganizationId();
        attributionRepository.findById(organizationId)
                             .compose(signUp -> signUp == null
                                     ? Future.<Void>succeededFuture()
                                     : projectRepository.findById(event.getProjectId(), organizationId)
                                                        .compose(project -> project == null || project.isStarterCommit(event.getCommitSha())
                                                                ? Future.<Void>succeededFuture()
                                                                : reportFirstDeployment(signUp)))
                             .onFailure(err -> log.warn("Could not report the first deployment of organization {} to Meta: {}",
                                                        organizationId, err.getMessage()));
    }

    private Future<Void> reportFirstDeployment(MetaSignUpAttribution signUp) {
        long eventTimeSeconds = System.currentTimeMillis() / 1000;
        // exactly one of the nodes that received the push spends the sign-up, while kinotic.cloud is off too, so only
        // the first push of the organization's own code can be reported; the flag is read after the spend, right before the send
        return attributionRepository.consume(signUp.getId())
                                    .compose(spent -> spent ? isKinoticCloud() : Future.succeededFuture(false))
                                    .map(report -> {
                                        if (report) {
                                            send(buildPayload(FIRST_DEPLOYMENT_EVENT_NAME, FIRST_DEPLOYMENT_PAGE, signUp, eventTimeSeconds));
                                        }
                                        return null;
                                    });
    }

    private Future<Boolean> isKinoticCloud() {
        return featureFlagService.isEnabled(ParticipantScope.SYSTEM, FeatureFlag.KINOTIC_CLOUD);
    }

    // The Conversions API request body for one event about the organization signUp names
    private JsonObject buildPayload(String eventName, String page, MetaSignUpAttribution signUp, long eventTimeSeconds) {
        JsonObject userData = new JsonObject();
        putIfPresent(userData, "client_ip_address", signUp.getClientIp());
        if (signUp.getUserAgent() != null && !signUp.getUserAgent().isBlank()) {
            userData.put("client_user_agent", signUp.getUserAgent());
        }
        putIfPresent(userData, "fbc", signUp.getFbc());
        putIfPresent(userData, "fbp", signUp.getFbp());

        JsonObject event = new JsonObject().put("event_name", eventName)
                                           .put("event_time", eventTimeSeconds)
                                           .put("event_id", signUp.getId())
                                           .put("action_source", "website")
                                           .put("user_data", userData);
        String portalBaseUrl = domainProperties.getDomain().getPortalBaseUrl();
        if (portalBaseUrl != null && !portalBaseUrl.isBlank()) {
            event.put("event_source_url", portalBaseUrl.replaceAll("/+$", "") + page);
        }
        if (signUp.isLimitedDataUse()) {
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
        MetaProperties meta = managementApiProperties.getManagementApi().getMeta();
        String eventName = payload.getJsonArray("data").getJsonObject(0).getString("event_name");
        // the URL carries the access token, so it is never logged
        String url = "https://graph.facebook.com/" + encode(meta.getApiVersion()) + "/" + encode(properties.getMetaConversions().getDatasetId())
                     + "/events?access_token=" + encode(meta.getAccessToken());
        // A JSON body goes out in one end(Buffer), as TurnstileVerifier's does, so the OpenTelemetry agent cannot
        // race the event loop writing the headers
        webClient.postAbs(url)
                 .timeout(SEND_TIMEOUT_MS)
                 .sendJsonObject(payload)
                 .onSuccess(response -> {
                     if (response.statusCode() == 200) {
                         log.debug("Reported a {} event to Meta", eventName);
                     } else {
                         JsonObject error = safeError(response.bodyAsString());
                         log.warn("Meta refused a {} event: HTTP {} {}", eventName, response.statusCode(),
                                  error != null ? error.encode() : "");
                     }
                 })
                 .onFailure(err -> log.warn("Could not report a {} event to Meta: {}", eventName, err.getMessage()));
    }

    private boolean isConfigured() {
        MetaProperties meta = managementApiProperties.getManagementApi().getMeta();
        return notBlank(properties.getMetaConversions().getDatasetId()) && notBlank(meta.getAccessToken()) && notBlank(meta.getApiVersion());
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
