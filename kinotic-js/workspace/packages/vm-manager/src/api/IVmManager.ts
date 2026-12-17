/**
 * The node agent of a single node, which runs the workloads the server has assigned to it.
 */
export interface IVmManager {

    /**
     * Asks the node to bring what it runs in line with the workloads assigned to it. Answers at
     * once; the pass runs after any already running.
     */
    reconcile(): Promise<void>

}
