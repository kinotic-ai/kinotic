import type { ServiceDirectoryEntry } from '@kinotic-ai/core'
import type { McpToolDefinition } from '@/api/model/directory/McpToolDefinition'

/**
 * A service as the service directory holds it: what its runtime registered, where it is addressed, the MCP tools
 * it serves and whether it is online. Scope is structural: organizationId and applicationId both null mean a
 * system service.
 */
export interface RegisteredService extends Omit<ServiceDirectoryEntry, 'applicationId'> {

    /** The service's qualified name, zone.namespace.name, omitting unset parts. */
    id: string

    /** The address liveness is observed on, srv://[zone~]namespace.name. */
    serviceAddress: string

    /** The owning organization, or null for a system service. */
    organizationId: string | null

    /** The owning application, or null for a system or organization-level service. */
    applicationId: string | null

    /** The project the service was deployed from, or null. */
    projectId: string | null

    namespace: string | null

    name: string

    description: string | null

    /** True when any function is exposed as an MCP tool. */
    mcpExposed: boolean

    /** The MCP tools the service serves. */
    mcpTools: McpToolDefinition[] | null

    /** True while the service has a registered handler. */
    online: boolean

    /** When the service last went online or offline, or null when it never has. */
    lastStatusChange: string | null
}
