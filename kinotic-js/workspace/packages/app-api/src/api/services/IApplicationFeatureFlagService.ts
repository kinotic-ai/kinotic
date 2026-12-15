import type { IKinotic, IServiceProxy } from '@kinotic-ai/core'

/**
 * Whether the features of an application are on: the most specific feature flag of a feature's name decides, the
 * tenant's, else the application's, else its organization's, else the system's, and a feature no flag names is off.
 * A signed-in user of the application reads the flags that decide for its own tenant; a runtime of the
 * organization's applications, such as a microservice, names the application and the tenant it decides for, such as
 * the tenant of the user whose request it serves. The organization's members set the flags; these callers only read
 * them.
 */
export interface IApplicationFeatureFlagService {

    /** Whether the feature `name` is on for the calling user. */
    isEnabled(name: string): Promise<boolean>

    /** Whether each feature a flag names is on for the calling user, keyed by the flag's name. */
    findAllEnabled(): Promise<Record<string, boolean>>

    /**
     * Whether the feature `name` is on for a tenant of one of the calling runtime's organization's applications, or
     * for the application itself when `tenantId` is null.
     */
    isEnabledFor(name: string, applicationId: string, tenantId: string | null): Promise<boolean>

    /**
     * Whether each feature a flag names is on for a tenant of one of the calling runtime's organization's
     * applications, or for the application itself when `tenantId` is null, keyed by the flag's name.
     */
    findAllEnabledFor(applicationId: string, tenantId: string | null): Promise<Record<string, boolean>>

}

export class ApplicationFeatureFlagService implements IApplicationFeatureFlagService {

    private readonly serviceProxy: IServiceProxy

    constructor(kinotic: IKinotic) {
        this.serviceProxy = kinotic.serviceProxy('app-api~org.kinotic.app.api.services.ApplicationFeatureFlagService')
    }

    public isEnabled(name: string): Promise<boolean> {
        return this.serviceProxy.invoke('isEnabled', [name])
    }

    public findAllEnabled(): Promise<Record<string, boolean>> {
        return this.serviceProxy.invoke('findAllEnabled', [])
    }

    public isEnabledFor(name: string, applicationId: string, tenantId: string | null): Promise<boolean> {
        return this.serviceProxy.invoke('isEnabledFor', [name, applicationId, tenantId])
    }

    public findAllEnabledFor(applicationId: string, tenantId: string | null): Promise<Record<string, boolean>> {
        return this.serviceProxy.invoke('findAllEnabledFor', [applicationId, tenantId])
    }

}
