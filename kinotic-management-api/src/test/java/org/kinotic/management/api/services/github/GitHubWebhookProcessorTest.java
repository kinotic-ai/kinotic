package org.kinotic.management.api.services.github;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GitHubWebhookProcessorTest {

    @Test
    void theWebhookUrlKeyIsWhatTheDocumentedOpensslCommandPrints() {
        // printf %s webhook-url-key | openssl dgst -sha256 -hmac test-secret
        assertEquals("5596440c23acbcbe6cecf74724f1af83b8567928f5f7ffc9fb6c70773e42ee80",
                     GitHubWebhookProcessor.webhookUrlKey("test-secret"));
    }
}
