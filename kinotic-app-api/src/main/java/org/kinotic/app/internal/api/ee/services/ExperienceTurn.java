package org.kinotic.app.internal.api.ee.services;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.kinotic.app.api.model.experience.ExperienceApproval;
import org.kinotic.app.api.model.experience.ExperienceEvent;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * One chat turn, as the assistant's tools see it: the signed-in user it acts for, where the tools report what they
 * are doing, and the approvals the turn waits on.
 */
@RequiredArgsConstructor
public class ExperienceTurn {

    private static final Duration APPROVAL_TIMEOUT = Duration.ofMinutes(10);
    // a tool's event and the answer's completion can be emitted at the same moment; the sink serializes them by
    // retrying briefly
    private static final Sinks.EmitFailureHandler RETRY_CONCURRENT_EMIT = Sinks.EmitFailureHandler.busyLooping(Duration.ofSeconds(1));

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

    private final Sinks.Many<ExperienceEvent> toolEvents = Sinks.many().unicast().onBackpressureBuffer();
    private final ConcurrentMap<String, CompletableFuture<Boolean>> approvals = new ConcurrentHashMap<>();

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
        toolEvents.emitNext(ExperienceEvent.progress(text), RETRY_CONCURRENT_EMIT);
    }

    /**
     * Streams the approval and blocks the calling tool until the user decides it.
     *
     * @return whether the user approved; false when the user declined, did not decide within ten minutes, or the
     * turn ended
     */
    public boolean awaitApproval(ExperienceApproval approval) {
        CompletableFuture<Boolean> decision = new CompletableFuture<>();
        approvals.put(approval.getId(), decision);
        toolEvents.emitNext(ExperienceEvent.approvalRequired(approval), RETRY_CONCURRENT_EMIT);
        boolean ret;
        try {
            ret = decision.get(APPROVAL_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ret = false;
        } catch (ExecutionException | TimeoutException e) {
            ret = false;
        } finally {
            approvals.remove(approval.getId());
        }
        return ret;
    }

    /**
     * Gives the user's decision to the tool waiting on the approval.
     *
     * @return false when the turn waits on no approval with the id
     */
    public boolean decide(String approvalId, boolean approved) {
        CompletableFuture<Boolean> decision = approvals.get(approvalId);
        return decision != null && decision.complete(approved);
    }

    /**
     * Ends the turn's tool events and declines every approval still waiting.
     */
    public void end() {
        approvals.values().forEach(decision -> decision.complete(false));
        toolEvents.emitComplete(RETRY_CONCURRENT_EMIT);
    }
}
