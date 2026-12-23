package org.kinotic.domain.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.model.McpCallToolResult;
import tools.jackson.databind.node.ObjectNode;

/**
 * Calls the function an {@link McpToolDefinition} names, as a participant.
 */
public interface McpToolDispatcher {

    /**
     * Sends the arguments to the tool's function as named arguments and completes with its single reply, once the
     * function's own check admits the participant with those arguments. A refusal by that check and a service
     * failure (offline, invocation error) complete normally with an {@link McpCallToolResult#isError() error} result.
     *
     * @param tool        the tool, carrying the CRI of its function
     * @param arguments   the arguments object, forwarded verbatim to the service
     * @param participant the caller, propagated as the event sender
     * @return a future completing with the result; failed with {@link IllegalArgumentException} when the participant
     *         may not address the tool's function, and with the check's own failure when the check cannot be made
     */
    Future<McpCallToolResult> dispatch(McpToolDefinition tool, ObjectNode arguments, Participant participant);
}
