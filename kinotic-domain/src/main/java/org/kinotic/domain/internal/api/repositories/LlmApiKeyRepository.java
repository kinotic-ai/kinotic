package org.kinotic.domain.internal.api.repositories;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.domain.api.model.llm.LlmConfiguration;
import org.kinotic.domain.api.services.SecretStorageService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;

/**
 * Holds the API key each {@link LlmConfiguration} calls its provider with, in the system's scope of the secret
 * storage, under the configuration's id.
 */
@Component
@RequiredArgsConstructor
public class LlmApiKeyRepository {

    // no organization can take the system's id, so the API keys never share a secret scope with an organization's
    private static final String SECRET_SCOPE = DomainUtil.SYSTEM_ID;

    private final SecretStorageService secretStorageService;

    /** The key held for the configuration {@code configurationId}, or {@code null} when none is held. */
    public Future<String> findById(String configurationId) {
        return secretStorageService.getSecret(SECRET_SCOPE, configurationId);
    }

    /** Makes {@code apiKey} the key held for the configuration {@code configurationId}. */
    public Future<Void> save(String configurationId, String apiKey) {
        return secretStorageService.setSecret(SECRET_SCOPE, configurationId, apiKey);
    }

    /** Deletes the key held for the configuration {@code configurationId}. */
    public Future<Void> deleteById(String configurationId) {
        return secretStorageService.deleteSecret(SECRET_SCOPE, configurationId);
    }
}
