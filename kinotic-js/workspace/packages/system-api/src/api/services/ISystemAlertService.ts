import { SYSTEM_API_ZONE, type Alert } from '@kinotic-ai/management-api'
import type { IKinotic, IServiceProxy } from '@kinotic-ai/core'
import { FunctionalIterablePage, type IterablePage, type Page, type Pageable } from '@kinotic-ai/core'

/**
 * The alerts of the system: what needs a system user's attention, each kept while the problem it
 * reports lasts.
 */
export interface ISystemAlertService {

    /**
     * Lists the system's alerts.
     * @param pageable the page to return, sorted as it asks, e.g. by created descending for the
     * newest first
     */
    findAll(pageable: Pageable): Promise<IterablePage<Alert>>

    /**
     * Counts the system's alerts no system user has acknowledged.
     */
    countUnacknowledged(): Promise<number>

    /**
     * Marks one of the system's alerts as seen. The alert stays while the problem it reports lasts.
     * @param alertId an alert of the system
     */
    acknowledge(alertId: string): Promise<void>

}

export class SystemAlertService implements ISystemAlertService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${SYSTEM_API_ZONE}~org.kinotic.system.api.services.SystemAlertService`)
    }

    public async findAll(pageable: Pageable): Promise<IterablePage<Alert>> {
        const page: Page<Alert> = await this.findAllSinglePage(pageable)
        return new FunctionalIterablePage(pageable, page, (pageable: Pageable) => this.findAllSinglePage(pageable))
    }

    private findAllSinglePage(pageable: Pageable): Promise<Page<Alert>> {
        return this.serviceProxy.invoke('findAll', [pageable])
    }

    public countUnacknowledged(): Promise<number> {
        return this.serviceProxy.invoke('countUnacknowledged', [])
    }

    public acknowledge(alertId: string): Promise<void> {
        return this.serviceProxy.invoke('acknowledge', [alertId])
    }

}
