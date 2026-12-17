import { SYSTEM_API_ZONE } from '@kinotic-ai/management-api'
import type { IKinotic, IServiceProxy, Page, Pageable } from '@kinotic-ai/core'
import type { RegisteredService } from '@/api/model/directory/RegisteredService'

/**
 * The service directory as system users browse it: every service registered in it, the system's own and those
 * of every organization's applications, each with its definition, its MCP tools and whether it is online.
 * Published in the system zone, which only SYSTEM participants and the system's own cluster members may address.
 */
export interface IServiceDirectoryBrowserService {

    /** Every entry in the service directory, a page at a time, whatever scope the service belongs to. */
    findAll(pageable: Pageable): Promise<Page<RegisteredService>>
}

export class ServiceDirectoryBrowserService implements IServiceDirectoryBrowserService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${SYSTEM_API_ZONE}~org.kinotic.system.api.services.ServiceDirectoryBrowserService`)
    }

    public findAll(pageable: Pageable): Promise<Page<RegisteredService>> {
        return this.serviceProxy.invoke('findAll', [pageable])
    }
}
