/** How many of a set of organizations reached each step from signing up to using Kinotic, as of the last rollup. */
export interface ActivityFunnel {

    /** The number of organizations. */
    organizationCount: number

    /** The number of organizations whose users connected an LLM assistant. */
    llmConnectedCount: number

    /** The number of organizations for which Kin took a turn building an application. */
    builtWithKinCount: number

    /** The number of organizations with at least one application. */
    withApplicationCount: number

    /** The number of organizations with at least one project, which holds the code of an application in its repository. */
    withProjectCount: number

    /** The number of organizations that deployed code of their own, past a project's starter template. */
    deployedCount: number

    /** The number of organizations that were active in the last 7 days. */
    activeLast7DaysCount: number

}
