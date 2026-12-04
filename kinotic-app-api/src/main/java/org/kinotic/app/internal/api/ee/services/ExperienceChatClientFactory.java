package org.kinotic.app.internal.api.ee.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import okhttp3.Interceptor;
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
import java.util.concurrent.TimeUnit;

/**
 * Builds the {@link ChatClient} the Kinotic assistant answers through, from the system's LLM configuration named
 * {@value #LLM_CONFIGURATION_NAME}, which a system user adds on the system console's LLM configurations page.
 */
@Component
@RequiredArgsConstructor
public class ExperienceChatClientFactory {

    static final String LLM_CONFIGURATION_NAME = "user-specific-experience";

    private static final int DEFAULT_MAX_TOKENS = 16_000;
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

    private volatile CachedClient cached;

    /**
     * @return a client for the configuration as it is now; one built earlier is reused while the configuration is
     * unchanged. Fails with {@link ExperienceUnavailableException} when there is no such configuration or it holds
     * no API key
     */
    public Future<ChatClient> chatClient() {
        return configurationRepository.findByName(LLM_CONFIGURATION_NAME).compose(configuration -> {
            if (configuration == null) {
                throw new ExperienceUnavailableException("Kinotic is not set up yet: no LLM configuration is named '"
                                                         + LLM_CONFIGURATION_NAME + "'");
            }
            Future<ChatClient> ret;
            CachedClient current = cached;
            if (current != null && current.matches(configuration)) {
                ret = Future.succeededFuture(current.client());
            } else {
                ret = apiKeyRepository.findById(configuration.getId()).map(apiKey -> {
                    if (apiKey == null) {
                        throw new ExperienceUnavailableException("Kinotic is not set up yet: the LLM configuration '"
                                                                 + LLM_CONFIGURATION_NAME + "' holds no API key");
                    }
                    ChatClient client = ChatClient.builder(chatModel(configuration, apiKey)).build();
                    cached = new CachedClient(configuration.getId(), configuration.getUpdated(), client);
                    return client;
                });
            }
            return ret;
        });
    }

    private static ChatModel chatModel(LlmConfiguration configuration, String apiKey) {
        int maxTokens = configuration.getMaxTokens() != null ? configuration.getMaxTokens() : DEFAULT_MAX_TOKENS;
        return switch (configuration.getProvider()) {
            case ANTHROPIC -> AnthropicChatModel.builder()
                    .httpClientBuilderCustomizer(http -> http.interceptor(IDLE_TIMEOUT_INTERCEPTOR))
                    .options(AnthropicChatOptions.builder()
                                     .apiKey(apiKey)
                                     .baseUrl(configuration.getEndpoint())
                                     .model(configuration.getModel())
                                     .maxTokens(maxTokens)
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
                                     .maxCompletionTokens(maxTokens)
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
