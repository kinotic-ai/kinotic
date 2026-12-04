package org.kinotic.app.internal.api.ee.services;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.app.api.model.experience.ExperienceApproval;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.domain.api.model.McpToolReply;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * One function of a service the application's users may call, offered to the assistant as a tool. A call is made
 * as the user of the {@link ExperienceTurn} it belongs to; a function not hinted read-only is called only once
 * that user approves it.
 */
@RequiredArgsConstructor
public class ExperienceServiceTool implements ToolCallback {

    /**
     * The {@link ToolContext} key of the {@link ExperienceTurn} a tool call belongs to.
     */
    public static final String TURN = "turn";

    private static final Duration CALL_TIMEOUT = Duration.ofSeconds(90);
    private static final String APPROVAL_ATTRIBUTE = "kinotic.tool.approval";
    private static final String DECLINED = "The user declined this action. Do not try it again unless they ask.";

    private final McpToolDefinition tool;
    private final ServiceDirectory serviceDirectory;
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
    public String call(String toolInput) {
        throw new UnsupportedOperationException("A service tool is called for the user of a chat turn");
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        ExperienceTurn turn = (ExperienceTurn) toolContext.getContext().get(TURN);
        String title = tool.getTitle() != null ? tool.getTitle() : tool.getName();
        Span span = turn.startToolSpan(tool.getName());
        span.setAttribute("kinotic.tool.title", title);
        String ret;
        try {
            if (tool.getAnnotations().isReadOnlyHint()) {
                span.setAttribute(APPROVAL_ATTRIBUTE, "not_required");
                turn.reportProgress(title);
                ret = dispatch(toolInput, turn.getParticipant(), span);
            } else if (turn.awaitApproval(new ExperienceApproval(UUID.randomUUID().toString(), title, toolInput,
                                                                 tool.getAnnotations().isDestructiveHint()))) {
                span.setAttribute(APPROVAL_ATTRIBUTE, "approved");
                turn.reportProgress(title);
                ret = dispatch(toolInput, turn.getParticipant(), span);
            } else {
                span.setAttribute(APPROVAL_ATTRIBUTE, "declined");
                ret = DECLINED;
            }
        } finally {
            span.end();
        }
        return ret;
    }

    // tools run on Spring AI's boundedElastic workers, so blocking on the reply is allowed here
    private String dispatch(String toolInput, ApplicationParticipant participant, Span span) {
        ObjectNode arguments = (ObjectNode) jsonMapper.readTree(toolInput);
        // the listed tool carries no CRI, and the lookup as the participant's scope decides again that they may call it
        Future<McpToolReply> reply =
                serviceDirectory.findMcpToolByName(tool.getName(), participant.getOrganizationId(), participant.getApplicationId())
                                .compose(callable -> callable != null
                                        ? toolDispatcher.dispatch(callable, arguments, participant)
                                        : Future.succeededFuture(new McpToolReply("This function is no longer available", true)));
        String ret;
        try {
            McpToolReply result = reply.toCompletionStage().toCompletableFuture().get(CALL_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
            if (result.error()) {
                span.setStatus(StatusCode.ERROR, result.text());
                ret = "The function failed: " + result.text();
            } else {
                ret = result.text();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ret = "The call was interrupted";
        } catch (ExecutionException e) {
            span.recordException(e.getCause()).setStatus(StatusCode.ERROR);
            ret = "The function failed: " + e.getCause().getMessage();
        } catch (TimeoutException e) {
            span.setStatus(StatusCode.ERROR, "timeout");
            ret = "The function did not answer within " + CALL_TIMEOUT.toSeconds() + " seconds";
        }
        return ret;
    }
}
