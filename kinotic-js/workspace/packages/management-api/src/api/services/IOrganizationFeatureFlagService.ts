import { MANAGEMENT_API_ZONE } from '@/api/Zones'
import type { IKinotic, IServiceProxy } from '@kinotic-ai/core'
import { FunctionalIterablePage, type IterablePage, type Page, type Pageable } from '@kinotic-ai/core'
import type { FeatureFlag } from '@/api/model/FeatureFlag'

/**
 * The caller's organization's feature flags: switches that turn a feature on or off for the organization, for one of
 * its applications, or for one tenant of an application, and whether a feature is on for one of those scopes. The
 * most specific flag of a feature's name decides: the tenant's, else the application's, else the organization's,
 * else the system's, and a feature no flag names is off. For a system participant the flags are the system's own,
 * which decide for every organization that sets none of its own. Every operation acts for the organization of the
 * authenticated participant and reaches no other organization's flags.
 */
export interface IOrganizationFeatureFlagService {

    /** The organization's flags, of every scope and on or off, a page at a time. */
    findAll(pageable: Pageable): Promise<IterablePage<FeatureFlag>>

    /**
     * Whether the feature `name` is on for a scope of the organization: the organization itself when `applicationId`
     * is null, the application when `tenantId` is null, else the tenant.
     */
    isEnabled(name: string, applicationId: string | null, tenantId: string | null): Promise<boolean>

    /** Whether each feature a flag names is on for a scope of the organization, keyed by the flag's name. */
    findAllEnabled(applicationId: string | null, tenantId: string | null): Promise<Record<string, boolean>>

    /**
     * Saves the flag of the scope and name it carries, replacing that scope's existing flag of the name. Its
     * `organizationId` is the caller's and its id is derived from the scope and the name, whatever either carried. A
     * name may hold at most 200 characters, and one starting with `kinotic.` is taken only by a flag of the system.
     * Returns the flag as saved, with its id.
     */
    save(flag: FeatureFlag): Promise<FeatureFlag>

    /**
     * Deletes the organization's flag, so the next broader scope's flag of its name decides for its scope; nothing
     * happens for an id the organization has no flag by.
     */
    deleteById(id: string): Promise<void>

}

export class OrganizationFeatureFlagService implements IOrganizationFeatureFlagService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy(`${MANAGEMENT_API_ZONE}~org.kinotic.management.api.services.OrganizationFeatureFlagService`)
    }

    public async findAll(pageable: Pageable): Promise<IterablePage<FeatureFlag>> {
        const page: Page<FeatureFlag> = await this.findAllSinglePage(pageable)
        return new FunctionalIterablePage(pageable, page, (pageable: Pageable) => this.findAllSinglePage(pageable))
    }

    public isEnabled(name: string, applicationId: string | null, tenantId: string | null): Promise<boolean> {
        return this.serviceProxy.invoke('isEnabled', [name, applicationId, tenantId])
    }

    public findAllEnabled(applicationId: string | null, tenantId: string | null): Promise<Record<string, boolean>> {
        return this.serviceProxy.invoke('findAllEnabled', [applicationId, tenantId])
    }

    public save(flag: FeatureFlag): Promise<FeatureFlag> {
        return this.serviceProxy.invoke('save', [flag])
    }

    public deleteById(id: string): Promise<void> {
        return this.serviceProxy.invoke('deleteById', [id])
    }

    private findAllSinglePage(pageable: Pageable): Promise<Page<FeatureFlag>> {
        return this.serviceProxy.invoke('findAll', [pageable])
    }

}
