/**
 * The lifecycle state of a recorded execution, shared by JobRuns and TaskRecords.
 */
export enum ExecutionStatus {
    /**
     * The execution has been discovered but has not started. Only TaskRecords carry this
     * status: a task is recorded PENDING the moment it becomes known. A record that keeps
     * this status after its JobRun reached a terminal status was never reached.
     */
    PENDING = 'PENDING',
    /**
     * The execution is currently in progress. A TaskRecord that keeps this status after its
     * JobRun reached a terminal status indicates the task never finished.
     */
    RUNNING = 'RUNNING',
    /**
     * The execution finished successfully.
     */
    COMPLETED = 'COMPLETED',
    /**
     * The execution finished, though a task its job does not need to complete failed within it.
     * The TaskRecord of the task that failed is FAILED.
     */
    WARNING = 'WARNING',
    /**
     * The execution terminated with a failure.
     */
    FAILED = 'FAILED',
    /**
     * The execution was cancelled before it finished.
     */
    CANCELLED = 'CANCELLED'
}
