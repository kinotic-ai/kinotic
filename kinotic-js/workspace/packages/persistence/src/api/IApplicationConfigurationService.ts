import { APP_API_ZONE } from '@/api/IEntitiesRepository'
import type { IKinotic, IServiceProxy } from '@kinotic-ai/core'

/**
 * Where an application's microservices read the configurations their organization holds for the application,
 * secrets included. Only a microservice of the application a configuration is for is given it.
 */
export interface IApplicationConfigurationService {

    /**
     * The values held for a configuration of the caller's application, each secret with its value.
     * @param configurationDefinitionId the id of the configuration's definition,
     *                                  organizationId + '.' + applicationId + '.' + name, lowercased
     * @return Promise emitting the value of each field that has one, or null when none have been saved
     */
    findConfiguration<T>(configurationDefinitionId: string): Promise<T | null>

}

export class ApplicationConfigurationService implements IApplicationConfigurationService {

    protected serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${APP_API_ZONE}~org.kinotic.app.api.services.ApplicationConfigurationService`)
    }

    public findConfiguration<T>(configurationDefinitionId: string): Promise<T | null> {
        return this.serviceProxy.invoke('findConfiguration', [configurationDefinitionId])
    }
}
