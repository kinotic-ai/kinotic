import { MANAGEMENT_API_ZONE } from '@/api/Zones'
import type { IKinotic } from '@kinotic-ai/core'
import { CrudServiceProxy, type ICrudServiceProxy } from '@kinotic-ai/core'
import { Application } from '@/api/model/Application'
import type { JobRun } from '@/api/model/grind/JobRun'
import { TenantManagement } from '@/api/model/TenantManagement'


export interface IApplicationService extends ICrudServiceProxy<Application> {

    /**
     * Creates a new application if it does not already exist, deriving its id from the
     * slugified name. The organization id is derived from the authenticated participant on
     * the server.
     * @param name the name of the application to create
     * @param description the description of the application to create
     * @param tenantManagement who creates and administers the application's tenants, or omitted
     *        for TENANT_ADMINISTRATORS. SYSTEM applies to users created while it is in force, so
     *        it is chosen before the application has users
     * @return {@link Promise} emitting the created application, or the existing application
     *         whose id matches the slugified name
     */
    createApplicationIfNotExist(name: string, description: string, tenantManagement?: TenantManagement): Promise<Application>

    /**
     * This operation makes all the recent writes immediately available for search.
     * @return a Promise that resolves when the operation is complete
     */
    syncIndex(): Promise<void>

    /**
     * Starts the job that deletes the application, as {@link deleteById} does, resolving once the
     * run and its tasks are recorded, while the job executes. The run is followed through
     * Kinotic.jobMonitoring, and its outcome is the delete's.
     * @param id the id of the application to delete
     * @return {@link Promise} emitting the run deleting the application, or null when the
     *         organization has no application with the id; rejects while a run is deleting the
     *         application
     */
    startDelete(id: string): Promise<JobRun | null>

}

export class ApplicationService extends CrudServiceProxy<Application> implements IApplicationService {

    constructor(kinotic: IKinotic) {
        super(kinotic.serviceProxy(`${MANAGEMENT_API_ZONE}~org.kinotic.management.api.services.ApplicationService`))
    }

    public createApplicationIfNotExist(name: string, description: string, tenantManagement?: TenantManagement): Promise<Application> {
        return this.serviceProxy.invoke('createApplicationIfNotExist', [name, description, tenantManagement])
    }

    public syncIndex(): Promise<void> {
        return this.serviceProxy.invoke('syncIndex', [])
    }

    public startDelete(id: string): Promise<JobRun | null> {
        return this.serviceProxy.invoke('startDelete', [id])
    }

}
