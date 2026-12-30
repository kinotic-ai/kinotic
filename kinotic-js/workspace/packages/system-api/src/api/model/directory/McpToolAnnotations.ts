/**
 * The behavior hints an MCP tool is served with, declared by its @McpTool or derived from its function's name.
 */
export interface McpToolAnnotations {

    /** The tool does not modify its environment. */
    readOnlyHint: boolean

    /** The tool may perform destructive updates. */
    destructiveHint: boolean

    /** Repeated calls with the same arguments have no additional effect. */
    idempotentHint: boolean

    /** The tool reaches a system outside the platform, such as a third-party API. */
    openWorldHint: boolean
}
