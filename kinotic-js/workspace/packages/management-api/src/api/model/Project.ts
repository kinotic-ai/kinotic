import type { Identifiable } from '@kinotic-ai/core'
import { ProjectType } from '@/api/model/ProjectType'
import type { RepoHostType } from '@/api/model/RepoHostType'
import { RepositoryConnectionStatus } from '@/api/model/RepositoryConnectionStatus'

export class Project implements Identifiable<string> {
    /**
     * The id of the project.
     * All project ids are unique throughout the entire system.
     */
    public id: string | null = null

    /**
     * The id of the organization that owns this project.
     * Must be set by the caller before save — backend org enforcement rejects entities
     * with a missing or mismatched organizationId.
     */
    public organizationId!: string

    /**
     * The id of the application that this project belongs to.
     * All application ids are unique throughout the entire system.
     */
    public applicationId: string

    /**
     * The name of the project.
     */
    public name: string

    /**
     * The description of the project.
     */
    public description?: string

    /**
     * The source of truth for the project.
     */
    public sourceOfTruth: ProjectType | null = null

    /**
     * Where the repository backing this project is hosted. Stamped at create time by the server-side repo
     * provisioner: GitHub when the project's organization has linked GitHub, otherwise the system's Gitea server
     * where the deployment runs one.
     */
    public repoHost!: RepoHostType

    /**
     * Full name ({@code owner/repo}) of the repository backing this project on its `repoHost`.
     * Stamped at create time by the server-side repo provisioner.
     */
    public repoFullName!: string

    /**
     * GitHub's stable repository id. Survives renames on the GitHub side.
     */
    public repoId!: number

    /**
     * Default branch of the backing repository at the time it was provisioned.
     */
    public repoDefaultBranch!: string

    /**
     * Visibility chosen for the backing repository at create time. The SPA sets
     * this before save; the platform passes it through to GitHub.
     */
    public repoPrivate: boolean = true

    /**
     * Connection state of the backing repository. A project left
     * {@link RepositoryConnectionStatus.INITIALIZATION_FAILED} by creation can have its
     * repository initialization retried.
     */
    public repoConnectionStatus: RepositoryConnectionStatus | null = null

    /**
     * Whether the project is being deleted: set by the platform when its deletion starts, after which
     * a write of the project, of its entity definitions or named queries, and a run of its migrations
     * are refused. A value a caller saves is replaced.
     */
    public deleting: boolean = false

    /**
     * When the project was created, or null for one created before its creation time was kept. Set when the project
     * is created; a value a caller saves is replaced.
     */
    public created: string | null = null

    /**
     * The date and time the project was updated.
     */
    public updated: string | null = null

    constructor(id: string | null, applicationId: string, name: string, description?: string) {
        this.id = id
        this.applicationId = applicationId
        this.name = name
        this.description = description
    }
}
