import type { IKinotic, IServiceProxy } from '@kinotic-ai/core'
import { SYSTEM_API_ZONE, type Workload } from '@kinotic-ai/management-api'
import type { VmNode } from '@/api/model/workload/VmNode'
import type { VmNodeRegistration } from '@/api/model/workload/VmNodeRegistration'
import type { WorkloadStatusReport } from '@/api/model/workload/WorkloadStatusReport'

/**
 * Proxy for communicating with the VmNodeOrchestrationService on the Kinotic server. Used by the
 * vm-manager to register itself, send heartbeats, read the workloads assigned to it and report on them.
 */
export class VmNodeOrchestrationServiceProxy {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(
            `${SYSTEM_API_ZONE}~org.kinotic.system.api.services.workload.VmNodeOrchestrationService`)
    }

    /**
     * Registers the machine this client authenticated as with the orchestrator, as a node whose id is the
     * machine's id and whose name is the machine's display name.
     * @param registration the node registration info
     * @return a Promise resolving to the registered VmNode
     */
    public registerNode(registration: VmNodeRegistration): Promise<VmNode> {
        return this.serviceProxy.invoke('registerNode', [registration])
    }

    /**
     * Sends a heartbeat to indicate this node is still alive, carrying what it can still
     * guarantee. A node reporting problems stops receiving workloads until it reports none.
     * @param problems what the node can no longer guarantee, empty when it is fit
     * @return a Promise resolving to the updated VmNode
     */
    public heartbeat(problems: string[]): Promise<VmNode> {
        return this.serviceProxy.invoke('heartbeat', [problems])
    }

    /**
     * The workloads assigned to this node that have not ended: each one STOPPING is to be stopped, and
     * every other one is to run. A VM of a workload not listed is to be stopped and removed.
     * @return a Promise resolving to the assigned workloads
     */
    public findAssignedWorkloads(): Promise<Workload[]> {
        return this.serviceProxy.invoke('findAssignedWorkloads', [])
    }

    /**
     * Issues the secret environment variables of one start of a workload assigned to this node, which
     * the guest receives beside the workload's environment and the node never stores. Each issue
     * rotates the credentials an earlier start was given.
     * @param workloadId the id of the workload about to be started
     * @return a Promise resolving to the variables by name
     */
    public issueWorkloadSecrets(workloadId: string): Promise<Record<string, string>> {
        return this.serviceProxy.invoke('issueWorkloadSecrets', [workloadId])
    }

    /**
     * Reports the status of workloads on this node, which the server's records follow.
     * @param reports one report per workload
     */
    public reportWorkloadStatus(reports: WorkloadStatusReport[]): Promise<void> {
        return this.serviceProxy.invoke('reportWorkloadStatus', [reports])
    }

    /**
     * Asks for a node's removal from the orchestrator. Every run still open on an unreachable node is
     * recorded failed; any other node must have no running workloads. The node's projects are deployed
     * again on another node.
     * @param nodeId the id of the node
     */
    public deregisterNode(nodeId: string): Promise<void> {
        return this.serviceProxy.invoke('deregisterNode', [nodeId])
    }
}
