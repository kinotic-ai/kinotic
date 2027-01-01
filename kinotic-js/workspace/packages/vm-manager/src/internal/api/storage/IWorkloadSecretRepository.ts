/**
 * The secrets of the workloads assigned to this node, each kept from the moment the server hands
 * them over until the workload is no longer assigned, so the node can start the workload's VM again
 * without asking for them.
 */
export interface IWorkloadSecretRepository {

    /**
     * Keeps the workload's secrets, replacing any already held for it.
     * @param workloadId the id of the workload the secrets belong to
     * @param secrets the secret values by name
     */
    save(workloadId: string, secrets: Record<string, string>): void

    /**
     * The secrets held for the workload, or null when none are.
     */
    find(workloadId: string): Record<string, string> | null

    /**
     * Forgets the secrets held for the workload. Forgetting a workload that has none changes nothing.
     */
    delete(workloadId: string): void

    /**
     * The ids of the workloads whose secrets were saved before the given time.
     * @param time milliseconds since the epoch
     */
    findIdsSavedBefore(time: number): string[]
}
