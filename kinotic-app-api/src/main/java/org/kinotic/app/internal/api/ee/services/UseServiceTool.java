package org.kinotic.app.internal.api.ee.services;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.app.api.model.use.UseApproval;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.domain.api.model.McpCallToolResult;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.springframework.ai.tool.definition.ToolDefinition;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.function.BiFunction;

/**
 * One function of a service the application's users may call, offered to the assistant as a tool. A call is made
 * as the user of the {@link UseTurn} it belongs to, to the function {@code callable} resolves for that
 * user and the call's arguments; a function not hinted read-only is called only once that user approves it.
 */
@RequiredArgsConstructor
public class UseServiceTool implements UseTool {

    private static final Duration CALL_TIMEOUT = Duration.ofSeconds(90);
    private static final String APPROVAL_ATTRIBUTE = "kinotic.tool.approval";
    private static final String DECLINED = "The user declined this action. Do not try it again unless they ask.";

    private final McpToolDefinition tool;
    private final BiFunction<ApplicationParticipant, String, Future<McpToolDefinition>> callable;
    private final McpToolDispatcher toolDispatcher;
    private final JsonMapper jsonMapper;

    @Override
    public ToolDefinition getToolDefinition() {
        return ToolDefinition.builder()
                             .name(tool.getName())
                             .description(tool.getDescription())
                             .inputSchema(tool.getInputSchema().toString())
                             .build();
    }

    @Override
    public Future<String> call(String toolInput, UseTurn turn) {
        Span span = turn.startToolSpan(tool.getName());
        // the function is resolved before the approval is decided, so the hints that decide it are those of the
        // function that is then called, whatever the listed tool said of an earlier registration
        return callable.apply(turn.getParticipant(), toolInput)
                       .compose(resolved -> {
                           Future<String> ret;
                           if (resolved == null) {
                               span.setStatus(StatusCode.ERROR, "unavailable");
                               ret = Future.succeededFuture("The function failed: This function is no longer available");
                           } else {
                               ret = callResolved(resolved, toolInput, turn, span);
                           }
                           return ret;
                       })
                       .recover(e -> {
                           span.recordException(e).setStatus(StatusCode.ERROR);
                           return Future.succeededFuture("The function failed: " + e.getMessage());
                       })
                       .onComplete(done -> span.end());
    }

    private Future<String> callResolved(McpToolDefinition resolved, String toolInput, UseTurn turn, Span span) {
        String title = resolved.getTitle() != null ? resolved.getTitle() : resolved.getName();
        span.setAttribute("kinotic.tool.title", title);
        Future<String> ret;
        if (resolved.getAnnotations().isReadOnlyHint()) {
            span.setAttribute(APPROVAL_ATTRIBUTE, "not_required");
            turn.reportProgress(title);
            ret = dispatch(resolved, toolInput, turn, span);
        } else {
            ret = turn.awaitApproval(new UseApproval(UUID.randomUUID().toString(), title, toolInput,
                                                            resolved.getAnnotations().isDestructiveHint()))
                      .compose(approved -> {
                          Future<String> answer;
                          if (approved) {
                              span.setAttribute(APPROVAL_ATTRIBUTE, "approved");
                              turn.reportProgress(title);
                              answer = dispatch(resolved, toolInput, turn, span);
                          } else {
                              span.setAttribute(APPROVAL_ATTRIBUTE, "declined");
                              answer = Future.succeededFuture(DECLINED);
                          }
                          return answer;
                      });
        }
        return ret;
    }

    private Future<String> dispatch(McpToolDefinition resolved, String toolInput, UseTurn turn, Span span) {
        Future<McpCallToolResult> reply;
        try {
            reply = toolDispatcher.dispatch(resolved, (ObjectNode) jsonMapper.readTree(toolInput), turn.getParticipant());
        } catch (RuntimeException e) {
            reply = Future.failedFuture(e);
        }
        return turn.within(reply, CALL_TIMEOUT)
                   .map(result -> {
                       String ret;
                       if (result.isError()) {
                           span.setStatus(StatusCode.ERROR, result.textContent());
                           ret = "The function failed: " + result.textContent();
                       } else {
                           ret = result.textContent();
                       }
                       return ret;
                   })
                   .recover(e -> {
                       String ret;
                       if (e instanceof TimeoutException) {
                           span.setStatus(StatusCode.ERROR, "timeout");
                           ret = "The function did not answer within " + CALL_TIMEOUT.toSeconds() + " seconds";
                       } else {
                           span.recordException(e).setStatus(StatusCode.ERROR);
                           ret = "The function failed: " + e.getMessage();
                       }
                       return Future.succeededFuture(ret);
                   });
    }
}
