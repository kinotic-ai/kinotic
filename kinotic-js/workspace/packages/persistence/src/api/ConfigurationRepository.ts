import { Kinotic } from '@kinotic-ai/core'
import { ApplicationConfigurationService, type IApplicationConfigurationService } from '@/api/IApplicationConfigurationService'

/**
 * Loads one configuration of an application as an instance of the class that declares it. This is the base
 * class of the repository of each configuration.
 */
export class ConfigurationRepository<T extends object> {

    /**
     * The id of the configuration's definition, which is the organizationId + '.' + applicationId + '.' + name,
     * lowercased
     */
    public readonly configurationId: string

    private readonly create: () => T
    private readonly configurationService: IApplicationConfigurationService

    /**
     * @param configurationOrganizationId the id of the organization that owns the application
     * @param configurationApplicationId the id of the application the configuration is for
     * @param configurationName the name of the class that declares the configuration
     * @param create creates an instance of that class, holding the default each field declares
     * @param configurationService the service to read the configuration through, for a Kinotic instance other
     *                             than the default
     */
    public constructor(configurationOrganizationId: string,
                       configurationApplicationId: string,
                       configurationName: string,
                       create: () => T,
                       configurationService?: IApplicationConfigurationService) {
        this.configurationId = (configurationOrganizationId + '.' + configurationApplicationId + '.' + configurationName).toLowerCase()
        this.create = create
        this.configurationService = configurationService ?? new ApplicationConfigurationService(Kinotic)
    }

    /**
     * Loads the configuration with the value the organization holds for each field, secrets included. A field
     * the organization holds no value for keeps the default the class declares.
     * @return Promise emitting the configuration
     */
    public async load(): Promise<T> {
        const held = await this.configurationService.findConfiguration<Partial<T>>(this.configurationId)
        return Object.assign(this.create(), held ?? {})
    }
}
