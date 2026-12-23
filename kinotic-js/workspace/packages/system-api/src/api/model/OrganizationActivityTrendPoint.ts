/**
 * How many organizations the first rollup of one day recorded, and how many of them were active.
 */
export interface OrganizationActivityTrendPoint {

    /** The start of the day, in UTC. */
    day: string

    /** The number of organizations recorded that day. */
    organizationCount: number

    /** The number of those organizations that were active in the 7 days before that day's rollup. */
    activeCount: number

}
