package org.kinotic.domain.api.ee.services.use;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.ee.repositories.UseTurnUsageRepository;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseTurnUsage;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Keeps what each chat turn used of the model, and holds a user to the installation's daily message limit.
 */
@Component
@RequiredArgsConstructor
public class UseUsageService {

    private static final Duration LIMIT_WINDOW = Duration.ofHours(24);

    private final UseTurnUsageRepository usageRepository;
    private final KinoticDomainProperties properties;

    /**
     * Records that the user starts a turn of the conversation.
     *
     * @return the turn's record, for {@link #recordUsage} to complete; fails with
     * {@link UseUnavailableException} when the user has sent the organization's assistant as many messages in the
     * last 24 hours as the installation's daily message limit allows
     */
    public Future<UseTurnUsage> startTurn(ScopedParticipant participant, UseConversation conversation) {
        Integer limit = properties.getDomain().getUse().getDailyMessageLimit();
        Instant now = Instant.now();
        Future<Void> admitted;
        if (limit == null) {
            admitted = Future.succeededFuture();
        } else {
            admitted = usageRepository.countForOwnerSince(conversation.getOrganizationId(), participant.getId(),
                                                          now.minus(LIMIT_WINDOW))
                                      .map(sent -> {
                                          if (sent >= limit) {
                                              throw new UseUnavailableException(
                                                      "You have reached the limit of " + limit + " messages to Kin in 24 hours."
                                                      + " Try again later.");
                                          }
                                          return null;
                                      });
        }
        UseTurnUsage usage = new UseTurnUsage()
                .setId(UUID.randomUUID().toString())
                .setOrganizationId(conversation.getOrganizationId())
                .setApplicationId(conversation.getApplicationId())
                .setOwnerId(participant.getId())
                .setConversationId(conversation.getId())
                .setStarted(Date.from(now));
        // refreshed before the turn runs, so the user's next message is counted against this one
        return admitted.compose(v -> usageRepository.createSync(usage, usage.getOrganizationId()));
    }

    /**
     * Completes the turn's record with the model that answered the turn and the tokens the turn used.
     */
    public Future<Void> recordUsage(UseTurnUsage usage, UseTurn turn) {
        usage.setModel(turn.getModel())
             .setInputTokens(turn.getInputTokens())
             .setOutputTokens(turn.getOutputTokens())
             .setCacheReadTokens(turn.getCacheReadTokens())
             .setCacheWriteTokens(turn.getCacheWriteTokens());
        return usageRepository.save(usage, usage.getOrganizationId()).mapEmpty();
    }
}
