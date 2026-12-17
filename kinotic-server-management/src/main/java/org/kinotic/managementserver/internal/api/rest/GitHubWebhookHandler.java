package org.kinotic.managementserver.internal.api.rest;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.service.SuppliesGatewayRoutes;
import org.kinotic.management.api.config.GithubProperties;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.model.github.GitHubWebhookEvent;
import org.kinotic.management.api.services.github.GitHubWebhookProcessor;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * {@code POST /api/github/webhook}: HMAC-verifies the delivery, parses the JSON, and
 * hands a {@link GitHubWebhookEvent} to {@link GitHubWebhookProcessor}.
 * <p>
 * A delivery whose URL lacks the {@code key} query parameter, {@link GitHubWebhookProcessor#webhookUrlKey(String)},
 * is rejected with 401 before its body is read, and a body over 10 MiB with 413. HMAC verification is computed
 * against the raw bytes <strong>before</strong> any JSON decode — whitespace differences would invalidate
 * the signature. Compare is constant-time so the expected digest doesn't leak
 * through timing.
 * <p>
 * Always returns 204 quickly so GitHub doesn't redeliver. Any internal failure is
 * logged and dropped by the dispatch service.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubWebhookHandler implements SuppliesGatewayRoutes {

    private static final String HEADER_EVENT = "X-GitHub-Event";
    private static final String HEADER_DELIVERY = "X-GitHub-Delivery";
    private static final String HEADER_SIGNATURE = "X-Hub-Signature-256";
    // Gitea sends GitHub's headers too, and this one beside them; the delivery is verified with Gitea's own secret,
    // so the header can't relabel a GitHub delivery
    private static final String HEADER_GITEA_EVENT = "X-Gitea-Event";
    private static final String SIGNATURE_PREFIX = "sha256=";
    private static final String HMAC_ALGO = "HmacSHA256";

    private static final long WEBHOOK_BODY_LIMIT_BYTES = 10L * 1024 * 1024;

    private final Vertx vertx;
    private final GithubProperties githubProperties;
    private final GitHubWebhookProcessor webhookProcessor;

    public void mountRoutes(Router router) {
        // Both run ahead of the gateway's /api/* BodyHandler, whose 16 KiB limit would reject most deliveries with 413.
        // The key check is a route of its own because Vert.x refuses a BodyHandler after a user handler on one route.
        router.post(GitHubWebhookProcessor.WEBHOOK_PATH)
              .order(-2)
              .handler(this::requireUrlKey);
        router.post(GitHubWebhookProcessor.WEBHOOK_PATH)
              .order(-1)
              .handler(BodyHandler.create().setBodyLimit(WEBHOOK_BODY_LIMIT_BYTES))
              .handler(this::handleWebhook);
    }

    // The body is read only for a sender that knows the key, so no one else can make the server buffer one
    private void requireUrlKey(RoutingContext ctx) {
        String key = ctx.request().getParam(GitHubWebhookProcessor.WEBHOOK_KEY_PARAM);
        String webhookSecret = githubProperties.getWebhookSecret();
        if (key != null && webhookSecret != null
                && MessageDigest.isEqual(GitHubWebhookProcessor.webhookUrlKey(webhookSecret).getBytes(StandardCharsets.US_ASCII),
                                         key.getBytes(StandardCharsets.US_ASCII))) {
            ctx.next();
        } else {
            ctx.response().setStatusCode(401).end();
        }
    }

    private void handleWebhook(RoutingContext ctx) {
        String eventType = ctx.request().getHeader(HEADER_EVENT);
        String deliveryId = ctx.request().getHeader(HEADER_DELIVERY);
        String signature = ctx.request().getHeader(HEADER_SIGNATURE);

        if (eventType == null) {
            ctx.response().setStatusCode(400).end();
            return;
        }
        Buffer body = ctx.body().buffer();
        if (body == null) {
            ctx.response().setStatusCode(400).end();
            return;
        }

        // HMAC verification runs in executeBlocking so a 10 MiB payload doesn't pin
        // the event loop. ordered=false lets concurrent webhooks run in parallel.
        byte[] bodyBytes = body.getBytes();
        RepoHostType repoHost = ctx.request().getHeader(HEADER_GITEA_EVENT) != null ? RepoHostType.GITEA : RepoHostType.GITHUB;
        String webhookSecret = githubProperties.getWebhookSecret();
        String secret;
        // A missing secret stays null, which verifySignature rejects
        if (repoHost == RepoHostType.GITEA && webhookSecret != null) {
            secret = GitHubWebhookProcessor.giteaWebhookSecret(webhookSecret);
        } else {
            secret = webhookSecret;
        }
        Future<Boolean> verify = vertx.executeBlocking(
                () -> verifySignature(bodyBytes, secret, signature),
                false);
        verify.onComplete(ar -> {
            if (ar.failed() || !Boolean.TRUE.equals(ar.result())) {
                log.warn("Rejecting webhook {} {} — signature mismatch",
                         eventType, deliveryId);
                ctx.response().setStatusCode(401).end();
                return;
            }
            JsonObject payload;
            try {
                payload = body.toJsonObject();
            } catch (Exception e) {
                ctx.response().setStatusCode(400).end();
                return;
            }

            GitHubWebhookEvent event = buildEvent(eventType, deliveryId, repoHost, payload);
            // Ack first; processing is best-effort. GitHub's redelivery logic is based on
            // the HTTP response, not the downstream outcome.
            ctx.response().setStatusCode(204).end();

            log.trace("Processing webhook {} {} with payload {}", eventType, deliveryId, payload);

            webhookProcessor.process(event).onFailure(err ->
                    log.warn("Webhook processing failed for {} {}: {}",
                             eventType, deliveryId, err.getMessage()));
        });
    }

    /**
     * HMAC-SHA256 the raw body with the App's webhook secret and compare (constant-time)
     * against the {@code sha256=<hex>} signature GitHub sent in the header.
     */
    private boolean verifySignature(byte[] rawBody, String secret, String headerSignature) {
        if (rawBody == null || secret == null || secret.isEmpty()
                || headerSignature == null || !headerSignature.startsWith(SIGNATURE_PREFIX)) {
            return false;
        }
        String expectedHex;
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGO));
            expectedHex = HexFormat.of().formatHex(mac.doFinal(rawBody));
        } catch (Exception e) {
            return false;
        }
        String received = headerSignature.substring(SIGNATURE_PREFIX.length());
        return MessageDigest.isEqual(
                expectedHex.getBytes(StandardCharsets.US_ASCII),
                received.getBytes(StandardCharsets.US_ASCII));
    }

    private GitHubWebhookEvent buildEvent(String eventType,
                                          String deliveryId,
                                          RepoHostType repoHost,
                                          JsonObject payload) {
        JsonObject install = payload.getJsonObject("installation");
        Long installationId = install != null ? install.getLong("id") : null;
        JsonObject repo = payload.getJsonObject("repository");
        String repoFullName = repo != null ? repo.getString("full_name") : null;
        return new GitHubWebhookEvent()
                .setEventType(eventType)
                .setDeliveryId(deliveryId)
                .setInstallationId(installationId)
                .setRepoFullName(repoFullName)
                .setRepoHost(repoHost)
                .setPayload(payload);
    }
}
