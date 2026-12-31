import { MANAGEMENT_API_ZONE } from '@/api/Zones'
import { CrudServiceProxy, FunctionalIterablePage, type IKinotic, type ICrudServiceProxy, type IterablePage, type Page, type Pageable } from '@kinotic-ai/core'
import { Project } from '@/api/model/Project'
import type { RepositoryHost } from '@/api/model/RepositoryHost'
import type { ProjectDependencies } from '@/api/model/deployment/ProjectDependencies'
import type { ProjectDeployment } from '@/api/model/deployment/ProjectDeployment'
import type { WatchEvent } from '@/api/model/reconcile/WatchEvent'
import type { WatchEventType } from '@/api/model/reconcile/WatchEventType'

export interface IProjectService extends ICrudServiceProxy<Project> {

    /**
     * Counts all projects for the given application.
     * @param applicationId the application to find projects for
     * @return Promise emitting the number of projects
     */
    countForApplication(applicationId: string): Promise<number>

    /**
     * Creates a new project if it does not already exist.
     * @param project the project to create
     * @return Promise emitting the created project or the existing project if it already exists
     */
    createProjectIfNotExist(project: Project): Promise<Project>

    /**
     * Lists what happened to the deployments of every project in the current participant's
     * organization and to the records they made, newest first, with what caused each: the entries
     * findDeploymentHistory lists for each project, limited to the given kinds.
     * @param kinds the kinds of entries to list
     * @param pageable the page to return
     */
    findAllDeploymentHistory(kinds: WatchEventType[], pageable: Pageable): Promise<IterablePage<WatchEvent>>

    /**
     * Finds all projects for the given application.
     * @param applicationId the application to find projects for
     * @param pageable the page to return
     * @return Promise emitting a page of projects
     */
    findAllForApplication(applicationId: string, pageable: Pageable): Promise<IterablePage<Project>>

    /**
     * Finds the deployment record of the given project in the current participant's
     * organization.
     * @param projectId id of the project the deployment belongs to
     * @return Promise emitting the deployment record, or null when the project has never
     *         been deployed
     */
    findDeployment(projectId: string): Promise<ProjectDeployment | null>

    /**
     * Deploys the last commit pushed to the project's default branch again, without a new push: for a
     * deployment that failed for a reason outside the commit. The deployment runs in the background, as
     * a push's does, after the one already running when there is one. Fails when the project has never
     * been deployed, or is being deleted.
     * @param projectId id of the project to deploy again
     * @return Promise that resolves once the deployment is asked for
     */
    redeploy(projectId: string): Promise<void>

    /**
     * Lists what happened to the deployment of the given project in the current participant's
     * organization and to the records it made, the deployment jobs, build VMs, microservice
     * deployments and UI deployments, newest first, with what caused each. A project that has never
     * been deployed has none.
     * @param projectId id of the project the deployment belongs to
     * @param pageable the page to return
     */
    findDeploymentHistory(projectId: string, pageable: Pageable): Promise<IterablePage<WatchEvent>>

    /**
     * Finds the SBOM of the given project in the current participant's organization: every package
     * version its lockfile installs, how the project reaches each, and which package depends on
     * which.
     * @param projectId id of the project the SBOM belongs to
     * @return Promise emitting the dependency tree, or null when the project has no SBOM of the
     *         dependencies its last sync reported
     */
    findDependencies(projectId: string): Promise<ProjectDependencies | null>

    /**
     * Where the repository of a project the caller's organization creates next is hosted: GitHub once the
     * organization has linked it by installing the system's GitHub App, otherwise the system's Gitea server, which
     * needs no linking. Where the system runs no Gitea server it is always GitHub, which the organization must link
     * before it creates a project. Also gives the base URL of a repository's web page.
     */
    getRepositoryHost(): Promise<RepositoryHost>

    /**
     * Every host the system keeps projects' repositories on, each with the base URL of a repository's web page: the
     * host of a project is the one whose type is the project's `repoHost`.
     */
    findRepositoryHosts(): Promise<RepositoryHost[]>

    /**
     * Re-runs repository initialization for a project left
     * {@link RepositoryConnectionStatus.INITIALIZATION_FAILED} by creation.
     * @param projectId the id of the project to retry
     * @return Promise emitting the project, marked {@link RepositoryConnectionStatus.CONNECTED} on success
     */
    retryRepoInitialization(projectId: string): Promise<Project>

    /**
     * Moves a project's repository from the system's Gitea to the GitHub account the organization linked: a
     * repository of the same name is created there and receives every branch and tag with their history, the project
     * deploys from it from then on, and its repository on Gitea is deleted.
     * @param projectId the id of a project whose `repoHost` is `GITEA`
     * @return Promise emitting the project, hosted on GitHub
     */
    moveRepositoryToGitHub(projectId: string): Promise<Project>

    /**
     * This operation makes all the recent writes immediately available for search.
     * @return a Promise that resolves when the operation is complete
     */
    syncIndex(): Promise<void>

}

export class ProjectService extends CrudServiceProxy<Project> implements IProjectService {

    constructor(kinotic: IKinotic) {
        super(kinotic.serviceProxy(`${MANAGEMENT_API_ZONE}~org.kinotic.management.api.services.ProjectService`))
    }

    public countForApplication(applicationId: string): Promise<number> {
        return this.serviceProxy.invoke('countForApplication', [applicationId])
    }

    public createProjectIfNotExist(project: Project): Promise<Project> {
        return this.serviceProxy.invoke('createProjectIfNotExist', [project])
    }

    public async findAllDeploymentHistory(kinds: WatchEventType[], pageable: Pageable): Promise<IterablePage<WatchEvent>> {
        const page: Page<WatchEvent> = await this.findAllDeploymentHistorySinglePage(kinds, pageable)
        return new FunctionalIterablePage(pageable, page,
            (pageable: Pageable) => this.findAllDeploymentHistorySinglePage(kinds, pageable))
    }

    public findAllDeploymentHistorySinglePage(kinds: WatchEventType[], pageable: Pageable): Promise<Page<WatchEvent>> {
        return this.serviceProxy.invoke('findAllDeploymentHistory', [kinds, pageable])
    }

    public async findAllForApplication(applicationId: string, pageable: Pageable): Promise<IterablePage<Project>> {
        const page: Page<Project> = await this.findAllForApplicationSinglePage(applicationId, pageable)
        return new FunctionalIterablePage(pageable, page,
            (pageable: Pageable) => this.findAllForApplicationSinglePage(applicationId, pageable))
    }

    public findAllForApplicationSinglePage(applicationId: string, pageable: Pageable): Promise<IterablePage<Project>> {
        return this.serviceProxy.invoke('findAllForApplication', [applicationId, pageable])
    }

    public findDeployment(projectId: string): Promise<ProjectDeployment | null> {
        return this.serviceProxy.invoke('findDeployment', [projectId])
    }

    public redeploy(projectId: string): Promise<void> {
        return this.serviceProxy.invoke('redeploy', [projectId])
    }

    public async findDeploymentHistory(projectId: string, pageable: Pageable): Promise<IterablePage<WatchEvent>> {
        const page: Page<WatchEvent> = await this.findDeploymentHistorySinglePage(projectId, pageable)
        return new FunctionalIterablePage(pageable, page,
            (pageable: Pageable) => this.findDeploymentHistorySinglePage(projectId, pageable))
    }

    public findDeploymentHistorySinglePage(projectId: string, pageable: Pageable): Promise<Page<WatchEvent>> {
        return this.serviceProxy.invoke('findDeploymentHistory', [projectId, pageable])
    }

    public findDependencies(projectId: string): Promise<ProjectDependencies | null> {
        return this.serviceProxy.invoke('findDependencies', [projectId])
    }

    public getRepositoryHost(): Promise<RepositoryHost> {
        return this.serviceProxy.invoke('getRepositoryHost', [])
    }

    public findRepositoryHosts(): Promise<RepositoryHost[]> {
        return this.serviceProxy.invoke('findRepositoryHosts', [])
    }

    public retryRepoInitialization(projectId: string): Promise<Project> {
        return this.serviceProxy.invoke('retryRepoInitialization', [projectId])
    }

    public moveRepositoryToGitHub(projectId: string): Promise<Project> {
        return this.serviceProxy.invoke('moveRepositoryToGitHub', [projectId])
    }

    public syncIndex(): Promise<void> {
        return this.serviceProxy.invoke('syncIndex', [])
    }

}
