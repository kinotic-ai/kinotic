package org.kinotic.management.api.model.workload;

import java.util.Date;

/**
 * What one write records of a {@link Workload}'s run: its status, and the detail its node or the server
 * knows of it.
 *
 * @param status       the run's status
 * @param exitCode     the exit code of the run's process, or null to leave the recorded one as it is
 * @param failure      why the run failed, or null to leave the recorded one as it is
 * @param process      what the process in the VM is doing, or null to leave the recorded one as it is
 * @param restartCount how many times the node has started the VM again, the run this is of; null for a
 *                     write about the recorded run, which leaves the count as it is
 * @param restartAt    when the node starts the VM again, for a run {@link WorkloadStatus#RESTARTING}; null otherwise
 */
public record WorkloadRun(WorkloadStatus status, Integer exitCode, WorkloadFailure failure, WorkloadProcess process,
                          Integer restartCount, Date restartAt) {

    /**
     * A write of the given status about the recorded run, with no detail.
     */
    public static WorkloadRun of(WorkloadStatus status) {
        return new WorkloadRun(status, null, null, null, null, null);
    }

    /**
     * A write of the given status about the recorded run, with why it failed.
     */
    public static WorkloadRun failed(WorkloadStatus status, WorkloadFailure failure) {
        return new WorkloadRun(status, null, failure, null, null, null);
    }
}
