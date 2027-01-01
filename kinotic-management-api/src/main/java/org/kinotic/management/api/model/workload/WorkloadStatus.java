package org.kinotic.management.api.model.workload;

import lombok.Getter;

/**
 * Represents the current status of a {@link Workload}. One run of its VM moves through these in order
 * and only forward: pending, starting, running, restarting, stopping, then ended, where the two ended
 * statuses share one rank since a workload ends once. A detached workload's node starts its VM again
 * after it ends, which begins the next run, counted by {@link Workload#getRestartCount()}, at starting.
 */
public enum WorkloadStatus {
    PENDING(0),
    STARTING(1),
    RUNNING(2),
    /** The VM of a detached workload ended, and its node starts it again at {@link Workload#getRestartAt()}. */
    RESTARTING(3),
    /** Asked to stop: the node stops the VM and the workload ends. */
    STOPPING(4),
    STOPPED(5),
    FAILED(5);

    /**
     * Where this status falls in a run: a status of a lower rank comes earlier, and the two ended
     * statuses share the highest.
     */
    @Getter
    private final int rank;

    WorkloadStatus(int rank) {
        this.rank = rank;
    }

    /**
     * True when this run of the workload has ended — the guest is no longer executing and the
     * node removes its VM.
     */
    public boolean isComplete() {
        return this == STOPPED || this == FAILED;
    }

    /**
     * True while the workload is assigned to its node and holds room there: placed and not yet ended.
     * A stop the node has not answered counts, since the VM may still be there.
     */
    public boolean isOpen() {
        return this == STARTING || this == RUNNING || this == RESTARTING || this == STOPPING;
    }
}
