import { MANAGEMENT_API_ZONE } from '@/api/Zones'
import { FunctionalIterablePage, type IKinotic, type IServiceProxy, type IterablePage, type Page, type Pageable } from '@kinotic-ai/core'
import type { RepositoryCommit } from '@/api/model/repository/RepositoryCommit'
import type { RepositoryEntry } from '@/api/model/repository/RepositoryEntry'
import type { RepositoryFile } from '@/api/model/repository/RepositoryFile'
import type { RepositoryRef } from '@/api/model/repository/RepositoryRef'

/**
 * Reads the code of the projects of the caller's organization whose repositories are on the system's Gitea server,
 * which publishes no web pages of its own: the branches and tags of a project's repository, its directories and
 * files at any of them, and its commits. Every function fails for a project the caller's organization does not have
 * and for a project whose repository is on another host, where that host's own pages show the code.
 */
export interface IProjectCodeService {

    /**
     * Lists the branches and tags of a project's repository, the branches first.
     * @param projectId the id of the project
     * @return Promise emitting the refs, none for a repository with no commit
     */
    findRefs(projectId: string): Promise<RepositoryRef[]>

    /**
     * Lists the entries of one directory of a project's repository.
     * @param projectId the id of the project
     * @param ref the branch, tag or commit SHA to read the repository at
     * @param path the directory's path from the root of the repository; null or empty for the root
     * @return Promise emitting the entries, directories first and each group by name; none when the repository has
     *         no such path at the ref
     */
    findEntries(projectId: string, ref: string, path: string | null): Promise<RepositoryEntry[]>

    /**
     * Reads one file of a project's repository.
     * @param projectId the id of the project
     * @param ref the branch, tag or commit SHA to read the repository at
     * @param path the file's path from the root of the repository
     * @return Promise emitting the file, with its text when it is text of at most 1 MiB, or null when the
     *         repository has no such path at the ref
     */
    findFile(projectId: string, ref: string, path: string): Promise<RepositoryFile | null>

    /**
     * Lists the commits of a project's repository reachable from a ref, newest first.
     * @param projectId the id of the project
     * @param ref the branch, tag or commit SHA to list the commits of
     * @param path limits the list to the commits that changed this file or directory; null or empty for every commit
     * @param pageable the page to return, by page number, of at most 50 commits
     * @return Promise emitting a page of commits, empty for a repository with no commit
     */
    findCommits(projectId: string, ref: string, path: string | null, pageable: Pageable): Promise<IterablePage<RepositoryCommit>>

}

export class ProjectCodeService implements IProjectCodeService {

    protected readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${MANAGEMENT_API_ZONE}~org.kinotic.management.api.services.ProjectCodeService`)
    }

    public findRefs(projectId: string): Promise<RepositoryRef[]> {
        return this.serviceProxy.invoke('findRefs', [projectId])
    }

    public findEntries(projectId: string, ref: string, path: string | null): Promise<RepositoryEntry[]> {
        return this.serviceProxy.invoke('findEntries', [projectId, ref, path])
    }

    public findFile(projectId: string, ref: string, path: string): Promise<RepositoryFile | null> {
        return this.serviceProxy.invoke('findFile', [projectId, ref, path])
    }

    public async findCommits(projectId: string, ref: string, path: string | null, pageable: Pageable): Promise<IterablePage<RepositoryCommit>> {
        const page: Page<RepositoryCommit> = await this.findCommitsSinglePage(projectId, ref, path, pageable)
        return new FunctionalIterablePage(pageable, page,
            (pageable: Pageable) => this.findCommitsSinglePage(projectId, ref, path, pageable))
    }

    public findCommitsSinglePage(projectId: string, ref: string, path: string | null, pageable: Pageable): Promise<Page<RepositoryCommit>> {
        return this.serviceProxy.invoke('findCommits', [projectId, ref, path, pageable])
    }

}
