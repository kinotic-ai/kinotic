import fs from 'fs'
import path from 'path'
import { simpleGit, type SimpleGit } from 'simple-git'
import { Logger } from './Logger'

/**
 * Detects the changed TypeScript files of a project using git.
 * Stores the commit hash of the last successful run in a checkpoint file to determine
 * which files have changed since then.
 */
export class GitChangeDetector {

    private readonly logger: Logger
    private readonly checkpointFile: string
    private readonly git: SimpleGit

    /**
     * @param logger to report to
     * @param checkpointName names the checkpoint, so that runs with different outcomes each track their own changes
     */
    constructor(logger: Logger, checkpointName: string) {
        this.logger = logger
        this.checkpointFile = path.join('.kinotic', checkpointName)
        this.git = simpleGit()
    }

    /**
     * Returns the set of absolute paths of the TypeScript files that have changed since the
     * checkpoint, or null if a full scan is needed (no git, first run, etc.).
     */
    async getChangedFiles(): Promise<Set<string> | null> {
        if (!(await this.isGitRepo())) {
            this.logger.log('Not a git repository, performing full scan')
            return null
        }

        const lastHash = this.readCheckpoint()
        if (!lastHash) {
            this.logger.log('No previous run found, performing full scan')
            return null
        }

        // Verify the stored hash still exists in git history
        if (!(await this.isValidCommit(lastHash))) {
            this.logger.log('Commit of the previous run no longer exists, performing full scan')
            return null
        }

        const changedFiles = new Set<string>()
        // git names files relative to the root of the repository, which may be a directory above the project
        const repositoryRoot = (await this.git.revparse(['--show-toplevel'])).trim()

        // Files changed between last generation commit and HEAD
        const committedDiff = await this.git.diff(['--name-only', lastHash, 'HEAD'])
        this.addFiles(changedFiles, repositoryRoot, committedDiff)

        // Unstaged changes in working tree
        const unstagedDiff = await this.git.diff(['--name-only'])
        this.addFiles(changedFiles, repositoryRoot, unstagedDiff)

        // Staged but not committed changes
        const stagedDiff = await this.git.diff(['--cached', '--name-only'])
        this.addFiles(changedFiles, repositoryRoot, stagedDiff)

        // New untracked files
        const statusResult = await this.git.status()
        for (const file of statusResult.not_added) {
            changedFiles.add(path.resolve(repositoryRoot, file))
        }

        return new Set([...changedFiles].filter(file => file.endsWith('.ts')))
    }

    /**
     * Saves the current HEAD commit hash as the checkpoint.
     */
    async saveCheckpoint(): Promise<void> {
        if (!(await this.isGitRepo())) {
            return
        }

        try {
            const hash = await this.git.revparse('HEAD')
            const filePath = path.resolve(this.checkpointFile)
            fs.mkdirSync(path.dirname(filePath), { recursive: true })
            fs.writeFileSync(filePath, hash.trim())
        } catch {
            // Non-critical, just skip
        }
    }

    private readCheckpoint(): string | null {
        try {
            const filePath = path.resolve(this.checkpointFile)
            if (fs.existsSync(filePath)) {
                return fs.readFileSync(filePath, 'utf-8').trim()
            }
        } catch {
            // Ignore read errors
        }
        return null
    }

    private async isGitRepo(): Promise<boolean> {
        try {
            return await this.git.checkIsRepo()
        } catch {
            return false
        }
    }

    private async isValidCommit(hash: string): Promise<boolean> {
        try {
            await this.git.catFile(['-t', hash])
            return true
        } catch {
            return false
        }
    }

    private addFiles(set: Set<string>, repositoryRoot: string, diffOutput: string): void {
        const lines = diffOutput.trim().split('\n').filter(line => line.length > 0)
        for (const line of lines) {
            set.add(path.resolve(repositoryRoot, line))
        }
    }
}
