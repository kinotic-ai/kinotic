import type { WorkloadFailure, WorkloadProcess, WorkloadStatus } from '@kinotic-ai/management-api'

/**
 * A vm-manager node's view of one workload's status, reported to the orchestrator.
 */
export interface WorkloadStatusReport {

    /** Id of the workload the report is about. */
    workloadId: string

    /** The workload's status on the node. */
    status: WorkloadStatus

    /** The exit status of the workload's process once its run has ended, null while it has not. */
    exitCode: number | null

    /** Why the run failed, or null for a run that has not failed. */
    failure: WorkloadFailure | null

    /** What the process in the VM is doing, or null when the guest has reported nothing of it in this run. */
    process: WorkloadProcess | null

    /** How many times the node has started the workload's VM again; the report is of that run. */
    restartCount: number

    /** When the node starts the VM again, in epoch milliseconds, for a report of RESTARTING; null otherwise. */
    restartAt: number | null

    /** When the node recorded this status, in epoch milliseconds. */
    updated: number
}
