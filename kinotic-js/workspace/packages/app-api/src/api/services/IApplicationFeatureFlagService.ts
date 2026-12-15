import type { IKinotic, IServiceProxy } from '@kinotic-ai/core'

/**
 * Whether the features of an application are on for its signed-in user: the most specific feature flag of a
 * feature's name decides, the user's tenant's, else the application's, else its organization's, else the system's,
 * and a feature no flag names is off. The organization's administrators set the flags; an application's users only
 * read them.
 */
export interface IApplicationFeatureFlagService {

    /** Whether the feature `name` is on for the calling user. */
    isEnabled(name: string): Promise<boolean>

    /** Whether each feature a flag names is on for the calling user, keyed by the flag's name. */
    findAllEnabled(): Promise<Record<string, boolean>>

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

}
