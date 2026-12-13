package org.kinotic.app.internal.api.ee.services;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.app.api.model.use.UseEvent;
import org.kinotic.app.api.model.use.UseViewInfo;
import org.kinotic.app.api.model.use.UseEventType;
import org.kinotic.domain.api.model.use.UseMessage;
import org.kinotic.domain.api.model.use.UseMessageRole;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.app.api.services.UseService;
import org.kinotic.domain.api.ee.repositories.UseConversationRepository;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.services.EntitlementService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import reactor.core.publisher.ConnectableFlux;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultUseService implements UseService {

    private static final String SYSTEM_PROMPT_RESOURCE = "prompts/user-experience.md";
    private static final String TURN_RUNNING = "Kinotic is still working on your last message";
    private static final String TURN_FAILED = "Something went wrong. Please try again.";
    private static final String NO_CONVERSATION = "This conversation no longer exists";
    // the most recent messages of the conversation a turn sends the model
    private static final int MAX_HISTORY_MESSAGES = 40;
    private static final int MAX_TITLE_LENGTH = 80;
    private static final int REPLY_SAVE_RETRIES = 4;
    private static final Duration REPLY_SAVE_FIRST_BACKOFF = Duration.ofMillis(500);
    private static final String PREFERENCES_INTRODUCTION =
            "The user asked you to remember these preferences. Follow them unless this conversation says otherwise:\n";

    private final SecurityContext securityContext;
    private final ApplicationRepository applicationRepository;
    private final EntitlementService entitlementService;
    private final UseConversationRepository conversationRepository;
    private final UseChatClientFactory chatClientFactory;
    private final UseToolCatalog toolCatalog;
    private final UseViewService viewService;
    private final UsePreferenceService preferenceService;
    private final OpenTelemetry openTelemetry;
    private final Vertx vertx;

    private final SystemMessage systemMessage = new SystemMessage(loadSystemPrompt());
    private Tracer tracer;
    // each conversation's running turn, by conversationKey
    private final ConcurrentMap<String, UseTurn> runningTurns = new ConcurrentHashMap<>();

    @PostConstruct
    void init() {
        tracer = openTelemetry.getTracer("org.kinotic.app.use");
    }

    @Override
    public Future<UseConversation> createConversation() {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> {
            Date now = new Date();
            UseConversation conversation = new UseConversation()
                    .setId(UUID.randomUUID().toString())
                    .setOrganizationId(participant.getOrganizationId())
                    .setApplicationId(participant.getApplicationId())
                    .setOwnerId(participant.getId())
                    .setCreated(now)
                    .setUpdated(now);
            // refreshed before returning, since the chat lists the user's conversations right after starting one
            return conversationRepository.createSync(conversation, participant.getOrganizationId());
        });
    }

    @Override
    public Future<Page<UseConversation>> findConversations(Pageable pageable) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant)
                .compose(application -> conversationRepository.findAllForOwner(new ApplicationKey(participant.getOrganizationId(),
                                                                                                  participant.getApplicationId()),
                                                                               participant.getId(),
                                                                               pageable));
    }

    @Override
    public Future<UseConversation> findConversation(String conversationId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> requireOwned(participant, conversationId));
    }

    @Override
    public Future<Void> deleteConversation(String conversationId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant)
                .compose(application -> requireOwned(participant, conversationId))
                .compose(conversation -> {
                    if (runningTurns.containsKey(conversationKey(conversation))) {
                        throw new IllegalStateException(TURN_RUNNING + "; delete the conversation once it is done");
                    }
                    return conversationRepository.deleteByIdSync(conversation.getId(), conversation.getOrganizationId());
                });
    }

    @Override
    public Future<Page<UseViewInfo>> findViews(Pageable pageable) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.findViews(participant, pageable));
    }

    @Override
    public Future<UseViewInfo> findView(String viewId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.findOwned(participant, viewId))
                                          .map(view -> view != null ? UseViewService.describe(view) : null);
    }

    @Override
    public Future<Void> pinView(String viewId, boolean pinned) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.pinView(participant, viewId, pinned));
    }

    @Override
    public Future<Void> deleteView(String viewId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.deleteView(participant, viewId));
    }

    @Override
    public Future<UseViewInfo> restoreViewVersion(String viewId, long version) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.restoreVersion(participant, viewId, version))
                                          .map(UseViewService::describe);
    }

    @Override
    public Future<List<UsePreference>> findPreferences() {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> preferenceService.findPreferences(participant));
    }

    @Override
    public Future<UsePreference> savePreference(String text) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> preferenceService.savePreference(participant, text));
    }

    @Override
    public Future<Void> deletePreference(String preferenceId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> preferenceService.deletePreference(participant, preferenceId));
    }

    @Override
    public Flux<UseEvent> chat(String conversationId, String message) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        Flux<UseEvent> ret;
        if (StringUtils.isBlank(message)) {
            ret = Flux.just(UseEvent.error("The message is empty"));
        } else {
            // the turn starts when the stream is subscribed, so a stream never subscribed starts nothing
            ret = Mono.fromCompletionStage(() -> requireOffered(participant)
                              .compose(application -> requireOwned(participant, conversationId))
                              .toCompletionStage())
                      .flatMapMany(conversation -> startTurn(participant, conversation, message))
                      .onErrorResume(e -> failure(conversationId, e));
        }
        return ret;
    }

    @Override
    public Flux<UseEvent> followRunningTurn(String conversationId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return Mono.fromCompletionStage(() -> requireOffered(participant)
                           .compose(application -> requireOwned(participant, conversationId))
                           .toCompletionStage())
                   .flatMapMany(conversation -> {
                       UseTurn turn = runningTurns.get(conversationKey(conversation));
                       return turn != null ? turn.getEvents() : Flux.<UseEvent>empty();
                   })
                   .onErrorResume(e -> failure(conversationId, e));
    }

    @Override
    public Future<Void> decideApproval(String conversationId, String approvalId, boolean approved) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        Validate.notBlank(approvalId, "approvalId is required");
        return requireOffered(participant)
                .compose(application -> requireOwned(participant, conversationId))
                .map(conversation -> {
                    UseTurn turn = runningTurns.get(conversationKey(conversation));
                    Validate.validState(turn != null && turn.decide(approvalId, approved),
                                        "Kinotic is no longer waiting on this decision");
                    return null;
                });
    }

    // the participant's application, failing unless it offers the User Specific Experience and the license turns it on now
    private Future<Application> requireOffered(ApplicationParticipant participant) {
        return applicationRepository.requireById(participant.getApplicationId(), participant.getOrganizationId())
                                    .map(application -> {
                                        if (!application.isUseEnabled()) {
                                            throw new UseUnavailableException(
                                                    "This application does not offer the User Specific Experience");
                                        }
                                        if (!entitlementService.allows(EnterpriseFeature.USER_SPECIFIC_EXPERIENCE)) {
                                            throw new UseUnavailableException(
                                                    "The User Specific Experience needs a Kinotic Enterprise License that turns on "
                                                    + EnterpriseFeature.USER_SPECIFIC_EXPERIENCE);
                                        }
                                        return application;
                                    });
    }

    // the conversation, failing unless the participant started it in the application they are signed in to
    private Future<UseConversation> requireOwned(ApplicationParticipant participant, String conversationId) {
        Validate.notBlank(conversationId, "conversationId is required");
        return conversationRepository.findById(conversationId, participant.getOrganizationId())
                                     .map(conversation -> {
                                         if (conversation == null
                                             || !participant.getApplicationId().equals(conversation.getApplicationId())
                                             || !participant.getId().equals(conversation.getOwnerId())) {
                                             throw new UseUnavailableException(NO_CONVERSATION);
                                         }
                                         return conversation;
                                     });
    }

    private Flux<UseEvent> startTurn(ApplicationParticipant participant, UseConversation conversation, String message) {
        List<UseMessage> messages = conversation.getMessages();
        UseMessage last = messages.isEmpty() ? null : messages.getLast();
        // a turn that failed recorded its message and no reply, so the same message sent again is that turn retried
        if (last == null || last.getRole() != UseMessageRole.USER || !message.equals(last.getText())) {
            messages.add(new UseMessage(UseMessageRole.USER, message, List.of()));
        }
        if (conversation.getTitle() == null) {
            conversation.setTitle(StringUtils.abbreviate(message.strip(), MAX_TITLE_LENGTH));
        }
        StringBuilder reply = new StringBuilder();
        // a view the turn changed more than once is shown once, where it was first shown
        Set<String> viewIds = new LinkedHashSet<>();
        AtomicBoolean stepSinceText = new AtomicBoolean();
        String key = conversationKey(conversation);
        UseTurn turn = new UseTurn(participant, conversation.getId(), tracer, vertx);
        ApplicationKey application = new ApplicationKey(participant.getOrganizationId(), participant.getApplicationId());
        Flux<UseEvent> answer =
                Mono.fromCompletionStage(() -> save(conversation)
                            .compose(saved -> Future.all(chatClientFactory.chatClient(), toolCatalog.findTools(application),
                                                          preferenceService.findPreferences(participant)))
                            .toCompletionStage())
                    .flatMapMany(found -> found.<ChatClient>resultAt(0)
                                               .prompt()
                                               .messages(promptFor(conversation, found.resultAt(2)))
                                               .tools(found.<List<UseTool>>resultAt(1).toArray())
                                               .advisors(new UseToolAdvisor(turn, found.resultAt(1)))
                                               .stream()
                                               .content())
                    .map(UseEvent::text)
                    .onErrorResume(e -> {
                        turn.recordFailure(e.getClass().getSimpleName());
                        return failure(conversation.getId(), e);
                    })
                    // the tool events end with the answer, so the merged turn completes with it
                    .doFinally(signal -> turn.end());
        // connected here rather than by a subscriber, so the turn runs to its end when the chat that started it goes
        // away, and a chat that comes back follows it from its first event through followRunningTurn
        ConnectableFlux<UseEvent> events =
                Flux.merge(answer, turn.toolEvents())
                    .doOnNext(event -> {
                        // text resumed after a tool call starts a new paragraph, as the chat shows it apart
                        if (event.getType() != UseEventType.TEXT) {
                            stepSinceText.set(true);
                            if (event.getType() == UseEventType.VIEW) {
                                viewIds.add(event.getView().id());
                            }
                        } else {
                            if (stepSinceText.getAndSet(false) && !reply.isEmpty()) {
                                reply.append("\n\n");
                            }
                            reply.append(event.getText());
                        }
                    })
                    // the reply is saved before the stream completes, so a client that reads the conversation or sends
                    // its next message on completion finds the reply recorded and the turn over
                    .concatWith(Mono.defer(() -> recordReply(conversation, reply.toString(), List.copyOf(viewIds))))
                    .doOnTerminate(() -> runningTurns.remove(key))
                    .replay();
        turn.setEvents(events);
        Flux<UseEvent> ret;
        if (runningTurns.putIfAbsent(key, turn) == null) {
            events.connect();
            ret = events;
        } else {
            ret = Flux.just(UseEvent.error(TURN_RUNNING));
        }
        return ret;
    }

    // completes once the reply, when the turn produced one, is saved as the conversation's next message; a reply that
    // could not be saved after its retries ends the turn with an error event
    private Mono<UseEvent> recordReply(UseConversation conversation, String reply, List<String> viewIds) {
        Mono<UseEvent> ret;
        if (reply.isEmpty()) {
            ret = Mono.empty();
        } else {
            conversation.getMessages().add(new UseMessage(UseMessageRole.ASSISTANT, reply, viewIds));
            ret = Mono.fromCompletionStage(() -> save(conversation).toCompletionStage())
                      .retryWhen(Retry.backoff(REPLY_SAVE_RETRIES, REPLY_SAVE_FIRST_BACKOFF))
                      .then(Mono.<UseEvent>empty())
                      .onErrorResume(e -> {
                          log.error("The conversation {} could not be saved", conversationKey(conversation), e);
                          return Mono.just(UseEvent.error("Kinotic answered, but the answer could not be saved to this chat"));
                      });
        }
        return ret;
    }

    private Future<UseConversation> save(UseConversation conversation) {
        return conversationRepository.save(conversation.setUpdated(new Date()), conversation.getOrganizationId());
    }

    // the system prompt, the user's preferences and the most recent of the messages, which end with the one to answer;
    // tool calls of earlier answers are not kept, so the assistant calls a function again when it needs its result
    private List<Message> promptFor(UseConversation conversation, List<UsePreference> preferences) {
        List<UseMessage> messages = conversation.getMessages();
        int from = Math.max(0, messages.size() - MAX_HISTORY_MESSAGES);
        // a window that cuts an exchange in two drops the reply whose message it cut off
        if (from > 0 && messages.get(from).getRole() == UseMessageRole.ASSISTANT) {
            from++;
        }
        List<Message> ret = new ArrayList<>();
        ret.add(systemMessage);
        if (!preferences.isEmpty()) {
            ret.add(new SystemMessage(PREFERENCES_INTRODUCTION + preferences.stream()
                    .map(preference -> "- " + preference.getText() + " (preference " + preference.getId() + ")")
                    .collect(Collectors.joining("\n"))));
        }
        for (UseMessage message : messages.subList(from, messages.size())) {
            ret.add(message.getRole() == UseMessageRole.USER
                            ? new UserMessage(message.getText())
                            : new AssistantMessage(message.getText()));
        }
        return ret;
    }

    private static String conversationKey(UseConversation conversation) {
        return conversation.getOrganizationId() + "--" + conversation.getId();
    }

    private static Flux<UseEvent> failure(String conversationId, Throwable e) {
        log.error("Chat turn of conversation {} failed", conversationId, e);
        String text = e instanceof UseUnavailableException ? e.getMessage() : TURN_FAILED;
        return Flux.just(UseEvent.error(text));
    }

    private static String loadSystemPrompt() {
        try {
            return new ClassPathResource(SYSTEM_PROMPT_RESOURCE).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read " + SYSTEM_PROMPT_RESOURCE, e);
        }
    }
}
