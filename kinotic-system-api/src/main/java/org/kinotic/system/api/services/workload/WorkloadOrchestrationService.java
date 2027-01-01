package org.kinotic.system.api.services.workload;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadStatus;

import java.util.List;

/**
 * Service responsible for orchestrating workload deployment across the cluster: it places each
 * workload on a node with room for it and records it there, and the node's vm-manager runs the
 * workloads assigned to it and reports on them.
 * <p>
 * For querying workloads (findById, findAll, search) use {@link WorkloadService} directly.
 */
@Publish
public interface WorkloadOrchestrationService {

    /**
     * Deploys a new workload to an appropriate node in the cluster. The orchestrator selects a node
     * with sufficient resources, reserves the workload's room there, records the workload
     * {@link WorkloadStatus#STARTING} on it, and asks the node to start it. A workload carrying a
     * {@link Workload#getNodeId() nodeId} is deployed to that node instead, failing when the
     * node is not registered, not taking workloads, or lacks the capacity the workload
     * requires. A workload that publishes ports or elects telemetry with its network disabled is refused.
     * <p>
     * When {@link Workload#isDetached()} is {@code false} the returned future completes only
     * once the run has ended — the workload reached {@link WorkloadStatus#STOPPED} or
     * {@link WorkloadStatus#FAILED}, with its {@link Workload#getExitCode() exit code} set — and fails
     * when its node is marked {@link org.kinotic.domain.api.model.StatusConditionType#NODE_UNREACHABLE}
     * first, or has not started it within 15 minutes of the deploy, asking for the workload to be stopped. Otherwise it completes once the workload is
     * recorded, and the workload runs, started again by its node whenever its VM ends, until it is
     * stopped. Whichever way a workload ends, the node removes its VM and its room on the node is
     * released; the record stays with the outcome, and its logs stay in the log store under its id.
     *
     * @param workload the workload configuration to deploy
     * @return a future that will complete with the deployed workload (including assigned nodeId and id)
     */
    Future<Workload> deployWorkload(Workload workload);

    /**
     * Deploys a workload as {@link #deployWorkload(Workload)} does, to a node that keeps the given
     * room free beside it. The room is checked as the workload's own is taken, so workloads deployed
     * at the same time never use it up between them.
     *
     * @param workload the workload configuration to deploy
     * @param kept     the room the node must still have free once the workload has its own
     * @return a future that will complete with the deployed workload (including assigned nodeId and id)
     */
    Future<Workload> deployWorkloadKeepingRoom(Workload workload, PlacementRequest kept);

    /**
     * Asks for a workload to be stopped: it is recorded {@link WorkloadStatus#STOPPING}, and its node
     * stops the VM and reports it {@link WorkloadStatus#STOPPED}, which returns its room. A workload
     * that has ended is left as it is.
     *
     * @param workloadId the id of the workload to stop
     * @return a future that will complete once the stop is recorded
     */
    Future<Void> stopWorkload(String workloadId);

    /**
     * Asks for each of the workloads to be stopped, as {@link #stopWorkload(String)} does, and tells
     * whether any of them still waits for its node to stop it. A workload that has ended or no longer
     * exists waits for nothing, and neither does one whose node is marked
     * {@link org.kinotic.domain.api.model.StatusConditionType#NODE_UNREACHABLE}: that node stops it once
     * it answers again.
     *
     * @param workloadIds the ids of the workloads to stop
     * @return a future that will complete with true while any of them waits for its node to stop it
     */
    Future<Boolean> stopWorkloads(List<String> workloadIds);

    /**
     * Deletes a workload's record and every log line it wrote from the organization's log store, the
     * logs first. A workload still open on its node — starting, running, restarting, or a stop the
     * node has not answered — is refused: stop it first.
     *
     * @param workloadId the id of the workload to delete
     * @return a future that will complete when the record and its logs are gone, or fail if the run is
     *         still open
     */
    Future<Void> deleteWorkload(String workloadId);

    /**
     * Deletes the given workloads' records and every log line they wrote, as {@link #deleteWorkload}
     * does for one, with the log store asked once per organization for all of its workloads in the
     * batch. Any run still open refuses the whole batch before anything is deleted.
     *
     * @param workloadIds the ids of the workloads to delete
     * @return a future that will complete when the records and their logs are gone, or fail if any run
     *         is still open
     */
    Future<Void> deleteWorkloads(List<String> workloadIds);

}
