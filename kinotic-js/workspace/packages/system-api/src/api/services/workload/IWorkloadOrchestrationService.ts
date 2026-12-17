import { SYSTEM_API_ZONE, Workload } from '@kinotic-ai/management-api'
import type { IKinotic, IServiceProxy } from '@kinotic-ai/core'

/**
 * Orchestrates workload deployment across the cluster: places each workload on a node and records it,
 * and the node runs what is assigned to it. For querying workloads use {@link IWorkloadService}.
 */
export interface IWorkloadOrchestrationService {

    /**
     * Deploys a new workload to an appropriate node in the cluster. A workload carrying a
     * nodeId is deployed to that node instead, failing when the node is not registered, not
     * taking workloads, or lacks the capacity the workload requires. When the workload is not
     * detached the returned Promise resolves only once the run has ended — STOPPED or FAILED,
     * with the exit code set — and rejects when its node stops answering first or has not started
     * it within 15 minutes of the deploy; otherwise it resolves once the workload is assigned to its
     * node, which starts it.
     * @param workload the workload configuration to deploy
     * @return a Promise resolving to the deployed workload (including assigned nodeId and id)
     */
    deployWorkload(workload: Workload): Promise<Workload>

    /**
     * Asks a workload's node to stop it: the workload is STOPPING until its node has stopped and
     * removed the VM, and then STOPPED, with its room returned. A workload that has ended is left as it is.
     * @param workloadId the id of the workload to stop
     * @return a Promise that resolves once the stop is asked for
     */
    stopWorkload(workloadId: string): Promise<void>

    /**
     * Asks for each of the workloads to be stopped, as stopWorkload does, and tells whether any of them
     * still waits for its node to stop it. A workload that has ended or no longer exists waits for
     * nothing, and neither does one whose node is marked unreachable: that node stops it once it
     * answers again.
     * @param workloadIds the ids of the workloads to stop
     * @return a Promise resolving to true while any of them waits for its node to stop it
     */
    stopWorkloads(workloadIds: string[]): Promise<boolean>

    /**
     * Deletes a workload's record and every log line it wrote from the organization's log store, the
     * logs first. A workload still open on its node — starting, running, restarting, or a stop the
     * node has not answered — is refused: stop it first.
     * @param workloadId the id of the workload to delete
     * @return a Promise that resolves when the record and its logs are gone, or rejects if the run is
     *         still open
     */
    deleteWorkload(workloadId: string): Promise<void>

    /**
     * Deletes the given workloads' records and every log line they wrote, as deleteWorkload does for
     * one, with the log store asked once per organization. Any run still open refuses the whole batch
     * before anything is deleted.
     * @param workloadIds the ids of the workloads to delete
     * @return a Promise that resolves when the records and their logs are gone, or rejects if any run
     *         is still open
     */
    deleteWorkloads(workloadIds: string[]): Promise<void>

}

export class WorkloadOrchestrationService implements IWorkloadOrchestrationService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${SYSTEM_API_ZONE}~org.kinotic.system.api.services.workload.WorkloadOrchestrationService`)
    }

    public deployWorkload(workload: Workload): Promise<Workload> {
        return this.serviceProxy.invoke('deployWorkload', [workload])
    }

    public stopWorkload(workloadId: string): Promise<void> {
        return this.serviceProxy.invoke('stopWorkload', [workloadId])
    }

    public stopWorkloads(workloadIds: string[]): Promise<boolean> {
        return this.serviceProxy.invoke('stopWorkloads', [workloadIds])
    }

    public deleteWorkload(workloadId: string): Promise<void> {
        return this.serviceProxy.invoke('deleteWorkload', [workloadId])
    }

    public deleteWorkloads(workloadIds: string[]): Promise<void> {
        return this.serviceProxy.invoke('deleteWorkloads', [workloadIds])
    }

}
