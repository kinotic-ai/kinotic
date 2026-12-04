package org.kinotic.app.internal.api.ee.services;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.vertx.core.Future;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.definition.ToolDefinition;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import java.util.function.BiFunction;

/**
 * A tool the assistant has that this server answers itself. A call runs the tool's function for the
 * {@link ExperienceTurn} it belongs to, with a status line and a span like a call to a service's function.
 */
@RequiredArgsConstructor
public class ExperienceFunctionTool implements ExperienceTool {

    /** The name the model calls the tool by. */
    private final String name;
    /** The status line a call shows the user. */
    private final String title;
    /** What the tool does, for the model. */
    private final String description;
    /** The JSON schema of the tool's input, an object. */
    private final String inputSchema;
    /** How long a call waits for the function's answer. */
    private final Duration timeout;
    /** Answers a call from its input and its turn; a failure is answered to the model as text. */
    private final BiFunction<Map<String, Object>, ExperienceTurn, Future<String>> function;

    @Override
    public ToolDefinition getToolDefinition() {
        return ToolDefinition.builder().name(name).description(description).inputSchema(inputSchema).build();
    }

    @Override
    public Future<String> call(String toolInput, ExperienceTurn turn) {
        Span span = turn.startToolSpan(name);
        turn.reportProgress(title);
        Future<String> answer;
        try {
            answer = function.apply(new JsonObject(toolInput).getMap(), turn);
        } catch (RuntimeException e) {
            answer = Future.failedFuture(e);
        }
        return turn.within(answer, timeout)
                   .recover(e -> {
                       String ret;
                       if (e instanceof TimeoutException) {
                           span.setStatus(StatusCode.ERROR, "timeout");
                           ret = "The call did not answer within " + timeout.toSeconds() + " seconds";
                       } else {
                           span.recordException(e).setStatus(StatusCode.ERROR);
                           ret = "The call failed: " + e.getMessage();
                       }
                       return Future.succeededFuture(ret);
                   })
                   .onComplete(done -> span.end());
    }
}
