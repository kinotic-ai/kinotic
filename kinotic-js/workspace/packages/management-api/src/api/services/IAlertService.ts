import { MANAGEMENT_API_ZONE } from '@/api/Zones'
import { FunctionalIterablePage, type IKinotic, type IServiceProxy, type IterablePage, type Page, type Pageable } from '@kinotic-ai/core'
import type { Alert } from '@/api/model/alert/Alert'
import type { AlertType } from '@/api/model/alert/AlertType'
import type { VulnerabilityAlert } from '@/api/model/alert/VulnerabilityAlert'

/**
 * The alerts of the caller's organization: what needs a member's attention in its applications and
 * projects, each kept while the problem it reports lasts. A vulnerability alert stands for an
 * advisory that affects packages of a project's SBOM; advisories are read from OSV as they are
 * published and changed, and every SBOM is checked against them when it is recorded. A microservice
 * alert stands for a microservice whose deployment failed or whose VM keeps exiting.
 */
export interface IAlertService {

    /**
     * Lists the vulnerability alerts of one of the caller's organization's projects, the most severe
     * first. A project whose SBOM no advisory affects has none. A project whose dependencies changed
     * keeps the alerts of its earlier SBOM until its next SBOM replaces them.
     * @param projectId a project belonging to the caller's organization
     */
    findVulnerabilitiesMostSevereFirst(projectId: string): Promise<VulnerabilityAlert[]>

    /**
     * Lists the alerts of the caller's organization, its inbox.
     * @param types the types of alert to list, empty for every type
     * @param pageable the page to return, sorted as it asks, e.g. by created descending for the
     * newest first
     */
    findAll(types: AlertType[], pageable: Pageable): Promise<IterablePage<Alert>>

    /**
     * Lists the alerts of one of the caller's organization's applications and of its projects.
     * @param applicationId an application belonging to the caller's organization
     * @param types the types of alert to list, empty for every type
     * @param pageable the page to return, sorted as it asks, e.g. by created descending for the
     * newest first
     */
    findAllForApplication(applicationId: string, types: AlertType[], pageable: Pageable): Promise<IterablePage<Alert>>

    /**
     * Lists the alerts of one of the caller's organization's projects.
     * @param projectId a project belonging to the caller's organization
     * @param types the types of alert to list, empty for every type
     * @param pageable the page to return, sorted as it asks, e.g. by created descending for the
     * newest first
     */
    findAllForProject(projectId: string, types: AlertType[], pageable: Pageable): Promise<IterablePage<Alert>>

    /**
     * Counts the caller's organization's alerts no member has acknowledged.
     * @param types the types of alert to count, empty for every type
     */
    countUnacknowledged(types: AlertType[]): Promise<number>

    /**
     * Counts the alerts of one of the caller's organization's applications and of its projects no
     * member has acknowledged.
     * @param applicationId an application belonging to the caller's organization
     * @param types the types of alert to count, empty for every type
     */
    countUnacknowledgedForApplication(applicationId: string, types: AlertType[]): Promise<number>

    /**
     * Counts the alerts of one of the caller's organization's projects no member has acknowledged.
     * @param projectId a project belonging to the caller's organization
     * @param types the types of alert to count, empty for every type
     */
    countUnacknowledgedForProject(projectId: string, types: AlertType[]): Promise<number>

    /**
     * Marks one of the caller's organization's alerts as seen. The alert stays while the problem it
     * reports lasts.
     * @param alertId an alert of the caller's organization
     */
    acknowledge(alertId: string): Promise<void>

}

export class AlertService implements IAlertService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${MANAGEMENT_API_ZONE}~org.kinotic.management.api.services.AlertService`)
    }

    public findVulnerabilitiesMostSevereFirst(projectId: string): Promise<VulnerabilityAlert[]> {
        return this.serviceProxy.invoke('findVulnerabilitiesMostSevereFirst', [projectId])
    }

    public async findAll(types: AlertType[], pageable: Pageable): Promise<IterablePage<Alert>> {
        const page: Page<Alert> = await this.findAllSinglePage(types, pageable)
        return new FunctionalIterablePage(pageable, page,
            (pageable: Pageable) => this.findAllSinglePage(types, pageable))
    }

    public findAllSinglePage(types: AlertType[], pageable: Pageable): Promise<Page<Alert>> {
        return this.serviceProxy.invoke('findAll', [types, pageable])
    }

    public async findAllForApplication(applicationId: string, types: AlertType[], pageable: Pageable): Promise<IterablePage<Alert>> {
        const page: Page<Alert> = await this.findAllForApplicationSinglePage(applicationId, types, pageable)
        return new FunctionalIterablePage(pageable, page,
            (pageable: Pageable) => this.findAllForApplicationSinglePage(applicationId, types, pageable))
    }

    public findAllForApplicationSinglePage(applicationId: string, types: AlertType[], pageable: Pageable): Promise<Page<Alert>> {
        return this.serviceProxy.invoke('findAllForApplication', [applicationId, types, pageable])
    }

    public async findAllForProject(projectId: string, types: AlertType[], pageable: Pageable): Promise<IterablePage<Alert>> {
        const page: Page<Alert> = await this.findAllForProjectSinglePage(projectId, types, pageable)
        return new FunctionalIterablePage(pageable, page,
            (pageable: Pageable) => this.findAllForProjectSinglePage(projectId, types, pageable))
    }

    public findAllForProjectSinglePage(projectId: string, types: AlertType[], pageable: Pageable): Promise<Page<Alert>> {
        return this.serviceProxy.invoke('findAllForProject', [projectId, types, pageable])
    }

    public countUnacknowledged(types: AlertType[]): Promise<number> {
        return this.serviceProxy.invoke('countUnacknowledged', [types])
    }

    public countUnacknowledgedForApplication(applicationId: string, types: AlertType[]): Promise<number> {
        return this.serviceProxy.invoke('countUnacknowledgedForApplication', [applicationId, types])
    }

    public countUnacknowledgedForProject(projectId: string, types: AlertType[]): Promise<number> {
        return this.serviceProxy.invoke('countUnacknowledgedForProject', [projectId, types])
    }

    public acknowledge(alertId: string): Promise<void> {
        return this.serviceProxy.invoke('acknowledge', [alertId])
    }

}
