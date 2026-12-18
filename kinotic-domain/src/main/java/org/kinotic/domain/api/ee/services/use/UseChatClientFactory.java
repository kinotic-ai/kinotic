package org.kinotic.domain.api.ee.services.use;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import okhttp3.Interceptor;
import org.kinotic.domain.api.ee.exceptions.UseUnavailableException;
import org.kinotic.domain.api.model.llm.LlmConfiguration;
import org.kinotic.domain.internal.api.repositories.LlmApiKeyRepository;
import org.kinotic.domain.internal.api.repositories.LlmConfigurationRepository;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Date;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

/**
 * Builds the {@link ChatClient}s Kin answers through, from the system's LLM configurations, which a system user
 * adds on the system console's LLM configurations page. Kin answers through the one named
 * {@value #LLM_CONFIGURATION_NAME}.
 */
@Component
@RequiredArgsConstructor
public class UseChatClientFactory {

    public static final String LLM_CONFIGURATION_NAME = "user-specific-experience";

    private static final int ANTHROPIC_DEFAULT_MAX_TOKENS = 32_000;
    // OpenAI rejects a call that asks for more output than its model gives, and several give 16,384 tokens
    private static final int OPENAI_DEFAULT_MAX_TOKENS = 16_000;
    // the providers' clients end a call at 60 seconds by default, yet a long response streams for minutes; a zero
    // timeout lets the call run until the provider ends it
    private static final Duration NO_TIMEOUT = Duration.ZERO;
    // a response streams its tokens as they are generated, so one that sends nothing for this long has lost its
    // connection or its server, and its call fails rather than holding the turn open
    private static final Duration IDLE_TIMEOUT = Duration.ofMinutes(5);
    // each step of a turn sends the whole prompt again, so Anthropic caches it up to the last message and tool result,
    // and the next step reads that prefix from the cache instead of processing it again
    private static final AnthropicCacheOptions PROMPT_CACHING = AnthropicCacheOptions.builder()
                                                                                    .strategy(AnthropicCacheStrategy.CONVERSATION_HISTORY)
                                                                                    .cacheToolResults(true)
                                                                                    .build();
    // set on each call's chain, since the providers' clients apply NO_TIMEOUT as the read timeout of every call
    private static final Interceptor IDLE_TIMEOUT_INTERCEPTOR =
            chain -> chain.withReadTimeout((int) IDLE_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS).proceed(chain.request());

    private final LlmConfigurationRepository configurationRepository;
    private final LlmApiKeyRepository apiKeyRepository;

    // the client last built for each configuration, by the configuration's name
    private final ConcurrentMap<String, CachedClient> cached = new ConcurrentHashMap<>();

    /**
     * @return a client for the configuration named {@value #LLM_CONFIGURATION_NAME} as it is now; one built earlier
     * is reused while the configuration is unchanged. Fails with {@link UseUnavailableException} when there is no
     * such configuration or it holds no API key
     */
    public Future<ChatClient> chatClient() {
        return findChatClient(LLM_CONFIGURATION_NAME).map(client -> {
            if (client == null) {
                throw new UseUnavailableException("Kin is not set up yet: no LLM configuration is named '"
                                                         + LLM_CONFIGURATION_NAME + "'");
            }
            return client;
        });
    }

    /**
     * @param configurationName the name of an LLM configuration of the system
     * @return a client for the configuration as it is now, or null when the system has no configuration of that
     * name; one built earlier is reused while the configuration is unchanged. Fails with
     * {@link UseUnavailableException} when the configuration holds no API key
     */
    public Future<ChatClient> findChatClient(String configurationName) {
        return configurationRepository.findByName(configurationName).compose(configuration -> {
            Future<ChatClient> ret;
            CachedClient current = cached.get(configurationName);
            if (configuration == null) {
                ret = Future.succeededFuture(null);
            } else if (current != null && current.matches(configuration)) {
                ret = Future.succeededFuture(current.client());
            } else {
                ret = apiKeyRepository.findById(configuration.getId()).map(apiKey -> {
                    if (apiKey == null) {
                        throw new UseUnavailableException("Kin is not set up yet: the LLM configuration '"
                                                                 + configurationName + "' holds no API key");
                    }
                    ChatClient client = ChatClient.builder(chatModel(configuration, apiKey)).build();
                    cached.put(configurationName, new CachedClient(configuration.getId(), configuration.getUpdated(), client));
                    return client;
                });
            }
            return ret;
        });
    }

    private static ChatModel chatModel(LlmConfiguration configuration, String apiKey) {
        return switch (configuration.getProvider()) {
            case ANTHROPIC -> AnthropicChatModel.builder()
                    .httpClientBuilderCustomizer(http -> http.interceptor(IDLE_TIMEOUT_INTERCEPTOR))
                    .options(AnthropicChatOptions.builder()
                                     .apiKey(apiKey)
                                     .baseUrl(configuration.getEndpoint())
                                     .model(configuration.getModel())
                                     .maxTokens(Objects.requireNonNullElse(configuration.getMaxTokens(), ANTHROPIC_DEFAULT_MAX_TOKENS))
                                     .temperature(configuration.getTemperature())
                                     .timeout(NO_TIMEOUT)
                                     .cacheOptions(PROMPT_CACHING)
                                     .build())
                    .build();
            case OPENAI -> OpenAiChatModel.builder()
                    .httpClientBuilderCustomizer(http -> http.interceptor(IDLE_TIMEOUT_INTERCEPTOR))
                    .options(OpenAiChatOptions.builder()
                                     .apiKey(apiKey)
                                     .baseUrl(configuration.getEndpoint())
                                     .model(configuration.getModel())
                                     .maxCompletionTokens(Objects.requireNonNullElse(configuration.getMaxTokens(), OPENAI_DEFAULT_MAX_TOKENS))
                                     .temperature(configuration.getTemperature())
                                     .timeout(NO_TIMEOUT)
                                     .build())
                    .build();
        };
    }

    private record CachedClient(String configurationId, Date updated, ChatClient client) {

        boolean matches(LlmConfiguration configuration) {
            return configurationId.equals(configuration.getId())
                   && updated != null && updated.equals(configuration.getUpdated());
        }
    }
}
