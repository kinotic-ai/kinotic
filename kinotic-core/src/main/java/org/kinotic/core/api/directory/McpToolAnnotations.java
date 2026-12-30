package org.kinotic.core.api.directory;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The MCP tool annotations: the tool's display title and its behavior hints.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class McpToolAnnotations {

    /**
     * The human-readable display title, equal to {@link McpToolDefinition#getTitle()}, for the MCP hosts and
     * directories that read it here; null when the tool has none.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String title;

    private boolean readOnlyHint;

    private boolean destructiveHint;

    private boolean idempotentHint;

    private boolean openWorldHint;
}
