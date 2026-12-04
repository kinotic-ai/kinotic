package org.kinotic.domain.api.model;

/**
 * What a dispatched MCP tool call came back with.
 *
 * @param text  the function's result as JSON, or why the call failed
 * @param error whether the call failed
 */
public record McpToolReply(String text, boolean error) {
}
