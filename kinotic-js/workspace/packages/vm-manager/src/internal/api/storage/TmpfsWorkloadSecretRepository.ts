import { chmodSync, existsSync, mkdirSync, readdirSync, readFileSync, renameSync, rmSync, statSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { Util } from '@/internal/api/Util'
import type { IWorkloadSecretRepository } from '@/internal/api/storage/IWorkloadSecretRepository'

const FILE_SUFFIX = '.json'

/**
 * Keeps workload secrets as files only root can read, in a directory on a memory-backed filesystem:
 * they outlast the vm-manager process, are gone when the host restarts, and are written to no disk.
 * Refuses a directory that is not memory-backed.
 */
export class TmpfsWorkloadSecretRepository implements IWorkloadSecretRepository {

    private readonly dir: string

    /**
     * @param dir the directory the secrets are kept in, created when missing
     */
    constructor(dir: string) {
        mkdirSync(dir, { recursive: true, mode: 0o700 })
        // mkdir leaves the mode of a directory that already existed as it was
        chmodSync(dir, 0o700)
        Util.requireMemoryBacked(dir)
        this.dir = dir
    }

    save(workloadId: string, secrets: Record<string, string>): void {
        const file = this.fileOf(workloadId)
        // written beside the file and renamed over it, so a reader finds the old secrets or the new
        writeFileSync(`${file}.tmp`, JSON.stringify(secrets), { mode: 0o600 })
        renameSync(`${file}.tmp`, file)
    }

    find(workloadId: string): Record<string, string> | null {
        const file = this.fileOf(workloadId)
        return existsSync(file) ? JSON.parse(readFileSync(file, 'utf-8')) : null
    }

    delete(workloadId: string): void {
        rmSync(this.fileOf(workloadId), { force: true })
    }

    findIdsSavedBefore(time: number): string[] {
        return readdirSync(this.dir)
            .filter(name => name.endsWith(FILE_SUFFIX) && statSync(join(this.dir, name)).mtimeMs < time)
            .map(name => name.slice(0, -FILE_SUFFIX.length))
    }

    private fileOf(workloadId: string): string {
        // the id arrives over the network and names a file, so one that could leave the directory is refused
        if (!/^[A-Za-z0-9_-]+$/.test(workloadId)) {
            throw new Error(`Workload id ${JSON.stringify(workloadId)} cannot name a secrets file`)
        }
        return join(this.dir, workloadId + FILE_SUFFIX)
    }
}
