import type { IWorkloadSecretRepository } from '@/internal/api/storage/IWorkloadSecretRepository'

/**
 * Keeps workload secrets in this process's memory, for a node with no memory-backed filesystem to
 * keep them on. They last as long as the vm-manager process does.
 */
export class InMemoryWorkloadSecretRepository implements IWorkloadSecretRepository {

    private readonly held = new Map<string, { secrets: Record<string, string>, savedAt: number }>()

    save(workloadId: string, secrets: Record<string, string>): void {
        this.held.set(workloadId, { secrets, savedAt: Date.now() })
    }

    find(workloadId: string): Record<string, string> | null {
        return this.held.get(workloadId)?.secrets ?? null
    }

    delete(workloadId: string): void {
        this.held.delete(workloadId)
    }

    findIdsSavedBefore(time: number): string[] {
        return [...this.held].filter(([, entry]) => entry.savedAt < time).map(([workloadId]) => workloadId)
    }
}
