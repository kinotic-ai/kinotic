/** How many of a set of organizations reached each step from signing up to using Kinotic, as of the last daily rollup. */
export interface ActivityFunnel {

    /** The number of organizations. */
    organizationCount: number

    /** The number of organizations whose users connected an LLM assistant. */
    llmConnectedCount: number

    /** The number of organizations with at least one application. */
    withApplicationCount: number

    /** The number of organizations that were active in the last 7 days. */
    activeLast7DaysCount: number

}
