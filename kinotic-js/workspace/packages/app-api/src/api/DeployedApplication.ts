import { appZone } from '@/api/Zones'

/**
 * The organization and application a process belongs to, as the Kinotic OS deployment that started it sets them in
 * the `KINOTIC_ORGANIZATION_ID` and `KINOTIC_APPLICATION_ID` environment variables. A process that runs outside a
 * deployment, such as a microservice started on a developer's machine, sets the two variables itself.
 */
export interface DeployedApplication {
    readonly organizationId: string
    readonly applicationId: string
    /** The zone the application's services live in, app.<organizationId>.<applicationId> */
    readonly zone: string
}

/**
 * Reads the {@link DeployedApplication} this process belongs to from its environment.
 * @return the organization and application the environment names
 * @throws Error when either variable is unset, or the process has no environment, as in a browser
 */
export function deployedApplication(): DeployedApplication {
    const env = typeof process !== 'undefined' ? process.env : undefined
    const organizationId = env?.KINOTIC_ORGANIZATION_ID
    const applicationId = env?.KINOTIC_APPLICATION_ID
    if (!organizationId || !applicationId) {
        throw new Error('KINOTIC_ORGANIZATION_ID and KINOTIC_APPLICATION_ID must name the application this process belongs to')
    }
    return { organizationId, applicationId, zone: appZone(organizationId, applicationId) }
}
