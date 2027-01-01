import { existsSync, mkdirSync, readdirSync, renameSync } from 'node:fs'
import { rm } from 'node:fs/promises'
import { join, resolve } from 'node:path'

/**
 * The project checkouts on this node, each at `projects/<organizationId>/<projectId>` in the workload
 * data directory, where the server has a project's build VM write it and its microservices read it.
 */
export class CheckoutRepository {

    private readonly projectsDir: string
    // On the same filesystem as the checkouts, so a checkout leaves its place in one rename
    private readonly removedDir: string

    /**
     * @param workloadDataDir base directory every volume mount on this node lives under
     */
    constructor(workloadDataDir: string) {
        this.projectsDir = join(resolve(workloadDataDir), 'projects')
        this.removedDir = join(resolve(workloadDataDir), 'removed-projects')
    }

    /** The host directory of every checkout on this node. */
    findAll(): string[] {
        return CheckoutRepository.directoriesIn(this.projectsDir)
            .flatMap(organizationDir => CheckoutRepository.directoriesIn(organizationDir))
    }

    /**
     * Removes the checkouts. Each is gone from its place at once, so one made there again starts empty;
     * the promise resolves once the disk they took is free, which a checkout's many files make slow. A
     * removal that an earlier vm-manager process did not finish is finished too, also when given none.
     */
    async removeAll(hostDirs: string[]): Promise<void> {
        mkdirSync(this.removedDir, { recursive: true })
        for (const hostDir of hostDirs) {
            renameSync(hostDir, join(this.removedDir, crypto.randomUUID()))
        }
        await rm(this.removedDir, { recursive: true, force: true })
    }

    // A symlink is no directory here, so nothing outside the data directory is ever listed
    private static directoriesIn(directory: string): string[] {
        return existsSync(directory)
            ? readdirSync(directory, { withFileTypes: true })
                .filter(entry => entry.isDirectory())
                .map(entry => join(directory, entry.name))
            : []
    }
}
