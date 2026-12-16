import type { Identifiable } from '@kinotic-ai/core'

/**
 * One organization's activity on one day, as the daily rollup recorded it, so its activity can be followed over time.
 * Keyed by the organization's id and the day.
 */
export interface OrganizationActivitySnapshot extends Identifiable<string> {

    /** The organization's id and the day, as `<organizationId>:<yyyy-MM-dd>`. */
    id: string

    /** The organization's id. */
    organizationId: string

    /** The start of the day, in UTC, the snapshot is of. */
    day: string

    /** Whether the organization was active in the 7 days before the rollup. */
    active: boolean

    /** The number of the organization's applications. */
    applicationCount: number

    /** The number of users of the organization. */
    memberCount: number

    /** The number of users of all the organization's applications. */
    applicationUserCount: number

    /** The number of users of the organization who signed in in the 7 days before the rollup. */
    activeMembersLast7Days: number

    /** The number of users of the organization's applications who signed in in the 7 days before the rollup. */
    activeApplicationUsersLast7Days: number

    /** The number of LLM assistants and other MCP hosts the organization's users connected. */
    llmConnectionCount: number

    /** The number of the organization's project deploys started in the 7 days before the rollup. */
    deploysLast7Days: number

    /** The number of assistant conversations in the organization's applications updated in the 7 days before the rollup. */
    conversationsLast7Days: number

}
