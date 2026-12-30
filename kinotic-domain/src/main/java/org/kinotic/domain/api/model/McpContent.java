package org.kinotic.domain.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * One MCP content item; a tool call answers with text content.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class McpContent {

    private McpContentType type;

    private String text;
}
