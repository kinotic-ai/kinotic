/**
 * The annotations an MCP tool is served with: its display title, and the behavior hints declared by its @McpTool or
 * derived from its function's name.
 */
export interface McpToolAnnotations {

    /** The human-readable display title, the same as the tool's own, or null when the tool has none. */
    title?: string | null

    /** The tool does not modify its environment. */
    readOnlyHint: boolean

    /** The tool may perform destructive updates. */
    destructiveHint: boolean

    /** Repeated calls with the same arguments have no additional effect. */
    idempotentHint: boolean

    /** The tool reaches a system outside the platform, such as a third-party API. */
    openWorldHint: boolean
}
