package org.kinotic.app.internal.api.ee.services;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import lombok.Getter;
import lombok.Setter;
import org.kinotic.app.api.model.experience.ExperienceApproval;
import org.kinotic.app.api.model.experience.ExperienceEvent;
import org.kinotic.app.api.model.experience.ExperienceViewInfo;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeoutException;

/**
 * One chat turn, as the assistant's tools see it: the signed-in user it acts for, where the tools report what they
 * are doing, the approvals the turn waits on, and the trace of the turn. The turn's span and each tool call's span
 * follow the OpenTelemetry GenAI semantic conventions, and carry the organization, application, tenant and
 * participant the turn acts for.
 */
public class ExperienceTurn {

    private static final String AGENT_NAME = "Kinotic";
    private static final Duration APPROVAL_TIMEOUT = Duration.ofMinutes(10);
    private static final Duration CONCURRENT_EMIT_RETRY = Duration.ofSeconds(1);

    /**
     * The participant of the chat call, whom every tool call is made as.
     */
    @Getter
    private final ApplicationParticipant participant;

    /**
     * The events of the turn's stream from its start, replayed to each subscriber.
     */
    @Getter
    @Setter
    private Flux<ExperienceEvent> events;

    private final Tracer tracer;
    private final Vertx vertx;
    private final Span span;
    private final Sinks.Many<ExperienceEvent> toolEvents = Sinks.many().unicast().onBackpressureBuffer();
    private final ConcurrentMap<String, Promise<Boolean>> approvals = new ConcurrentHashMap<>();

    /**
     * Starts the turn and the span that covers it, which {@link #end()} ends.
     *
     * @param participant    the participant of the chat call
     * @param conversationId the id of the conversation the turn belongs to
     * @param tracer         traces the turn and its tool calls
     * @param vertx          times the turn's approvals and tool calls out
     */
    public ExperienceTurn(ApplicationParticipant participant, String conversationId, Tracer tracer, Vertx vertx) {
        this.participant = participant;
        this.tracer = tracer;
        this.vertx = vertx;
        // named and attributed by the OpenTelemetry GenAI semantic conventions for an agent invocation
        this.span = tracer.spanBuilder("invoke_agent " + AGENT_NAME)
                          .setAttribute("gen_ai.operation.name", "invoke_agent")
                          .setAttribute("gen_ai.agent.name", AGENT_NAME)
                          .setAttribute("gen_ai.conversation.id", conversationId)
                          .setAttribute("kinotic.organization.id", participant.getOrganizationId())
                          .setAttribute("kinotic.application.id", participant.getApplicationId())
                          .setAttribute("kinotic.participant.id", participant.getId())
                          .startSpan();
        if (participant.getTenantId() != null) {
            span.setAttribute("kinotic.tenant.id", participant.getTenantId());
        }
    }

    /**
     * Starts the span of one tool call of the turn, a child of the turn's span, for the caller to end.
     *
     * @param toolName the tool's name
     * @return the started span
     */
    public Span startToolSpan(String toolName) {
        return tracer.spanBuilder("execute_tool " + toolName)
                     .setParent(Context.current().with(span))
                     .setAttribute("gen_ai.operation.name", "execute_tool")
                     .setAttribute("gen_ai.tool.name", toolName)
                     .startSpan();
    }

    /**
     * Records on the turn's span that the turn failed.
     */
    public void recordFailure(String reason) {
        span.setStatus(StatusCode.ERROR, reason);
    }

    /**
     * @return the events the turn's tools report, which complete when the turn {@link #end() ends}
     */
    public Flux<ExperienceEvent> toolEvents() {
        return toolEvents.asFlux();
    }

    /**
     * Streams a one-line status of what a tool is doing.
     */
    public void reportProgress(String text) {
        toolEvents.emitNext(ExperienceEvent.progress(text), retryConcurrentEmit());
    }

    /**
     * Streams a view the assistant built, for the page to load.
     */
    public void reportView(ExperienceViewInfo view) {
        toolEvents.emitNext(ExperienceEvent.view(view), retryConcurrentEmit());
    }

    /**
     * Streams the approval to the user.
     *
     * @return whether the user approved, once they decide; false when the user declined, did not decide within
     * ten minutes, or the turn ended
     */
    public Future<Boolean> awaitApproval(ExperienceApproval approval) {
        Promise<Boolean> decision = Promise.promise();
        approvals.put(approval.getId(), decision);
        toolEvents.emitNext(ExperienceEvent.approvalRequired(approval), retryConcurrentEmit());
        long expiry = vertx.setTimer(APPROVAL_TIMEOUT.toMillis(), timer -> decision.tryComplete(false));
        return decision.future().onComplete(decided -> {
            vertx.cancelTimer(expiry);
            approvals.remove(approval.getId());
        });
    }

    /**
     * Gives the user's decision to the tool waiting on the approval.
     *
     * @return false when the turn waits on no approval with the id
     */
    public boolean decide(String approvalId, boolean approved) {
        Promise<Boolean> decision = approvals.get(approvalId);
        return decision != null && decision.tryComplete(approved);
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
     * Ends the turn's tool events and its span, and declines every approval still waiting.
     */
    public void end() {
        approvals.values().forEach(decision -> decision.tryComplete(false));
        toolEvents.emitComplete(retryConcurrentEmit());
        span.end();
    }
}
