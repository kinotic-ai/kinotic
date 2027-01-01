/**
 * The node agent of a single node, which runs the workloads the server has assigned to it.
 */
export interface IVmManager {

    /**
     * Asks the node to bring what it runs in line with the workloads assigned to it. Answers at
     * once; the pass runs after any already running.
     */
    reconcile(): Promise<void>

    /**
     * Hands the node the secrets of a workload about to be assigned to it. The node keeps them in
     * memory until the workload is no longer assigned to it, and gives them to the guest at every
     * start of the workload's VM.
     * @param workloadId the id of the workload the secrets belong to
     * @param secrets the secret values by name
     */
    holdSecrets(workloadId: string, secrets: Record<string, string>): Promise<void>

}
