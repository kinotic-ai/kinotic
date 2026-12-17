package org.kinotic.domain.api.ee.services.use;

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
 * {@link UseTurn} it belongs to, with a status line and a span like a call to a service's function.
 */
@RequiredArgsConstructor
public class UseFunctionTool implements UseTool {

    /** The name the model calls the tool by. */
    private final String name;
    /** Answers the status line a call shows the user, from the call's input and its turn. */
    private final BiFunction<Map<String, Object>, UseTurn, Future<String>> title;
    /** What the tool does, for the model. */
    private final String description;
    /** The JSON schema of the tool's input, an object. */
    private final String inputSchema;
    /** How long a call waits for the function's answer. */
    private final Duration timeout;
    /** Answers a call from its input and its turn; a failure is answered to the model as text. */
    private final BiFunction<Map<String, Object>, UseTurn, Future<String>> function;

    /**
     * A tool whose every call shows the user the same status line.
     */
    public UseFunctionTool(String name, String title, String description, String inputSchema, Duration timeout,
                           BiFunction<Map<String, Object>, UseTurn, Future<String>> function) {
        this(name, (input, turn) -> Future.succeededFuture(title), description, inputSchema, timeout, function);
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return ToolDefinition.builder().name(name).description(description).inputSchema(inputSchema).build();
    }

    @Override
    public Future<String> call(String toolInput, UseTurn turn) {
        Span span = turn.startToolSpan(name);
        Future<String> answer;
        try {
            Map<String, Object> input = new JsonObject(toolInput).getMap();
            answer = title.apply(input, turn).compose(statusLine -> {
                turn.reportProgress(statusLine);
                return function.apply(input, turn);
            });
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
                   .onSuccess(result -> turn.recordStep(name, toolInput, result))
                   .onComplete(done -> span.end());
    }
}
