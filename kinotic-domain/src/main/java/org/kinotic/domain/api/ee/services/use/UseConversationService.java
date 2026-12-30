package org.kinotic.domain.api.ee.services.use;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.metrics.LongCounter;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.ee.exceptions.UseTurnPausedException;
import org.kinotic.domain.api.ee.exceptions.UseTurnStoppedException;
import org.kinotic.domain.api.ee.exceptions.UseUnavailableException;
import org.kinotic.domain.api.ee.repositories.UseConversationRepository;
import org.kinotic.domain.api.ee.repositories.UseConversationReviewRepository;
import org.kinotic.domain.api.ee.repositories.UseTurnTranscriptRepository;
import org.kinotic.domain.api.ee.repositories.UseMessageCountRepository;
import org.kinotic.domain.api.config.UseProperties;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.domain.api.model.use.UseMessage;
import org.kinotic.domain.api.model.use.UseMessageRole;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;
import reactor.core.publisher.ConnectableFlux;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import org.kinotic.domain.api.model.use.UseModelCall;
import org.kinotic.domain.api.model.use.UseApproval;
import org.kinotic.domain.api.model.use.UseStep;
import org.kinotic.domain.api.model.use.UseTranscriptEntry;
import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.domain.api.model.use.UseTurnOutcome;
import org.kinotic.domain.api.model.use.UseTurnRecord;
import org.kinotic.domain.api.model.use.UseTurnIssue;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The conversations users hold with the assistant, and the turns that answer them. Every call names the user it
 * acts for, who reads and continues only the conversations they started in the scope they are signed in to. A
 * turn runs on the server that started it, one at a time for a conversation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UseConversationService {

    private static final String INSTRUMENTATION_SCOPE = "org.kinotic.domain.use";
    private static final String TURN_RUNNING = "Kin is still working on your last message";
    private static final String SERVER_BUSY = "Kin is helping a lot of people right now. Please try again in a moment.";
    private static final String NOT_WAITING = "Kin is no longer waiting on this decision";
    private static final String TURN_FAILED = "Something went wrong. Please try again.";
    private static final String NO_CONVERSATION = "This conversation no longer exists";
    // the most recent messages of the conversation a turn sends the model
    private static final String OPEN_LOCK_PREFIX = "use.conversation.open:";
    private static final Duration OPEN_LOCK_TIMEOUT = Duration.ofSeconds(2);
    private static final String DECIDE_LOCK_PREFIX = "use.conversation.decide:";
    private static final Duration DECIDE_LOCK_TIMEOUT = Duration.ofSeconds(5);
    private static final int MAX_HISTORY_MESSAGES = 40;
    private static final int MAX_TITLE_LENGTH = 80;
    private static final int REPLY_SAVE_RETRIES = 4;
    private static final Duration REPLY_SAVE_FIRST_BACKOFF = Duration.ofMillis(500);
    // what a turn that stopped unfinished tells the user to send
    static final String CONTINUE_MESSAGE = "continue";
    private static final String PREFERENCES_INTRODUCTION =
            "The user asked you to remember these preferences. Follow them unless this conversation says otherwise:\n";

    private final UseConversationRepository conversationRepository;
    private final UseConversationReviewRepository reviewRepository;
    private final UseTurnTranscriptRepository transcriptRepository;
    private final UsePreferenceService preferenceService;
    private final UseMessageCountRepository messageCountRepository;
    private final KinoticDomainProperties properties;
    private final OpenTelemetry openTelemetry;
    private final Vertx vertx;

    private UseTelemetry telemetry;
    // each conversation's running turn, by conversationKey
    private final ConcurrentMap<String, UseTurn> runningTurns = new ConcurrentHashMap<>();
    // the conversationKey of each conversation a turn or a delete holds, taken before the conversation is read so
    // that whoever holds it reads what the holder before it saved
    private final Set<String> heldConversations = ConcurrentHashMap.newKeySet();

    @PostConstruct
    void init() {
        LongCounter tokens = openTelemetry.getMeter(INSTRUMENTATION_SCOPE)
                                          .counterBuilder("kinotic.use.tokens")
                                          .setDescription("Tokens the model used answering chat turns, by organization, model and token type")
                                          .setUnit("{token}")
                                          .build();
        telemetry = new UseTelemetry(openTelemetry.getTracer(INSTRUMENTATION_SCOPE), tokens);
    }

    /**
     * Starts a conversation of the user.
     *
     * @param participant   the user
     * @param applicationId the application the conversation is about, or null for one about the user's organization
     * @return the new conversation, which holds no messages
     */
    public Future<UseConversation> createConversation(ScopedParticipant participant, String applicationId) {
        Date now = new Date();
        UseConversation conversation = new UseConversation()
                .setId(UUID.randomUUID().toString())
                .setOrganizationId(participant.getScope().organizationId())
                .setApplicationId(applicationId)
                .setOwnerId(participant.getId())
                .setCreated(now)
                .setUpdated(now);
        // refreshed before returning, since the chat lists the user's conversations right after starting one
        return conversationRepository.createSync(conversation, conversation.getOrganizationId());
    }

    /**
     * @return the conversation the user most recently continued about the application, which is started when the
     * user has none
     */
    public Future<UseConversation> findOrCreateConversation(ScopedParticipant participant, String applicationId) {
        Validate.notBlank(applicationId, "applicationId is required");
        ParticipantScope application = new ParticipantScope(participant.getScope().organizationId(), applicationId, null);
        // two first opens that both found no conversation would each start one, so a user's opens of an application
        // run one at a time across the cluster; createSync lets the open that takes the lock next find the first's
        String lockName = OPEN_LOCK_PREFIX + application.organizationId() + "--" + applicationId + "--" + participant.getId();
        return vertx.sharedData()
                    .getLockWithTimeout(lockName, OPEN_LOCK_TIMEOUT.toMillis())
                    .recover(e -> Future.failedFuture(new UseUnavailableException("The conversation is being opened elsewhere; try again")))
                    .compose(lock -> conversationRepository.findAllForOwner(application, participant.getId(), Pageable.ofSize(1))
                                                           .compose(found -> found.getContent().isEmpty()
                                                                   ? createConversation(participant, applicationId)
                                                                   : Future.succeededFuture(found.getContent().getFirst()))
                                                           .onComplete(opened -> lock.release()));
    }

    /**
     * @return the user's conversations in the scope they are signed in to, the most recently updated first
     */
    public Future<Page<UseConversation>> findConversations(ScopedParticipant participant, Pageable pageable) {
        return conversationRepository.findAllForOwner(participant.getScope(), participant.getId(), pageable);
    }

    /**
     * @return the conversation; fails with {@link UseUnavailableException} unless the user started it in the scope
     * they are signed in to
     */
    public Future<UseConversation> requireOwned(ScopedParticipant participant, String conversationId) {
        Validate.notBlank(conversationId, "conversationId is required");
        ParticipantScope scope = participant.getScope();
        return conversationRepository.findById(conversationId, scope.organizationId())
                                     .map(conversation -> {
                                         if (conversation == null
                                             || !participant.getId().equals(conversation.getOwnerId())
                                             // a user of an application reaches that application's conversations alone
                                             || (scope.applicationId() != null
                                                 && !scope.applicationId().equals(conversation.getApplicationId()))) {
                                             throw new UseUnavailableException(NO_CONVERSATION);
                                         }
                                         return conversation;
                                     });
    }

    /**
     * Deletes a conversation of the user, with the review and the transcripts kept of it. Fails while a turn of the
     * conversation is running, and for an id that names no conversation of the user.
     */
    public Future<Void> deleteConversation(ScopedParticipant participant, String conversationId) {
        String key = conversationKey(participant.getScope().organizationId(), conversationId);
        Future<Void> ret;
        if (heldConversations.add(key)) {
            ret = requireOwned(participant, conversationId)
                    // the transcripts and the review go first, so a delete that fails after them can be tried again
                    // while the conversation is still there to name its owner
                    .compose(conversation -> transcriptRepository.deleteAllForConversation(conversation.getId(), conversation.getOrganizationId())
                                                                 .compose(deleted -> reviewRepository.deleteById(
                                                                         conversation.getId(), conversation.getOrganizationId()))
                                                                 .compose(deleted -> conversationRepository.deleteByIdSync(
                                                                         conversation.getId(), conversation.getOrganizationId())))
                    .onComplete(deleted -> heldConversations.remove(key));
        } else {
            ret = Future.failedFuture(new IllegalStateException(TURN_RUNNING + "; delete the conversation once it is done"));
        }
        return ret;
    }

    /**
     * Records the user's message in their conversation and streams the turn that answers it. The turn runs to its
     * end whether or not the stream is still subscribed, and records its reply in the conversation. The stream
     * completes when the turn is over, and ends with an {@link UseEventType#ERROR} event when the turn fails, the
     * conversation is not the user's, a turn of the conversation is already running, or the server already runs as
     * many turns as {@link UseProperties#getMaxRunningTurns} allows. A message refused for that last reason is left
     * out of the conversation and of the sender's daily count.
     *
     * @param participant    the user
     * @param conversationId the id of a conversation of the user
     * @param message        what the user asked for
     * @param assistant      answers what a turn of the conversation is answered with
     * @return the turn's events
     */
    public Flux<UseEvent> chat(ScopedParticipant participant, String conversationId, String message,
                               Function<UseConversation, Future<UseAssistant>> assistant) {
        Flux<UseEvent> ret;
        if (StringUtils.isBlank(message)) {
            ret = Flux.just(UseEvent.error("The message is empty"));
        } else {
            // the turn starts when the stream is subscribed, so a stream never subscribed starts nothing
            ret = Flux.defer(() -> admitTurn(participant, conversationId,
                                             conversation -> answer(participant, conversation, message, assistant)));
        }
        return ret;
    }

    /**
     * Streams the conversation's running turn as {@link #chat} does, from the turn's first event. Completes at once
     * when no turn of the conversation is running.
     */
    public Flux<UseEvent> followRunningTurn(ScopedParticipant participant, String conversationId) {
        return Mono.fromCompletionStage(() -> requireOwned(participant, conversationId).toCompletionStage())
                   .flatMapMany(conversation -> {
                       UseTurn turn = runningTurns.get(conversationKey(conversation));
                       return turn != null ? turn.getEvents() : Flux.<UseEvent>empty();
                   })
                   .onErrorResume(e -> failure(conversationId, e));
    }

    /**
     * Approves or declines the action the last reply of the user's conversation waits on, and streams the turn that
     * carries the reply on from it as {@link #chat} streams a turn: an approved action is taken first, and a
     * declined one is told to the assistant. The stream ends with an {@link UseEventType#ERROR} event when the
     * conversation waits on no approval with the id, and when the server already runs as many turns as
     * {@link UseProperties#getMaxRunningTurns} allows, which leaves the approval waiting.
     *
     * @param assistant answers what a turn of the conversation is answered with
     * @return the turn's events
     */
    public Flux<UseEvent> decideApproval(ScopedParticipant participant, String conversationId, String approvalId, boolean approved,
                                         Function<UseConversation, Future<UseAssistant>> assistant) {
        return Flux.defer(() -> admitTurn(participant, conversationId,
                                          conversation -> carryOn(participant, conversation, approvalId, approved, assistant)));
    }

    /**
     * @return the one event a chat stream ends with when it fails: what a {@link UseUnavailableException} says, and
     * a plain apology for any other failure
     */
    public static Flux<UseEvent> failure(String conversationId, Throwable e) {
        String text;
        if (e instanceof UseUnavailableException) {
            // a refusal the user is told the reason of, such as a daily limit reached, is no fault of the server
            log.info("Chat turn of conversation {} refused: {}", conversationId, e.getMessage());
            text = e.getMessage();
        } else {
            log.error("Chat turn of conversation {} failed", conversationId, e);
            text = TURN_FAILED;
        }
        return Flux.just(UseEvent.error(text));
    }

    // holds the conversation for the turn, then reads it and starts the turn, which releases it when it ends
    private Flux<UseEvent> admitTurn(ScopedParticipant participant, String conversationId,
                                     Function<UseConversation, Flux<UseEvent>> start) {
        String key = conversationKey(participant.getScope().organizationId(), conversationId);
        Flux<UseEvent> ret;
        if (heldConversations.add(key)) {
            // whichever of the lookup's end and the turn's start sets this first decides who releases the
            // conversation, so a chat cancelled as its turn starts either releases it and starts no turn, or leaves
            // it to the turn
            AtomicBoolean handedOver = new AtomicBoolean();
            ret = Mono.fromCompletionStage(() -> requireOwned(participant, conversationId).toCompletionStage())
                      .doFinally(signal -> {
                          if (handedOver.compareAndSet(false, true)) {
                              heldConversations.remove(key);
                          }
                      })
                      .flatMapMany(conversation -> handedOver.compareAndSet(false, true)
                              ? start.apply(conversation)
                              : Flux.<UseEvent>empty())
                      .onErrorResume(e -> failure(conversationId, e));
        } else {
            ret = Flux.just(UseEvent.error(TURN_RUNNING));
        }
        return ret;
    }

    // records the user's message in the conversation and starts the turn that answers it
    private Flux<UseEvent> answer(ScopedParticipant participant, UseConversation conversation, String message,
                                  Function<UseConversation, Future<UseAssistant>> assistant) {
        List<UseMessage> messages = conversation.getMessages();
        UseMessage last = messages.isEmpty() ? null : messages.getLast();
        List<UseTurnFlagType> messageFlags = messageFlags(messages, message);
        // a turn that failed recorded its message and no reply, so the same message sent again is that turn retried
        boolean retried = last != null && last.getRole() == UseMessageRole.USER && message.equals(last.getText());
        if (!retried) {
            if (last != null) {
                // the user wrote on in place of deciding, so the action the reply waited on is never taken
                last.setApproval(null);
            }
            messages.add(new UseMessage(UseMessageRole.USER, message, new Date(), List.of(), List.of(), null, null));
        }
        if (conversation.getTitle() == null) {
            conversation.setTitle(StringUtils.abbreviate(message.strip(), MAX_TITLE_LENGTH));
        }
        return startTurn(conversation, new UseTurn(participant, conversation.getId(), telemetry, vertx), message, messageFlags, assistant);
    }

    // starts the turn that carries the conversation's last reply on from the user's decision on the action it waits on
    private Flux<UseEvent> carryOn(ScopedParticipant participant, UseConversation conversation, String approvalId, boolean approved,
                                   Function<UseConversation, Future<UseAssistant>> assistant) {
        List<UseMessage> messages = conversation.getMessages();
        UseApproval waitingOn = messages.isEmpty() ? null : messages.getLast().getApproval();
        Flux<UseEvent> ret;
        if (waitingOn != null && waitingOn.getId().equals(approvalId)) {
            UseTurn turn = new UseTurn(participant, conversation.getId(), telemetry, vertx);
            turn.carryOnFrom(waitingOn, approved);
            ret = startTurn(conversation, turn, null, List.of(), assistant);
        } else {
            heldConversations.remove(conversationKey(conversation));
            ret = Flux.just(UseEvent.error(NOT_WAITING));
        }
        return ret;
    }

    // runs the turn, or refuses it and releases the conversation while the server runs as many turns as it may
    private Flux<UseEvent> startTurn(UseConversation conversation, UseTurn turn, String message, List<UseTurnFlagType> messageFlags,
                                     Function<UseConversation, Future<UseAssistant>> assistant) {
        Flux<UseEvent> ret;
        // checked in the same call that adds the turn to runningTurns, so a burst of messages is not let in while
        // their conversations are still being read
        if (runningTurns.size() < properties.getDomain().getUse().getMaxRunningTurns()) {
            ret = runTurn(conversation, turn, message, messageFlags, assistant);
        } else {
            heldConversations.remove(conversationKey(conversation));
            turn.recordFailure(SERVER_BUSY);
            turn.end();
            // deployment/terraform/proxmox/monitoring.tf reads this line: the kin-at-capacity alert finds it by
            // "refused: the server runs", and sends the link to the conversation that is in it
            log.error("Chat turn of conversation {}/builder-reviews/{}/{} refused: the server runs {} turns, and kinotic.domain.use.maxRunningTurns is {}",
                      properties.getDomain().getConsoleBaseUrl(), conversation.getOrganizationId(), conversation.getId(), runningTurns.size(),
                      properties.getDomain().getUse().getMaxRunningTurns());
            ret = Flux.just(UseEvent.error(SERVER_BUSY));
        }
        return ret;
    }

    // runs a turn of the conversation and releases the conversation when it ends. The turn answers the message, which
    // is the conversation's last, or with no message carries the conversation's last reply on from the decision the
    // turn was given.
    private Flux<UseEvent> runTurn(UseConversation conversation, UseTurn turn, String message, List<UseTurnFlagType> messageFlags,
                                   Function<UseConversation, Future<UseAssistant>> assistant) {
        ScopedParticipant participant = turn.getParticipant();
        List<UseMessage> messages = conversation.getMessages();
        UseMessage carriedOn = message == null ? messages.getLast() : null;
        int messageIndex = messages.size() - (carriedOn == null ? 1 : 2);
        StringBuilder reply = new StringBuilder(carriedOn == null ? "" : carriedOn.getText());
        // a view the turn changed more than once is shown once, where it was first shown
        Set<String> viewIds = new LinkedHashSet<>(carriedOn == null ? List.of() : carriedOn.getViewIds());
        AtomicBoolean stepSinceText = new AtomicBoolean(carriedOn != null);
        AtomicReference<UseTurnOutcome> outcome = new AtomicReference<>(UseTurnOutcome.ANSWERED);
        AtomicReference<UseApproval> waitingOn = new AtomicReference<>();
        AtomicReference<UseAssistant> answeredBy = new AtomicReference<>();
        String key = conversationKey(conversation);
        Flux<UseEvent> answer =
                // a message over the daily limit is refused before it is recorded in the conversation; a decision is
                // no message
                Mono.fromCompletionStage(() -> (carriedOn == null ? countMessage(participant).compose(counted -> save(conversation))
                                                                  : Future.succeededFuture())
                            .compose(saved -> Future.all(assistant.apply(conversation), preferenceService.findPreferences(participant)))
                            .toCompletionStage())
                    .flatMapMany(found -> {
                        UseAssistant answering = found.resultAt(0);
                        answeredBy.set(answering);
                        turn.setConfirmingChanges(answering.confirmingChanges());
                        // built from the reply as it waits, which names the call the turn starts from
                        List<Message> prompt = promptFor(answering.systemPrompt(), conversation, found.resultAt(1));
                        Flux<String> content = answering.chatClient()
                                                        .prompt()
                                                        .messages(prompt)
                                                        .tools(answering.tools().toArray())
                                                        .advisors(new UseToolAdvisor(turn, answering.tools()))
                                                        .stream()
                                                        .content();
                        Flux<String> ret;
                        if (carriedOn == null) {
                            ret = content;
                        } else {
                            ret = Mono.fromCompletionStage(() -> claimApproval(conversation, carriedOn).toCompletionStage())
                                      .thenMany(content);
                        }
                        return ret;
                    })
                    .map(UseEvent::text)
                    .onErrorResume(e -> {
                        Flux<UseEvent> ret;
                        if (e instanceof UseTurnPausedException paused) {
                            outcome.set(UseTurnOutcome.AWAITING_APPROVAL);
                            waitingOn.set(paused.getApproval());
                            ret = Flux.just(UseEvent.approvalRequired(paused.getApproval()));
                        } else if (e instanceof UseTurnStoppedException stopped) {
                            turn.recordFailure(e.getClass().getSimpleName());
                            // told as the end of the reply, so the conversation records why the work is unfinished
                            outcome.set(stopped.getOutcome());
                            ret = Flux.just(UseEvent.progress("Stopped"), UseEvent.text(stopped.getMessage()));
                        } else {
                            turn.recordFailure(e.getClass().getSimpleName());
                            outcome.set(UseTurnOutcome.FAILED);
                            ret = failure(conversation.getId(), e);
                        }
                        return ret;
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
                    .concatWith(Mono.defer(() -> {
                        List<UseStep> steps = new ArrayList<>(carriedOn == null ? List.of() : carriedOn.getSteps());
                        steps.addAll(turn.steps());
                        Mono<UseEvent> ret;
                        if (carriedOn != null && carriedOn.getApproval() != null) {
                            // the turn failed before it claimed the approval, so the reply waits on as it was
                            ret = Mono.empty();
                        } else {
                            if (carriedOn != null) {
                                // a reply carried on is recorded as one reply, in the place of the one that waited
                                messages.remove(carriedOn);
                            }
                            ret = recordReply(conversation, new UseMessage(UseMessageRole.ASSISTANT, reply.toString(), new Date(), List.copyOf(viewIds),
                                                                           steps, outcome.get(), waitingOn.get()));
                        }
                        return ret;
                    }))
                    // recorded while the conversation is still held, so a delete or the next turn finds the record
                    // of this one written
                    .concatWith(Mono.defer(() -> {
                        UseTurnRecord record = turn.record(outcome.get()).setMessageIndex(messageIndex);
                        // a reply that was saved is the conversation's last message
                        if (messages.getLast().getRole() == UseMessageRole.ASSISTANT && messages.size() - 1 > messageIndex) {
                            record.setReplyIndex(messages.size() - 1);
                        }
                        record.setFlags(flags(record, turn.steps(), messageFlags, reply.isEmpty()));
                        return recordTurn(key, record, turn.transcript(), answeredBy.get());
                    }))
                    .doOnTerminate(() -> {
                        runningTurns.remove(key);
                        heldConversations.remove(key);
                    })
                    .replay();
        turn.setEvents(events);
        runningTurns.put(key, turn);
        events.connect();
        return events;
    }

    // logs the turn's end and gives its record and its transcript to what answered it; completes empty once they
    // are taken, whether or not they could be kept
    private Mono<UseEvent> recordTurn(String key, UseTurnRecord record, List<UseTranscriptEntry> transcript,
                                      UseAssistant answeredBy) {
        log.info("Chat turn of conversation {} ended {} after {} s: {} answers of {}, {} tool calls, "
                 + "{} input, {} cache read, {} cache write and {} output tokens",
                 key, record.getOutcome(),
                 TimeUnit.MILLISECONDS.toSeconds(record.getEnded().getTime() - record.getStarted().getTime()),
                 record.getModelCalls().size(), record.getModel(), record.getToolCalls(),
                 record.getInputTokens(), record.getCacheReadTokens(), record.getCacheWriteTokens(),
                 record.getOutputTokens());
        Mono<UseEvent> ret;
        if (answeredBy == null) {
            ret = Mono.empty();
        } else {
            ret = Mono.fromCompletionStage(() -> answeredBy.turnRecorder()
                                                           .apply(record.setPromptHash(promptHash(answeredBy.systemPrompt())), transcript)
                                                           .toCompletionStage())
                      .then(Mono.<UseEvent>empty())
                      .onErrorResume(e -> {
                          log.warn("The record of a turn of conversation {} could not be kept", key, e);
                          return Mono.empty();
                      });
        }
        return ret;
    }

    // what the user's message says about the turn before it, read before the message joins the conversation's messages
    private static List<UseTurnFlagType> messageFlags(List<UseMessage> messages, String message) {
        List<UseTurnFlagType> ret = new ArrayList<>();
        String sent = StringUtils.normalizeSpace(message);
        UseMessage previous = messages.reversed().stream()
                                      .filter(earlier -> earlier.getRole() == UseMessageRole.USER)
                                      .findFirst().orElse(null);
        // the same message sent again says the turn before recorded no reply, or its reply did not give the user what
        // they asked for. After a reply, a message of one or two words, such as "yes", answers one question after
        // another without being sent again.
        if (previous != null && sent.equalsIgnoreCase(StringUtils.normalizeSpace(previous.getText()))
            && (previous == messages.getLast() || StringUtils.split(sent).length > 2)) {
            ret.add(UseTurnFlagType.RETRIED);
        }
        if (CONTINUE_MESSAGE.equalsIgnoreCase(StringUtils.strip(message, " .!\"'"))) {
            ret.add(UseTurnFlagType.CONTINUED);
        }
        return ret;
    }

    // what the turn is marked with for a reviewer: what its record and steps show, and what its message said
    private static List<UseTurnFlagType> flags(UseTurnRecord record, List<UseStep> steps, List<UseTurnFlagType> messageFlags,
                                               boolean silent) {
        List<UseTurnFlagType> ret = new ArrayList<>();
        switch (record.getOutcome()) {
            case CUT_OFF -> ret.add(UseTurnFlagType.CUT_OFF);
            case STEP_LIMIT -> ret.add(UseTurnFlagType.STEP_LIMIT);
            case FAILED -> ret.add(UseTurnFlagType.FAILED);
            case ANSWERED, AWAITING_APPROVAL -> { }
        }
        if (record.getModelCalls().stream().anyMatch(UseModelCall::isCutOff)) {
            ret.add(UseTurnFlagType.ANSWER_CUT_OFF);
        }
        if (record.getFailures().stream().anyMatch(failure -> !failure.isRecovered())) {
            ret.add(UseTurnFlagType.TOOL_FAILED);
        }
        record.getIssues().stream().map(UseTurnIssue::getFlag).distinct().forEach(ret::add);
        // a step keeps only the start of its arguments, so two long calls that differ past it count as the same
        if (steps.stream().map(step -> step.getTool() + " " + step.getInput()).distinct().count() < steps.size()) {
            ret.add(UseTurnFlagType.REPEATED_CALL);
        }
        ret.addAll(messageFlags);
        if (silent) {
            ret.add(UseTurnFlagType.NO_REPLY);
        }
        return ret;
    }

    // the start of the prompt's SHA-256, which is enough to tell the prompts of an installation apart
    private static String promptHash(String systemPrompt) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(systemPrompt.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // completes once the reply, when the turn said or did anything, is saved as the conversation's next message; a
    // reply that could not be saved after its retries ends the turn with an error event
    private Mono<UseEvent> recordReply(UseConversation conversation, UseMessage reply) {
        Mono<UseEvent> ret;
        if (reply.getText().isEmpty() && reply.getSteps().isEmpty() && reply.getApproval() == null) {
            ret = Mono.empty();
        } else {
            conversation.getMessages().add(reply);
            ret = Mono.fromCompletionStage(() -> save(conversation).toCompletionStage())
                      .retryWhen(Retry.backoff(REPLY_SAVE_RETRIES, REPLY_SAVE_FIRST_BACKOFF))
                      .then(Mono.<UseEvent>empty())
                      .onErrorResume(e -> {
                          log.error("The conversation {} could not be saved", conversationKey(conversation), e);
                          // a reply that was never saved is no message of the conversation
                          conversation.getMessages().remove(reply);
                          return Mono.just(UseEvent.error("Kin answered, but the answer could not be saved to this chat"));
                      });
        }
        return ret;
    }

    // counts the message against the daily limit the installation sets for its sender, when it sets one: an
    // application's user draws on the count all of the organization's applications share, and a member on their
    // own, which a delegate's message counts on as well. Fails once that count has reached the limit today.
    private Future<Void> countMessage(ScopedParticipant participant) {
        UseProperties limits = properties.getDomain().getUse();
        ParticipantScope scope = participant.getScope();
        Integer limit;
        String ownerId;
        String refusal;
        if (scope.applicationId() != null) {
            limit = limits.getApplicationDailyMessageLimit();
            ownerId = scope.organizationId();
            refusal = "This organization's applications have reached today's limit of %d messages to Kin. Try again tomorrow.";
        } else {
            limit = limits.getMemberDailyMessageLimit();
            ownerId = participant.getMetadata().getOrDefault(DomainUtil.ON_BEHALF_OF_METADATA_KEY, participant.getId());
            refusal = "You have reached today's limit of %d messages to Kin. Try again tomorrow.";
        }
        Future<Void> ret;
        if (limit == null) {
            ret = Future.succeededFuture();
        } else {
            ret = messageCountRepository.countMessage(scope.organizationId(), ownerId, LocalDate.now(ZoneOffset.UTC), limit)
                                        .map(counted -> {
                                            if (!counted) {
                                                throw new UseUnavailableException(refusal.formatted(limit));
                                            }
                                            return null;
                                        });
        }
        return ret;
    }

    // takes the approval off the stored reply before the action it approves is taken, so a decision is acted on once:
    // a turn that fails from here on leaves no approval to decide again. Fails when another node claimed it first.
    private Future<Void> claimApproval(UseConversation conversation, UseMessage waiting) {
        String approvalId = waiting.getApproval().getId();
        // conversations are held per node, so two decisions on one approval that reach two nodes are told apart
        // here: under a cluster lock, the one that still finds the approval stored takes it
        return vertx.sharedData()
                    .getLockWithTimeout(DECIDE_LOCK_PREFIX + conversationKey(conversation), DECIDE_LOCK_TIMEOUT.toMillis())
                    .recover(e -> Future.failedFuture(new UseUnavailableException(NOT_WAITING)))
                    .compose(lock -> conversationRepository
                            .findById(conversation.getId(), conversation.getOrganizationId())
                            .compose(stored -> {
                                List<UseMessage> messages = stored == null ? List.of() : stored.getMessages();
                                UseApproval pending = messages.isEmpty() ? null : messages.getLast().getApproval();
                                if (pending == null || !pending.getId().equals(approvalId)) {
                                    throw new UseUnavailableException(NOT_WAITING);
                                }
                                waiting.setApproval(null);
                                return save(conversation);
                            })
                            .onComplete(claimed -> lock.release())
                            .<Void>mapEmpty());
    }

    private Future<UseConversation> save(UseConversation conversation) {
        return conversationRepository.save(conversation.setUpdated(new Date()), conversation.getOrganizationId());
    }

    // the system prompt, the user's preferences and the most recent of the messages, which end with the one to answer;
    // an earlier reply is followed by the record of its tool calls, whose answers are kept only in part, so the
    // assistant calls a function again when it needs the whole of a result
    private static List<Message> promptFor(String systemPrompt, UseConversation conversation, List<UsePreference> preferences) {
        List<UseMessage> messages = conversation.getMessages();
        int from = Math.max(0, messages.size() - MAX_HISTORY_MESSAGES);
        // a window that cuts an exchange in two drops the reply whose message it cut off
        if (from > 0 && messages.get(from).getRole() == UseMessageRole.ASSISTANT) {
            from++;
        }
        List<Message> ret = new ArrayList<>();
        ret.add(new SystemMessage(systemPrompt));
        if (!preferences.isEmpty()) {
            ret.add(new SystemMessage(PREFERENCES_INTRODUCTION + preferences.stream()
                    .map(preference -> "- " + preference.getText() + " (preference " + preference.getId() + ")")
                    .collect(Collectors.joining("\n"))));
        }
        for (UseMessage message : messages.subList(from, messages.size())) {
            Message added;
            if (message.getRole() == UseMessageRole.USER) {
                added = new UserMessage(message.getText());
            } else if (message.getApproval() == null) {
                added = new AssistantMessage(message.getText() + stepRecord(message));
            } else {
                // the reply the turn carries on: it ends with the call that waits, for UseToolAdvisor to start from
                UseApproval waitingOn = message.getApproval();
                added = AssistantMessage.builder()
                                        .content(message.getText() + stepRecord(message))
                                        .toolCalls(List.of(new AssistantMessage.ToolCall(waitingOn.getId(), "function", waitingOn.getTool(),
                                                                                         waitingOn.getArguments())))
                                        .build();
            }
            ret.add(added);
        }
        return ret;
    }

    // what a reply's turn did and how it ended, as text the model reads after the reply; empty for a reply that
    // called no tool and finished
    private static String stepRecord(UseMessage reply) {
        StringBuilder ret = new StringBuilder();
        // a reply that still waits on its approval is the one the turn carries on
        boolean unfinished = reply.getOutcome() != null && reply.getOutcome() != UseTurnOutcome.ANSWERED && reply.getApproval() == null;
        if (!reply.getSteps().isEmpty() || unfinished) {
            ret.append("\n\n[Recorded by Kinotic, not written by you; never write a record like it. ");
            if (reply.getSteps().isEmpty()) {
                ret.append("You called no tool in this reply.");
            } else {
                ret.append("The tool calls you made in this reply, each with the start of its arguments and of its answer:");
                reply.getSteps().forEach(step -> ret.append("\n- ").append(step.getTool()).append(' ').append(step.getInput())
                                                    .append(" -> ").append(step.getResult()));
            }
            if (unfinished) {
                ret.append("\nThis reply stopped before its work was finished (").append(reply.getOutcome())
                   .append("). Nothing beyond the calls recorded here was done.");
            }
            ret.append("]");
        }
        return ret.toString();
    }

    private static String conversationKey(UseConversation conversation) {
        return conversationKey(conversation.getOrganizationId(), conversation.getId());
    }

    private static String conversationKey(String organizationId, String conversationId) {
        return organizationId + "--" + conversationId;
    }
}
