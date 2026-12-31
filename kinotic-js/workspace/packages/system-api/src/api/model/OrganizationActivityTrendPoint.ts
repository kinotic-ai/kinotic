/**
 * How many organizations there were on one day, and how many of them built that day.
 */
export interface OrganizationActivityTrendPoint {

    /** The start of the day, in UTC. */
    day: string

    /** The number of organizations created by the end of that day. */
    organizationCount: number

    /** The number of those organizations for which Kin or a connected LLM assistant built that day. */
    activeCount: number

}
