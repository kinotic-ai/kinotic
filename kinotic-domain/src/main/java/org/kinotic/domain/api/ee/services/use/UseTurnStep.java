package org.kinotic.domain.api.ee.services.use;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import org.apache.commons.lang3.StringUtils;
import org.kinotic.domain.api.model.use.UseStep;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * One tool call of a chat turn while it runs. The tool that makes the call says what happened to it here, which
 * goes on the call's span and, when the call {@link #end ends}, into the turn's record of its steps, which keeps
 * the start of the call's arguments and of its answer.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class UseTurnStep {

    // what a recorded step keeps of a call's arguments and of its answer
    private static final int MAX_STEP_INPUT = 300;
    private static final int MAX_STEP_RESULT = 600;

    private final UseTurn turn;
    private final String tool;
    private final String input;
    private final Span span;
    private final Instant started = Instant.now();

    private volatile boolean failed;

    /**
     * Sets an attribute of the call's span.
     */
    public void setAttribute(String key, String value) {
        span.setAttribute(key, value);
    }

    /**
     * Marks the call failed.
     *
     * @param reason why it failed, in a word or a sentence
     */
    public void fail(String reason) {
        failed = true;
        span.setStatus(StatusCode.ERROR, reason);
    }

    /**
     * Marks the call failed with the exception that failed it.
     */
    public void fail(Throwable cause) {
        failed = true;
        span.recordException(cause).setStatus(StatusCode.ERROR);
    }

    /**
     * Marks the call failed because it did not answer in time.
     *
     * @param timeout how long the call was given
     * @return what to answer the model in the call's place
     */
    public String timedOut(Duration timeout) {
        fail("timeout");
        return "The call did not answer within " + timeout.toSeconds() + " seconds. It may still have completed: check "
               + "whether it did what it was called for before you call it again or report that it failed.";
    }

    /**
     * Ends the call without recording it as a step of the turn: it waits for the user's approval, and is made
     * again once they decide.
     */
    public void cancel() {
        span.end();
    }

    /**
     * Ends the call and records it as the turn's next step.
     *
     * @param result what the call answered the model
     */
    public void end(String result) {
        turn.recordStep(new UseStep(tool, StringUtils.abbreviate(input, MAX_STEP_INPUT),
                                    StringUtils.abbreviate(result, MAX_STEP_RESULT), Date.from(started),
                                    Duration.between(started, Instant.now()).toMillis(), failed));
        span.end();
    }
}
