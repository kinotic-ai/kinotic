package org.kinotic.management.internal.api.rest.mcp;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.kinotic.management.internal.api.rest.mcp.model.McpCallToolResult;
import org.springframework.stereotype.Component;
import tools.jackson.databind.node.ObjectNode;

/**
 * Dispatches an MCP {@code tools/call} through the existing RPC path: the tool resolves to its stored CRI, the
 * arguments object is forwarded verbatim with the named-arguments content type, and the single reply becomes the
 * tool result.
 */
@Component
@RequiredArgsConstructor
public class McpToolInvoker {

    private final ServiceDirectory serviceDirectory;
    private final McpToolDispatcher toolDispatcher;

    /**
     * Invokes the named tool for the given participant and completes with the MCP {@code tools/call} result node.
     * Service failures (offline, invocation error) complete normally with an {@code isError} result; an
     * unknown tool fails the future with {@link IllegalArgumentException}.
     * @param toolName the MCP tool name to invoke
     * @param arguments the MCP arguments object, forwarded verbatim to the service
     * @param participant the authenticated caller, propagated as the event sender
     * @return a future completing with the {@code tools/call} result node
     */
    public Future<McpCallToolResult> invoke(String toolName, ObjectNode arguments, ScopedParticipant participant) {
        ParticipantScope callerScope = participant.getScope();
        // resolution uses the caller-visible query, so zone visibility is enforced by the lookup itself
        return serviceDirectory.findMcpToolByName(toolName, callerScope.organizationId(), callerScope.applicationId())
                               .compose(tool -> {
                                   Future<McpCallToolResult> ret;
                                   if (tool == null) {
                                       ret = Future.failedFuture(new IllegalArgumentException("Unknown tool: " + toolName));
                                   } else {
                                       ret = toolDispatcher.dispatch(tool, arguments, participant)
                                                           .map(reply -> reply.error()
                                                                   ? McpCallToolResult.error(reply.text())
                                                                   : McpCallToolResult.text(reply.text()));
                                   }
                                   return ret;
                               });
    }
}
