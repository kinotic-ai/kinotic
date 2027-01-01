package org.kinotic.system.api.model.workload;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.management.api.model.workload.WorkloadFailure;
import org.kinotic.management.api.model.workload.WorkloadProcess;
import org.kinotic.management.api.model.workload.WorkloadStatus;

/**
 * A vm-manager node's view of one workload's status, reported to the orchestrator.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class WorkloadStatusReport {

    /**
     * Id of the workload the report is about.
     */
    private String workloadId;

    /**
     * The workload's status on the node.
     */
    private WorkloadStatus status;

    /**
     * The exit status of the workload's process once its run has ended, null while it has not.
     */
    private Integer exitCode;

    /**
     * Why the run failed, or null for a run that has not failed.
     */
    private WorkloadFailure failure;

    /**
     * What the process in the VM is doing, or null when the guest has reported nothing of it in this run.
     */
    private WorkloadProcess process;

    /**
     * How many times the node has started the workload's VM again; the report is of that run.
     */
    private int restartCount;

    /**
     * When the node starts the VM again, in epoch milliseconds, for a report of
     * {@link WorkloadStatus#RESTARTING}; null otherwise.
     */
    private Long restartAt;

    /**
     * When the node recorded this status, in epoch milliseconds.
     */
    private long updated;
}
