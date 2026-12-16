/**
 * Why one of a project's deployment workloads failed, as the workload reported it before it exited.
 */
export interface WorkloadFailure {

    /**
     * The workload that failed.
     */
    readonly workloadId: string

    /**
     * The step that failed and the end of what it printed.
     */
    readonly reason: string

}
