package org.kinotic.management.api.services.github;

import io.vertx.core.Future;
import org.kinotic.management.api.model.deployment.ProjectPushEvent;
import org.kinotic.management.api.model.github.GitHubWebhookEvent;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

/**
 * Internal-only service the gateway's webhook handler calls after HMAC verification.
 * Resolves the delivery to a Kinotic Project, mutates installation state for management
 * events, and publishes a {@link ProjectPushEvent} per backing project to every node consuming
 * it for a push to the repository's default branch.
 * <p>
 * Not {@code @Publish}ed — {@link #process(GitHubWebhookEvent)} may only ever be called by the
 * gateway's webhook handler, in-process.
 */
public interface GitHubWebhookProcessor {

    /**
     * The management server's route a repository host delivers its webhooks to: the system's GitHub App, or each
     * repository's push webhook when Gitea hosts the repositories.
     */
    String WEBHOOK_PATH = "/api/github/webhook";

    /**
     * The query parameter of {@link #WEBHOOK_PATH} that carries {@link #webhookUrlKey(String)}.
     */
    String WEBHOOK_KEY_PARAM = "key";

    /**
     * The secret the system's Gitea repositories sign their push webhooks with, derived from
     * {@code kinotic.managementApi.github.webhookSecret}, so a delivery signed for one host never verifies as the
     * other's.
     *
     * @param webhookSecret the GitHub App's webhook secret
     * @return the Gitea webhook secret, as hex
     */
    static String giteaWebhookSecret(String webhookSecret) {
        return hmacHex(webhookSecret, "gitea-webhook");
    }

    /**
     * The key a webhook URL carries in its {@value #WEBHOOK_KEY_PARAM} query parameter, derived from
     * {@code kinotic.managementApi.github.webhookSecret}. A delivery whose URL lacks it is refused before its body
     * is read.
     *
     * @param webhookSecret the GitHub App's webhook secret
     * @return the webhook URL key, as hex
     */
    static String webhookUrlKey(String webhookSecret) {
        return hmacHex(webhookSecret, "webhook-url-key");
    }

    private static String hmacHex(String key, String message) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(message.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is unavailable", e);
        }
    }

    /**
     * Processes one verified GitHub delivery. Always completes successfully (never
     * failed) so the gateway can return 204 quickly even when downstream resolution
     * can't find a backing project. There is no platform-side delivery dedup —
     * GitHub may redeliver, and consumers must be idempotent.
     */
    Future<Void> process(GitHubWebhookEvent event);
}
