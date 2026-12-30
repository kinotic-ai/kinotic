import type { Identifiable } from '@kinotic-ai/core'

/**
 * One organization's activity on one day, as the day's first rollup recorded it, so its activity can be followed over time.
 * Keyed by the organization's id and the day.
 */
export interface OrganizationActivitySnapshot extends Identifiable<string> {

    /** The organization's id and the day, as `<organizationId>:<yyyy-MM-dd>`. */
    id: string

    /** The organization's id. */
    organizationId: string

    /** The start of the day, in UTC, the snapshot is of. */
    '@timestamp': string

    /** Whether the organization was active in the 7 days before the rollup. */
    active: boolean

    /** The number of the organization's applications. */
    applicationCount: number

    /** The number of users of the organization. */
    memberCount: number

    /** The number of users of all the organization's applications. */
    applicationUserCount: number

    /** The number of LLM assistants and other MCP hosts the organization's users connected. */
    llmConnectionCount: number

    /** The number of service calls the organization's users made in the 7 days before the rollup. */
    memberCallsLast7Days: number

    /** The number of service calls the users of the organization's applications made in the 7 days before the rollup. */
    applicationUserCallsLast7Days: number

    /** The number of tool calls the organization's connected LLM assistants made in the 7 days before the rollup. */
    llmCallsLast7Days: number

    /** The number of turns Kin took building the organization's applications in the 7 days before the rollup. */
    builderTurnsLast7Days: number

    /** The number of those turns a reviewer should look at, such as one that failed or was cut off. */
    flaggedBuilderTurnsLast7Days: number

}
