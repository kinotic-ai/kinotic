package org.kinotic.app.internal.api.ee.services;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.vertx.core.Future;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiFunction;

/**
 * Makes the tools the assistant has that this server answers itself. A call runs the tool's function for the
 * {@link ExperienceTurn} it belongs to, with a status line and a span like a call to a service's function.
 */
public final class ExperienceFunctionTool {

    private ExperienceFunctionTool() {
    }

    /**
     * @param name        the name the model calls the tool by
     * @param title       the status line a call shows the user
     * @param description what the tool does, for the model
     * @param inputSchema the JSON schema of the tool's input, an object
     * @param timeout     how long a call waits for the function's answer
     * @param function    answers a call from its input and its turn; a failure is answered to the model as text
     * @return the tool
     */
    public static ToolCallback create(String name, String title, String description, String inputSchema, Duration timeout,
                                      BiFunction<Map<String, Object>, ExperienceTurn, Future<String>> function) {
        BiFunction<Map<String, Object>, ToolContext, String> call = (input, toolContext) -> {
            ExperienceTurn turn = (ExperienceTurn) toolContext.getContext().get(ExperienceServiceTool.TURN);
            Span span = turn.startToolSpan(name);
            turn.reportProgress(title);
            String ret;
            try {
                // tools run on Spring AI's boundedElastic workers, so blocking on the answer is allowed here
                ret = function.apply(input, turn).toCompletionStage().toCompletableFuture()
                              .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                ret = "The call was interrupted";
            } catch (ExecutionException e) {
                span.recordException(e.getCause()).setStatus(StatusCode.ERROR);
                ret = "The call failed: " + e.getCause().getMessage();
            } catch (TimeoutException e) {
                span.setStatus(StatusCode.ERROR, "timeout");
                ret = "The call did not answer within " + timeout.toSeconds() + " seconds";
            } finally {
                span.end();
            }
            return ret;
        };
        return FunctionToolCallback.builder(name, call)
                                   .description(description)
                                   .inputSchema(inputSchema)
                                   .inputType(Map.class)
                                   .build();
    }
}
