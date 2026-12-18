package org.kinotic.domain.api.ee.services.use;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UsePreference;
import org.springframework.core.io.ClassPathResource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * The conversations and preferences of a published User Specific Experience service, for the user who calls it.
 * A service of a scope says who its caller is, whether the experience is offered to them, and what answers their
 * turns; every call here acts for that caller alone and fails while the experience is not offered to them.
 *
 * @param <P> the participants the service is called by
 */
@RequiredArgsConstructor
public abstract class AbstractUseService<P extends ScopedParticipant> {

    private final UseConversationService conversationService;
    private final UsePreferenceService preferenceService;

    /**
     * @return the participant making the current call
     */
    protected abstract P caller();

    /**
     * @return a future that fails with {@link UseUnavailableException} while the experience is not offered to the caller
     */
    protected abstract Future<Void> requireOffered(P caller);

    /**
     * @return the model, the prompt and the tools a turn of the caller's conversation is answered with
     */
    protected abstract Future<UseAssistant> assistantFor(P caller, UseConversation conversation);

    public Future<UseConversation> createConversation() {
        P caller = caller();
        return requireOffered(caller)
                .compose(v -> conversationService.createConversation(caller, caller.getScope().applicationId()));
    }

    public Future<Page<UseConversation>> findConversations(Pageable pageable) {
        P caller = caller();
        return requireOffered(caller).compose(v -> conversationService.findConversations(caller, pageable));
    }

    public Future<UseConversation> findConversation(String conversationId) {
        P caller = caller();
        return requireOffered(caller).compose(v -> conversationService.requireOwned(caller, conversationId));
    }

    public Future<Void> deleteConversation(String conversationId) {
        P caller = caller();
        return requireOffered(caller).compose(v -> conversationService.deleteConversation(caller, conversationId));
    }

    public Flux<UseEvent> chat(String conversationId, String message) {
        P caller = caller();
        return Mono.fromCompletionStage(() -> requireOffered(caller).toCompletionStage())
                   .thenMany(Flux.defer(() -> conversationService.chat(caller, conversationId, message,
                                                                       conversation -> assistantFor(caller, conversation))))
                   .onErrorResume(e -> UseConversationService.failure(conversationId, e));
    }

    public Flux<UseEvent> followRunningTurn(String conversationId) {
        P caller = caller();
        return Mono.fromCompletionStage(() -> requireOffered(caller).toCompletionStage())
                   .thenMany(Flux.defer(() -> conversationService.followRunningTurn(caller, conversationId)))
                   .onErrorResume(e -> UseConversationService.failure(conversationId, e));
    }

    public Flux<UseEvent> decideApproval(String conversationId, String approvalId, boolean approved) {
        P caller = caller();
        return Mono.fromCompletionStage(() -> requireOffered(caller).toCompletionStage())
                   .thenMany(Flux.defer(() -> conversationService.decideApproval(caller, conversationId, approvalId, approved,
                                                                                 conversation -> assistantFor(caller, conversation))))
                   .onErrorResume(e -> UseConversationService.failure(conversationId, e));
    }

    public Future<List<UsePreference>> findPreferences() {
        P caller = caller();
        return requireOffered(caller).compose(v -> preferenceService.findPreferences(caller));
    }

    public Future<UsePreference> savePreference(String text) {
        P caller = caller();
        return requireOffered(caller).compose(v -> preferenceService.savePreference(caller, text));
    }

    public Future<Void> deletePreference(String preferenceId) {
        P caller = caller();
        return requireOffered(caller).compose(v -> preferenceService.deletePreference(caller, preferenceId));
    }

    /**
     * @param resource the classpath location of a system prompt
     * @return the prompt's text
     */
    protected static String readPrompt(String resource) {
        try {
            return new ClassPathResource(resource).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read " + resource, e);
        }
    }
}
