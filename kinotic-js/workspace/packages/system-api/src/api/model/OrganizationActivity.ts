import type { Identifiable } from '@kinotic-ai/core'
import type { DeviceType } from '@/api/model/DeviceType'

/**
 * How far one organization has come with Kinotic and how active it is, as of the last daily rollup.
 * Keyed by the organization's id.
 */
export interface OrganizationActivity extends Identifiable<string> {

    /** The organization's id. */
    id: string

    /** The organization's name when the rollup ran. */
    organizationName: string

    /** When the organization was created. */
    created: string

    /** The email of the user who founded the organization, or null when that is not known. */
    founderEmail: string | null

    /** The display name of the user who founded the organization, or null when that is not known. */
    founderName: string | null

    /** The country its founder signed up from, or null when that is not known. */
    country: string | null

    /** The region of the country its founder signed up from, or null when that is not known. */
    region: string | null

    /** The type of device its founder signed up on, or null when that is not known. */
    deviceType: DeviceType | null

    /** The number of the organization's applications. */
    applicationCount: number

    /** The number of the organization's projects. */
    projectCount: number

    /** The number of entity definitions the organization's projects model. */
    entityDefinitionCount: number

    /** The number of users of the organization. */
    memberCount: number

    /** The number of users of the organization who signed in in the 7 days before the rollup. */
    activeMembersLast7Days: number

    /** The number of users of all the organization's applications. */
    applicationUserCount: number

    /** The number of users of the organization's applications who signed in in the 7 days before the rollup. */
    activeApplicationUsersLast7Days: number

    /** The number of users of the organization's applications who signed in in the 30 days before the rollup. */
    activeApplicationUsersLast30Days: number

    /** The number of assistant conversations in the organization's applications updated in the 7 days before the rollup. */
    conversationsLast7Days: number

    /** The number of assistant conversations in the organization's applications updated in the 30 days before the rollup. */
    conversationsLast30Days: number

    /** The number of LLM assistants and other MCP hosts the organization's users connected. */
    llmConnectionCount: number

    /** When the organization's users connected their first LLM assistant, or null when they have not. */
    llmFirstConnected: string | null

    /** When a user of the organization last signed in, or null when none has. */
    lastSignedIn: string | null

    /** The number of the organization's project deploys started in the 7 days before the rollup. */
    deploysLast7Days: number

    /** The number of the organization's project deploys started in the 30 days before the rollup. */
    deploysLast30Days: number

    /**
     * Whether, in the 7 days before the rollup, a member or an application user signed in, an assistant
     * conversation was updated or a project deploy started.
     */
    active: boolean

    /** When the rollups first counted an application of the organization, or null when none has. */
    firstApplicationCreated: string | null

    /** When the organization's first project deploy started, or null when none has. */
    firstDeployed: string | null

    /** When the first user of one of the organization's applications was created, or null when there is none. */
    firstApplicationUserCreated: string | null

    /** When the rollup that wrote this ran. */
    rolledUp: string

}
