import { MANAGEMENT_API_ZONE } from '@/api/Zones'
import { CrudServiceProxy, FunctionalIterablePage, type IKinotic, type ICrudServiceProxy, type IterablePage, type Page, type Pageable } from '@kinotic-ai/core'
import type { ConfigurationDefinition } from '@/api/model/ConfigurationDefinition'

/**
 * The configurations the caller's organization's projects declare for their applications, and the values the
 * organization holds for each. A secret's value is kept in the secret storage from the save that gives it, and
 * every read here returns a mask in its place: only the application's microservices are given the value.
 */
export interface IConfigurationDefinitionService extends ICrudServiceProxy<ConfigurationDefinition> {

    /**
     * Finds all configuration definitions for the given application.
     * @param applicationId the application to find configuration definitions for
     * @param pageable the page to return
     * @return Promise emitting a page of configuration definitions
     */
    findAllForApplication(applicationId: string, pageable: Pageable): Promise<IterablePage<ConfigurationDefinition>>

    /**
     * Finds all configuration definitions for the given project.
     * @param projectId the project to find configuration definitions for
     * @param pageable the page to return
     * @return Promise emitting a page of configuration definitions
     */
    findAllForProject(projectId: string, pageable: Pageable): Promise<IterablePage<ConfigurationDefinition>>

    /**
     * The values held for a definition's configuration, with a mask in place of each secret.
     * @param configurationDefinitionId the id of the definition
     * @return Promise emitting the value of each field that has one, or null when none have been saved
     */
    findConfiguration<T>(configurationDefinitionId: string): Promise<T | null>

    /**
     * Replaces the values held for a definition's configuration. Each field named is one the definition declares,
     * and a secret's value is a string. A secret given as the mask a read returned keeps the value held for it,
     * and a secret left out or given as null is deleted.
     * @param configurationDefinitionId the id of the definition
     * @param configuration the value of each field that has one
     * @return Promise emitting the values as saved, with a mask in place of each secret
     */
    saveConfiguration<T>(configurationDefinitionId: string, configuration: T): Promise<T>

    /**
     * Changes some of the values held for a definition's configuration, leaving the fields not named as they are.
     * A field given as null loses its value, and a secret given as null is deleted.
     * @param configurationDefinitionId the id of the definition
     * @param configuration the value of each field to change
     * @return Promise emitting the values as saved, with a mask in place of each secret
     */
    updateConfiguration<T>(configurationDefinitionId: string, configuration: Partial<T>): Promise<T>
}

export class ConfigurationDefinitionService extends CrudServiceProxy<ConfigurationDefinition> implements IConfigurationDefinitionService {

    constructor(kinotic: IKinotic) {
        super(kinotic.serviceProxy(`${MANAGEMENT_API_ZONE}~org.kinotic.management.api.services.ConfigurationDefinitionService`))
    }

    public async findAllForApplication(applicationId: string, pageable: Pageable): Promise<IterablePage<ConfigurationDefinition>> {
        const page: Page<ConfigurationDefinition> = await this.findAllForApplicationSinglePage(applicationId, pageable)
        return new FunctionalIterablePage(pageable, page,
            (pageable: Pageable) => this.findAllForApplicationSinglePage(applicationId, pageable))
    }

    public findAllForApplicationSinglePage(applicationId: string, pageable: Pageable): Promise<Page<ConfigurationDefinition>> {
        return this.serviceProxy.invoke('findAllForApplication', [applicationId, pageable])
    }

    public async findAllForProject(projectId: string, pageable: Pageable): Promise<IterablePage<ConfigurationDefinition>> {
        const page: Page<ConfigurationDefinition> = await this.findAllForProjectSinglePage(projectId, pageable)
        return new FunctionalIterablePage(pageable, page,
            (pageable: Pageable) => this.findAllForProjectSinglePage(projectId, pageable))
    }

    public findAllForProjectSinglePage(projectId: string, pageable: Pageable): Promise<Page<ConfigurationDefinition>> {
        return this.serviceProxy.invoke('findAllForProject', [projectId, pageable])
    }

    public findConfiguration<T>(configurationDefinitionId: string): Promise<T | null> {
        return this.serviceProxy.invoke('findConfiguration', [configurationDefinitionId])
    }

    public saveConfiguration<T>(configurationDefinitionId: string, configuration: T): Promise<T> {
        return this.serviceProxy.invoke('saveConfiguration', [configurationDefinitionId, configuration])
    }

    public updateConfiguration<T>(configurationDefinitionId: string, configuration: Partial<T>): Promise<T> {
        return this.serviceProxy.invoke('updateConfiguration', [configurationDefinitionId, configuration])
    }
}
