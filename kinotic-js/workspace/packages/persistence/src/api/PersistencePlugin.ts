import {AdminEntitiesRepository, type IAdminEntitiesRepository} from '@/api/IAdminEntitiesRepository'
import {ApplicationConfigurationService, type IApplicationConfigurationService} from '@/api/IApplicationConfigurationService'
import {EntitiesRepository, type IEntitiesRepository} from '@/api/IEntitiesRepository'
import type { IKinotic, KinoticPlugin } from '@kinotic-ai/core'

export interface IPersistenceExtension {
    entities: IEntitiesRepository
    adminEntities: IAdminEntitiesRepository
    configurations: IApplicationConfigurationService
}

export const PersistencePlugin: KinoticPlugin<IPersistenceExtension> = {
    install(kinotic: IKinotic): IPersistenceExtension {
        return {
            entities: new EntitiesRepository(kinotic),
            adminEntities: new AdminEntitiesRepository(kinotic),
            configurations: new ApplicationConfigurationService(kinotic),
        }
    }
}
