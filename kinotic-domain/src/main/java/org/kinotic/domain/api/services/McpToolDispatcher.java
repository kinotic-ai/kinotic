package org.kinotic.domain.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.core.api.security.Participant;
import org.kinotic.domain.api.model.McpToolReply;
import tools.jackson.databind.node.ObjectNode;

/**
 * Calls the function an {@link McpToolDefinition} names, as a participant.
 */
public interface McpToolDispatcher {

    /**
     * Sends the arguments to the tool's function as named arguments and completes with its single reply. A
     * service failure (offline, invocation error) completes normally with an {@link McpToolReply#error() error}
     * reply.
     *
     * @param tool        the tool, carrying the CRI of its function
     * @param arguments   the arguments object, forwarded verbatim to the service
     * @param participant the caller, propagated as the event sender
     * @return a future completing with the reply; failed with {@link IllegalArgumentException} when the participant
     *         may not address the tool's function
     */
    Future<McpToolReply> dispatch(McpToolDefinition tool, ObjectNode arguments, Participant participant);
}
