package org.kinotic.domain.api.ee.services.use;

import org.kinotic.domain.api.ee.exceptions.UseTurnPausedException;
import org.kinotic.domain.api.ee.model.use.UseTokenUsage;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.context.Context;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import lombok.Getter;
import lombok.Setter;
import org.kinotic.domain.api.model.use.UseApproval;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseModelCall;
import org.kinotic.domain.api.model.use.UseStep;
import org.kinotic.domain.api.model.use.UseToolFailure;
import org.kinotic.domain.api.model.use.UseTranscriptEntry;
import org.kinotic.domain.api.model.use.UseTranscriptEntryType;
import org.kinotic.domain.api.model.use.UseTurnOutcome;
import org.kinotic.domain.api.model.use.UseTurnRecord;
import org.kinotic.domain.api.model.use.UseReportedIssue;
import org.kinotic.domain.api.model.use.UseViewInfo;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.Usage;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * One chat turn, as the assistant's tools see it: the signed-in user it acts for, where the tools report what they
 * are doing, the user's decision the turn carries on from, and the trace and the record of the turn. The turn's span and each tool call's span
 * follow the OpenTelemetry GenAI semantic conventions, and carry the organization and participant the turn acts
 * for, with the application and tenant of an application's user. The turn's span also carries the model that
 * answered and the tokens the turn's calls to it added up to.
 */
public class UseTurn {

    private static final String AGENT_NAME = "Kin";
    private static final Duration CONCURRENT_EMIT_RETRY = Duration.ofSeconds(1);
    // what a recorded step keeps of a call's arguments and of its answer, and a recorded failure of its answer
    private static final int MAX_STEP_INPUT = 300;
    private static final int MAX_STEP_RESULT = 600;
    private static final int MAX_FAILURE_ERROR = 300;

    /**
     * The participant of the chat call, whom every tool call is made as.
     */
    @Getter
    private final ScopedParticipant participant;

    /**
     * The events of the turn's stream from its start, replayed to each subscriber.
     */
    @Getter
    @Setter
    private Flux<UseEvent> events;

    private final UseTelemetry telemetry;
    private final Vertx vertx;
    private final Span span;
    private final Sinks.Many<UseEvent> toolEvents = Sinks.many().unicast().onBackpressureBuffer();
    private volatile UseApproval decided;
    private volatile boolean approved;
    private final AtomicLong inputTokens = new AtomicLong();
    private final AtomicLong outputTokens = new AtomicLong();
    private final AtomicLong cacheReadTokens = new AtomicLong();
    private final AtomicLong cacheWriteTokens = new AtomicLong();
    private final List<UseStep> steps = new CopyOnWriteArrayList<>();
    private final List<UseTranscriptEntry> transcript = new CopyOnWriteArrayList<>();
    private final List<UseModelCall> modelCalls = new CopyOnWriteArrayList<>();
    private final List<UseReportedIssue> reportedIssues = new CopyOnWriteArrayList<>();
    private final Instant started = Instant.now();

    /**
     * Whether a tool call that creates or replaces something, and so removes nothing, waits for the user's approval.
     */
    @Getter
    @Setter
    private volatile boolean confirmingChanges = true;

    /**
     * The model that gave the turn's latest answer, as the provider names it, or null before the first answer.
     */
    @Getter
    private volatile String model;

    /**
     * Starts the turn and the span that covers it, which {@link #end()} ends.
     *
     * @param participant    the participant of the chat call
     * @param conversationId the id of the conversation the turn belongs to
     * @param telemetry      what the turn reports its trace and its tokens through
     * @param vertx          times the turn's tool calls out
     */
    public UseTurn(ScopedParticipant participant, String conversationId, UseTelemetry telemetry, Vertx vertx) {
        this.participant = participant;
        this.telemetry = telemetry;
        this.vertx = vertx;
        // named and attributed by the OpenTelemetry GenAI semantic conventions for an agent invocation
        ParticipantScope scope = participant.getScope();
        this.span = telemetry.tracer().spanBuilder("invoke_agent " + AGENT_NAME)
                          .setAttribute("gen_ai.operation.name", "invoke_agent")
                          .setAttribute("gen_ai.agent.name", AGENT_NAME)
                          .setAttribute("gen_ai.conversation.id", conversationId)
                          .setAttribute("kinotic.organization.id", scope.organizationId())
                          .setAttribute("kinotic.participant.id", participant.getId())
                          .startSpan();
        if (scope.applicationId() != null) {
            span.setAttribute("kinotic.application.id", scope.applicationId());
        }
        if (scope.tenantId() != null) {
            span.setAttribute("kinotic.tenant.id", scope.tenantId());
        }
    }

    /**
     * @param type the scope a tool needs its user to act in
     * @return the participant of the chat call; fails when the turn's user acts in another scope
     */
    public <P extends ScopedParticipant> P requireParticipant(Class<P> type) {
        Validate.validState(type.isInstance(participant), "This tool is for a %s", type.getSimpleName());
        return type.cast(participant);
    }

    /**
     * Starts one tool call of the turn and its span, a child of the turn's span, for the caller to end.
     *
     * @param toolName the tool's name
     * @param input    the arguments the tool is called with, as JSON
     * @return the started call
     */
    public UseTurnStep startStep(String toolName, String input) {
        Span toolSpan = telemetry.tracer().spanBuilder("execute_tool " + toolName)
                                 .setParent(Context.current().with(span))
                                 .setAttribute("gen_ai.operation.name", "execute_tool")
                                 .setAttribute("gen_ai.tool.name", toolName)
                                 .startSpan();
        return new UseTurnStep(this, toolName, input, toolSpan);
    }

    /**
     * Records on the turn's span that the turn failed.
     */
    public void recordFailure(String reason) {
        span.setStatus(StatusCode.ERROR, reason);
    }

    /**
     * Records one answer of a model, adds what it used to the turn's totals, and counts its tokens for the model
     * that gave it.
     *
     * @param asked        when the model was asked
     * @param answer       the metadata of the answer that carries its usage, or null for an answer that failed
     *                     before the provider reported any
     * @param finishReason why the model stopped, as the provider names it, or null for an answer that failed
     * @param cutOff       whether the answer reached the model's output limit
     */
    public void recordModelCall(Instant asked, ChatResponseMetadata answer, String finishReason, boolean cutOff) {
        UseModelCall call = new UseModelCall().setStarted(Date.from(asked))
                                              .setDurationMs(Duration.between(asked, Instant.now()).toMillis())
                                              .setFinishReason(finishReason)
                                              .setCutOff(cutOff);
        if (answer != null && StringUtils.isNotBlank(answer.getModel())) {
            model = answer.getModel();
        }
        Usage usage = answer != null ? answer.getUsage() : null;
        if (usage != null && model != null) {
            long cacheRead = orZero(usage.getCacheReadInputTokens());
            long cacheWrite = orZero(usage.getCacheWriteInputTokens());
            // the provider's prompt tokens include what was read from the cache and written to it
            long input = orZero(usage.getPromptTokens()) - cacheRead - cacheWrite;
            long output = orZero(usage.getCompletionTokens());
            call.setInputTokens(input).setCacheReadTokens(cacheRead).setCacheWriteTokens(cacheWrite).setOutputTokens(output);
            inputTokens.addAndGet(input);
            outputTokens.addAndGet(output);
            cacheReadTokens.addAndGet(cacheRead);
            cacheWriteTokens.addAndGet(cacheWrite);
            countTokens("input", input);
            countTokens("cache_read", cacheRead);
            countTokens("cache_write", cacheWrite);
            countTokens("output", output);
        }
        modelCalls.add(call);
    }

    /**
     * @return the tokens the turn's answers have used so far
     */
    public UseTokenUsage usage() {
        return new UseTokenUsage(inputTokens.get(), cacheReadTokens.get(), cacheWriteTokens.get(), outputTokens.get());
    }

    /**
     * @return how many answers the model has given in the turn so far
     */
    public int modelCalls() {
        return modelCalls.size();
    }

    /**
     * Adds what the assistant said in one answer of the model to the turn's transcript.
     *
     * @param asked when the model was asked
     * @param said  the words of the answer, which may be none
     */
    public void recordAnswer(Instant asked, String said) {
        if (StringUtils.isNotBlank(said)) {
            transcript.add(new UseTranscriptEntry().setType(UseTranscriptEntryType.ANSWER)
                                                   .setStarted(Date.from(asked))
                                                   .setText(said));
        }
    }

    /**
     * Puts an issue the assistant reports on the record of the turn, which is flagged with the issue's flag.
     *
     * @param issue what the assistant reports
     */
    public void reportIssue(UseReportedIssue issue) {
        reportedIssues.add(issue);
    }

    // the call goes into the transcript whole and into the steps with the start of its arguments and of its answer
    void recordStep(UseTranscriptEntry call) {
        transcript.add(call);
        steps.add(new UseStep(call.getTool(), StringUtils.abbreviate(call.getInput(), MAX_STEP_INPUT),
                              StringUtils.abbreviate(call.getResult(), MAX_STEP_RESULT), call.getStarted(),
                              call.getDurationMs(), call.isFailed()));
    }

    /**
     * @return the tool calls the assistant has made in the turn so far, in the order it made them
     */
    public List<UseStep> steps() {
        return List.copyOf(steps);
    }

    /**
     * @return what the assistant has said and done in the turn so far, in full and in the order it did
     */
    public List<UseTranscriptEntry> transcript() {
        return List.copyOf(transcript);
    }

    /**
     * @param outcome how the turn ended
     * @return what the turn did from its start until now
     */
    public UseTurnRecord record(UseTurnOutcome outcome) {
        UseTokenUsage usage = usage();
        return new UseTurnRecord().setStarted(Date.from(started))
                                  .setEnded(new Date())
                                  .setOutcome(outcome)
                                  .setTraceId(span.getSpanContext().isValid() ? span.getSpanContext().getTraceId() : null)
                                  .setModel(model)
                                  .setToolCalls(steps.size())
                                  .setFailures(failures())
                                  .setReportedIssues(List.copyOf(reportedIssues))
                                  .setInputTokens(usage.input())
                                  .setCacheReadTokens(usage.cacheRead())
                                  .setCacheWriteTokens(usage.cacheWrite())
                                  .setOutputTokens(usage.output())
                                  .setModelCalls(List.copyOf(modelCalls));
    }

    // each failed call of the turn so far, with whether a later call of the same tool worked
    private List<UseToolFailure> failures() {
        List<UseTranscriptEntry> calls = transcript.stream()
                                                   .filter(entry -> entry.getType() == UseTranscriptEntryType.TOOL_CALL)
                                                   .toList();
        List<UseToolFailure> ret = new ArrayList<>();
        for (int i = 0; i < calls.size(); i++) {
            UseTranscriptEntry call = calls.get(i);
            if (call.isFailed()) {
                boolean recovered = calls.subList(i + 1, calls.size()).stream()
                                         .anyMatch(later -> later.getTool().equals(call.getTool()) && !later.isFailed());
                String error = StringUtils.abbreviate(StringUtils.substringBefore(StringUtils.strip(call.getResult()), "\n"),
                                                      MAX_FAILURE_ERROR);
                ret.add(new UseToolFailure(call.getTool(), call.getTitle(), error, recovered));
            }
        }
        return ret;
    }

    private static long orZero(Number tokens) {
        return tokens != null ? tokens.longValue() : 0;
    }

    /**
     * @return the events the turn's tools report, which complete when the turn {@link #end() ends}
     */
    public Flux<UseEvent> toolEvents() {
        return toolEvents.asFlux();
    }

    /**
     * Streams a one-line status of what a tool is doing.
     */
    public void reportProgress(String text) {
        toolEvents.emitNext(UseEvent.progress(text), retryConcurrentEmit());
    }

    /**
     * Shows the user the page at {@code url} beside the conversation, where the chat has room for it.
     */
    public void reportPreview(String url) {
        toolEvents.emitNext(UseEvent.preview(url), retryConcurrentEmit());
    }

    /**
     * Streams a view the assistant built, for the page to load.
     */
    public void reportView(UseViewInfo view) {
        toolEvents.emitNext(UseEvent.view(view), retryConcurrentEmit());
    }

    /**
     * Has the turn carry on from the user's decision on an action an earlier turn of the conversation ended at.
     *
     * @param approval the action the user decided on
     * @param approved whether the assistant may take it
     */
    public void carryOnFrom(UseApproval approval, boolean approved) {
        this.decided = approval;
        this.approved = approved;
    }

    /**
     * Asks whether the user approved an action. The decision the turn carries on from answers the one call it was
     * made on.
     *
     * @return whether the user approved the action, when the turn carries on from their decision on it; otherwise a
     * failure with a {@link UseTurnPausedException}, which ends the turn waiting for that decision
     */
    public Future<Boolean> decisionOn(UseApproval asked) {
        Future<Boolean> ret;
        if (carriesDecisionOn(asked.getTool(), asked.getArguments())) {
            decided = null;
            ret = Future.succeededFuture(approved);
        } else {
            ret = Future.failedFuture(new UseTurnPausedException(asked));
        }
        return ret;
    }

    /**
     * @return whether the turn carries on from the user's decision on this call of the tool, which
     * {@link #decisionOn} has yet to answer with
     */
    public boolean carriesDecisionOn(String tool, String arguments) {
        UseApproval answered = decided;
        return answered != null && answered.getTool().equals(tool) && answered.getArguments().equals(arguments);
    }

    /**
     * @return the answer, or a failure with a {@link TimeoutException} when it is not given within the timeout
     */
    public <T> Future<T> within(Future<T> answer, Duration timeout) {
        Promise<T> ret = Promise.promise();
        long expiry = vertx.setTimer(timeout.toMillis(), timer -> ret.tryFail(new TimeoutException()));
        answer.onComplete(answered -> {
            vertx.cancelTimer(expiry);
            if (answered.succeeded()) {
                ret.tryComplete(answered.result());
            } else {
                ret.tryFail(answered.cause());
            }
        });
        return ret.future();
    }

    // a tool's event and the answer's completion can be emitted at the same moment, and the sink serializes them by
    // retrying briefly. The handler's deadline runs from its creation, so each emission gets its own.
    private static Sinks.EmitFailureHandler retryConcurrentEmit() {
        return Sinks.EmitFailureHandler.busyLooping(CONCURRENT_EMIT_RETRY);
    }

    /**
     * Ends the turn's tool events and its span.
     */
    public void end() {
        toolEvents.emitComplete(retryConcurrentEmit());
        // a turn refused or failed before the model answered used nothing
        if (model != null) {
            span.setAttribute("gen_ai.response.model", model);
            // by the GenAI conventions the input tokens include those read from the cache and written to it
            span.setAttribute("gen_ai.usage.input_tokens", inputTokens.get() + cacheReadTokens.get() + cacheWriteTokens.get());
            span.setAttribute("gen_ai.usage.output_tokens", outputTokens.get());
            span.setAttribute("gen_ai.usage.cache_read.input_tokens", cacheReadTokens.get());
            span.setAttribute("gen_ai.usage.cache_creation.input_tokens", cacheWriteTokens.get());
        }
        span.end();
    }

    private void countTokens(String type, long tokens) {
        if (tokens > 0) {
            ParticipantScope scope = participant.getScope();
            AttributesBuilder attributes = Attributes.builder()
                                                     .put("kinotic.organization.id", scope.organizationId())
                                                     .put("gen_ai.response.model", model)
                                                     .put("gen_ai.token.type", type);
            if (scope.applicationId() != null) {
                attributes.put("kinotic.application.id", scope.applicationId());
            }
            telemetry.tokens().add(tokens, attributes.build());
        }
    }
}
