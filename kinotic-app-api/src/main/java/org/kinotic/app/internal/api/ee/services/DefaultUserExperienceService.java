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
import org.kinotic.app.api.model.experience.ExperienceConversation;
import org.kinotic.app.api.model.experience.ExperienceEvent;
import org.kinotic.app.api.model.experience.ExperienceViewInfo;
import org.kinotic.app.api.model.experience.ExperienceEventType;
import org.kinotic.app.api.model.experience.ExperienceMessage;
import org.kinotic.app.api.model.experience.ExperienceMessageRole;
import org.kinotic.app.api.model.experience.ExperiencePreference;
import org.kinotic.app.api.services.UserExperienceService;
import org.kinotic.app.internal.api.ee.repositories.ExperienceConversationRepository;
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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultUserExperienceService implements UserExperienceService {

    private static final String SYSTEM_PROMPT_RESOURCE = "prompts/user-experience.md";
    private static final String TURN_RUNNING = "Kinotic is still working on your last message";
    private static final String TURN_FAILED = "Something went wrong. Please try again.";
    private static final String NO_CONVERSATION = "This conversation no longer exists";
    // the most recent messages of the conversation a turn sends the model
    private static final int MAX_HISTORY_MESSAGES = 40;
    private static final int MAX_TITLE_LENGTH = 80;
    private static final String PREFERENCES_INTRODUCTION =
            "The user asked you to remember these preferences. Follow them unless this conversation says otherwise:\n";

    private final SecurityContext securityContext;
    private final ApplicationRepository applicationRepository;
    private final EntitlementService entitlementService;
    private final ExperienceConversationRepository conversationRepository;
    private final ExperienceChatClientFactory chatClientFactory;
    private final ExperienceToolCatalog toolCatalog;
    private final ExperienceViewService viewService;
    private final ExperiencePreferenceService preferenceService;
    private final OpenTelemetry openTelemetry;
    private final Vertx vertx;

    private final SystemMessage systemMessage = new SystemMessage(loadSystemPrompt());
    private Tracer tracer;
    // each conversation's running turn, by conversationKey
    private final ConcurrentMap<String, ExperienceTurn> runningTurns = new ConcurrentHashMap<>();

    @PostConstruct
    void init() {
        tracer = openTelemetry.getTracer("org.kinotic.app.experience");
    }

    @Override
    public Future<ExperienceConversation> createConversation() {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> {
            Date now = new Date();
            ExperienceConversation conversation = new ExperienceConversation()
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
    public Future<Page<ExperienceConversation>> findConversations(Pageable pageable) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant)
                .compose(application -> conversationRepository.findAllForOwner(new ApplicationKey(participant.getOrganizationId(),
                                                                                                  participant.getApplicationId()),
                                                                               participant.getId(),
                                                                               pageable));
    }

    @Override
    public Future<ExperienceConversation> findConversation(String conversationId) {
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
    public Future<Page<ExperienceViewInfo>> findViews(Pageable pageable) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.findViews(participant, pageable));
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
    public Future<ExperienceViewInfo> restoreViewVersion(String viewId, long version) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> viewService.restoreVersion(participant, viewId, version))
                                          .map(ExperienceViewService::describe);
    }

    @Override
    public Future<List<ExperiencePreference>> findPreferences() {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> preferenceService.findPreferences(participant));
    }

    @Override
    public Future<ExperiencePreference> savePreference(String text) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> preferenceService.savePreference(participant, text));
    }

    @Override
    public Future<Void> deletePreference(String preferenceId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return requireOffered(participant).compose(application -> preferenceService.deletePreference(participant, preferenceId));
    }

    @Override
    public Flux<ExperienceEvent> chat(String conversationId, String message) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        Flux<ExperienceEvent> ret;
        if (StringUtils.isBlank(message)) {
            ret = Flux.just(ExperienceEvent.error("The message is empty"));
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
    public Flux<ExperienceEvent> followRunningTurn(String conversationId) {
        ApplicationParticipant participant = securityContext.requireParticipant(ApplicationParticipant.class);
        return Mono.fromCompletionStage(() -> requireOffered(participant)
                           .compose(application -> requireOwned(participant, conversationId))
                           .toCompletionStage())
                   .flatMapMany(conversation -> {
                       ExperienceTurn turn = runningTurns.get(conversationKey(conversation));
                       return turn != null ? turn.getEvents() : Flux.<ExperienceEvent>empty();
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
                    ExperienceTurn turn = runningTurns.get(conversationKey(conversation));
                    Validate.validState(turn != null && turn.decide(approvalId, approved),
                                        "Kinotic is no longer waiting on this decision");
                    return null;
                });
    }

    // the participant's application, failing unless it offers the User Specific Experience and the license turns it on now
    private Future<Application> requireOffered(ApplicationParticipant participant) {
        return applicationRepository.requireById(participant.getApplicationId(), participant.getOrganizationId())
                                    .map(application -> {
                                        if (!application.isUserExperienceEnabled()) {
                                            throw new ExperienceUnavailableException(
                                                    "This application does not offer the User Specific Experience");
                                        }
                                        if (!entitlementService.allows(EnterpriseFeature.USER_SPECIFIC_EXPERIENCE)) {
                                            throw new ExperienceUnavailableException(
                                                    "The User Specific Experience needs a Kinotic Enterprise License that turns on "
                                                    + EnterpriseFeature.USER_SPECIFIC_EXPERIENCE);
                                        }
                                        return application;
                                    });
    }

    // the conversation, failing unless the participant started it in the application they are signed in to
    private Future<ExperienceConversation> requireOwned(ApplicationParticipant participant, String conversationId) {
        Validate.notBlank(conversationId, "conversationId is required");
        return conversationRepository.findById(conversationId, participant.getOrganizationId())
                                     .map(conversation -> {
                                         if (conversation == null
                                             || !participant.getApplicationId().equals(conversation.getApplicationId())
                                             || !participant.getId().equals(conversation.getOwnerId())) {
                                             throw new ExperienceUnavailableException(NO_CONVERSATION);
                                         }
                                         return conversation;
                                     });
    }

    private Flux<ExperienceEvent> startTurn(ApplicationParticipant participant, ExperienceConversation conversation, String message) {
        List<ExperienceMessage> messages = conversation.getMessages();
        ExperienceMessage last = messages.isEmpty() ? null : messages.getLast();
        // a turn that failed recorded its message and no reply, so the same message sent again is that turn retried
        if (last == null || last.getRole() != ExperienceMessageRole.USER || !message.equals(last.getText())) {
            messages.add(new ExperienceMessage(ExperienceMessageRole.USER, message));
        }
        if (conversation.getTitle() == null) {
            conversation.setTitle(StringUtils.abbreviate(message.strip(), MAX_TITLE_LENGTH));
        }
        StringBuilder reply = new StringBuilder();
        AtomicBoolean stepSinceText = new AtomicBoolean();
        String key = conversationKey(conversation);
        ExperienceTurn turn = new ExperienceTurn(participant, conversation.getId(), tracer, vertx);
        ApplicationKey application = new ApplicationKey(participant.getOrganizationId(), participant.getApplicationId());
        Flux<ExperienceEvent> answer =
                Mono.fromCompletionStage(() -> save(conversation)
                            .compose(saved -> Future.all(chatClientFactory.chatClient(), toolCatalog.findTools(application),
                                                          preferenceService.findPreferences(participant)))
                            .toCompletionStage())
                    .flatMapMany(found -> found.<ChatClient>resultAt(0)
                                               .prompt()
                                               .messages(promptFor(conversation, found.resultAt(2)))
                                               .tools(found.<List<ExperienceTool>>resultAt(1).toArray())
                                               .advisors(new ExperienceToolAdvisor(turn, found.resultAt(1)))
                                               .stream()
                                               .content())
                    .map(ExperienceEvent::text)
                    .onErrorResume(e -> {
                        turn.recordFailure(e.getClass().getSimpleName());
                        return failure(conversation.getId(), e);
                    })
                    // the tool events end with the answer, so the merged turn completes with it
                    .doFinally(signal -> turn.end());
        // connected here rather than by a subscriber, so the turn runs to its end when the chat that started it goes
        // away, and a chat that comes back follows it from its first event through followRunningTurn
        ConnectableFlux<ExperienceEvent> events =
                Flux.merge(answer, turn.toolEvents())
                    .doOnNext(event -> {
                        // text resumed after a tool call starts a new paragraph, as the chat shows it apart
                        if (event.getType() != ExperienceEventType.TEXT) {
                            stepSinceText.set(true);
                        } else {
                            if (stepSinceText.getAndSet(false) && !reply.isEmpty()) {
                                reply.append("\n\n");
                            }
                            reply.append(event.getText());
                        }
                    })
                    // the reply is saved before the stream completes, so a client that reads the conversation or sends
                    // its next message on completion finds the reply recorded and the turn over
                    .concatWith(Mono.defer(() -> recordReply(conversation, reply.toString())))
                    .doOnTerminate(() -> runningTurns.remove(key))
                    .replay();
        turn.setEvents(events);
        Flux<ExperienceEvent> ret;
        if (runningTurns.putIfAbsent(key, turn) == null) {
            events.connect();
            ret = events;
        } else {
            ret = Flux.just(ExperienceEvent.error(TURN_RUNNING));
        }
        return ret;
    }

    // completes once the reply, when the turn produced one, is saved as the conversation's next message; a reply that
    // could not be saved ends the turn with an error event
    private Mono<ExperienceEvent> recordReply(ExperienceConversation conversation, String reply) {
        Mono<ExperienceEvent> ret;
        if (reply.isEmpty()) {
            ret = Mono.empty();
        } else {
            conversation.getMessages().add(new ExperienceMessage(ExperienceMessageRole.ASSISTANT, reply));
            ret = Mono.fromCompletionStage(() -> save(conversation).toCompletionStage())
                      .then(Mono.<ExperienceEvent>empty())
                      .onErrorResume(e -> {
                          log.error("The conversation {} could not be saved", conversationKey(conversation), e);
                          return Mono.just(ExperienceEvent.error("Kinotic answered, but the answer could not be saved to this chat"));
                      });
        }
        return ret;
    }

    private Future<ExperienceConversation> save(ExperienceConversation conversation) {
        return conversationRepository.save(conversation.setUpdated(new Date()), conversation.getOrganizationId());
    }

    // the system prompt, the user's preferences and the most recent of the messages, which end with the one to answer;
    // tool calls of earlier answers are not kept, so the assistant calls a function again when it needs its result
    private List<Message> promptFor(ExperienceConversation conversation, List<ExperiencePreference> preferences) {
        List<ExperienceMessage> messages = conversation.getMessages();
        int from = Math.max(0, messages.size() - MAX_HISTORY_MESSAGES);
        // a window that cuts an exchange in two drops the reply whose message it cut off
        if (from > 0 && messages.get(from).getRole() == ExperienceMessageRole.ASSISTANT) {
            from++;
        }
        List<Message> ret = new ArrayList<>();
        ret.add(systemMessage);
        if (!preferences.isEmpty()) {
            ret.add(new SystemMessage(PREFERENCES_INTRODUCTION + preferences.stream()
                    .map(preference -> "- " + preference.getText() + " (preference " + preference.getId() + ")")
                    .collect(Collectors.joining("\n"))));
        }
        for (ExperienceMessage message : messages.subList(from, messages.size())) {
            ret.add(message.getRole() == ExperienceMessageRole.USER
                            ? new UserMessage(message.getText())
                            : new AssistantMessage(message.getText()));
        }
        return ret;
    }

    private static String conversationKey(ExperienceConversation conversation) {
        return conversation.getOrganizationId() + "--" + conversation.getId();
    }

    private static Flux<ExperienceEvent> failure(String conversationId, Throwable e) {
        log.error("Chat turn of conversation {} failed", conversationId, e);
        String text = e instanceof ExperienceUnavailableException ? e.getMessage() : TURN_FAILED;
        return Flux.just(ExperienceEvent.error(text));
    }

    private static String loadSystemPrompt() {
        try {
            return new ClassPathResource(SYSTEM_PROMPT_RESOURCE).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read " + SYSTEM_PROMPT_RESOURCE, e);
        }
    }
}
