/**
 * The current status of a workload. One run of its VM moves through these in order and only forward:
 * pending, starting, running, restarting, stopping, then ended. A detached workload's node starts its
 * VM again after it ends, which begins the next run, counted by the workload's restartCount, at starting.
 */
export enum WorkloadStatus {
    PENDING = 'PENDING',
    STARTING = 'STARTING',
    RUNNING = 'RUNNING',
    /** The VM of a detached workload ended, and its node starts it again at the workload's restartAt. */
    RESTARTING = 'RESTARTING',
    /** Asked to stop: the node stops the VM and the workload ends. */
    STOPPING = 'STOPPING',
    STOPPED = 'STOPPED',
    FAILED = 'FAILED'
}
