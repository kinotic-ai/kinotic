import type { McpToolAnnotations } from '@/api/model/directory/McpToolAnnotations'

/**
 * An MCP tool as the service directory serves it in a tools/list: one function of a service that an MCP host
 * may call through the /mcp endpoint.
 */
export interface McpToolDefinition {

    /** The MCP tool name, unique system wide: the base 36 XXHash128 of the service's qualified name plus the function. */
    name: string

    /** The human-readable display title, or null when the tool has none. */
    title?: string | null

    /** What the tool does, in the words an LLM reads to decide whether to call it. */
    description: string

    /** The tool's input schema, a JSON Schema object. */
    inputSchema: Record<string, unknown>

    /** The CRI of the function a call is dispatched to. */
    cri?: string | null

    /** The behavior hints served as the MCP tool annotations. */
    annotations: McpToolAnnotations
}
