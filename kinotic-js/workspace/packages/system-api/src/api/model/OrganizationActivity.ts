import type { Identifiable } from '@kinotic-ai/core'
import type { DeviceType } from '@/api/model/DeviceType'
import type { MetaAdClick } from '@/api/model/MetaAdClick'
import type { UtmTags } from '@/api/model/UtmTags'

/**
 * How far one organization has come with Kinotic and how active it is, as of the last rollup.
 * Keyed by the organization's id. The activity of a deleted organization keeps the counts and dates of its last
 * rollup, without what identifies a person: its name, its founder's name and email, and Meta's id of the click.
 */
export interface OrganizationActivity extends Identifiable<string> {

    /** The organization's id. */
    id: string

    /** The organization's name when the rollup ran, or null once the organization is deleted. */
    organizationName: string | null

    /** When the organization was created. */
    created: string

    /** The email of the user who founded the organization, or null when that is not known or the organization is deleted. */
    founderEmail: string | null

    /** The display name of the user who founded the organization, or null when that is not known or the organization is deleted. */
    founderName: string | null

    /** The country its founder signed up from, or null when that is not known. */
    country: string | null

    /** The region of the country its founder signed up from, or null when that is not known. */
    region: string | null

    /** The type of device its founder signed up on, or null when that is not known. */
    deviceType: DeviceType | null

    /** The UTM tags of the ad link that first brought its founder to the website, or null when none was recorded. */
    utmTags: UtmTags | null

    /** Meta's click and ad ids of the link that brought its founder to the website, or null when none was recorded. */
    metaAdClick: MetaAdClick | null

    /** The number of the organization's applications. */
    applicationCount: number

    /** The number of the organization's projects. */
    projectCount: number

    /** The number of entity definitions the organization's projects model. */
    entityDefinitionCount: number

    /** The number of users of the organization. */
    memberCount: number

    /** The number of users of all the organization's applications. */
    applicationUserCount: number

    /** The number of service calls the organization's users made in the 7 days before the rollup. */
    memberCallsLast7Days: number

    /** The number of service calls the organization's users made in the 30 days before the rollup. */
    memberCallsLast30Days: number

    /** The number of service calls the users of the organization's applications made in the 7 days before the rollup. */
    applicationUserCallsLast7Days: number

    /** The number of service calls the users of the organization's applications made in the 30 days before the rollup. */
    applicationUserCallsLast30Days: number

    /** The number of tool calls the organization's connected LLM assistants made in the 7 days before the rollup. */
    llmCallsLast7Days: number

    /** The number of tool calls the organization's connected LLM assistants made in the 30 days before the rollup. */
    llmCallsLast30Days: number

    /** The number of turns Kin took building the organization's applications in the 7 days before the rollup. */
    builderTurnsLast7Days: number

    /** The number of turns Kin took building the organization's applications in the 30 days before the rollup. */
    builderTurnsLast30Days: number

    /** The number of the builder turns of the last 7 days a reviewer should look at, such as one that failed or was cut off. */
    flaggedBuilderTurnsLast7Days: number

    /** The number of the builder turns of the last 30 days a reviewer should look at, such as one that failed or was cut off. */
    flaggedBuilderTurnsLast30Days: number

    /** The number of tokens the builder turns of the last 7 days used. */
    builderTokensLast7Days: number

    /** The number of tokens the builder turns of the last 30 days used. */
    builderTokensLast30Days: number

    /** What Kin's builds for the organization cost in the week of the rollup, in millionths of a dollar. */
    buildSpendThisWeekMicroDollars: number

    /** When Kin took its first turn building an application of the organization, or null when it has not. */
    firstBuiltWithKin: string | null

    /** The number of the organization's users who built an application with Kin. */
    builderCount: number

    /**
     * The number of those builders who came back to build with Kin in a later session than their first, eight hours
     * or more after their last turn.
     */
    returningBuilderCount: number

    /** The number of LLM assistants and other MCP hosts the organization's users connected. */
    llmConnectionCount: number

    /** When the organization's users connected their first LLM assistant, or null when they have not. */
    llmFirstConnected: string | null

    /** When a user of the organization last signed in, or null when none has. */
    lastSignedIn: string | null

    /**
     * Whether, in the 7 days before the rollup, a member, an application user or a connected LLM assistant made a
     * call.
     */
    active: boolean

    /**
     * When the organization's first application was created, or null when it has none. For an application created
     * before creation times were kept, when a rollup first counted it.
     */
    firstApplicationCreated: string | null

    /**
     * When the organization's first project was created, or null when it has none. For a project created before
     * creation times were kept, when a rollup first counted it.
     */
    firstProjectCreated: string | null

    /** When the organization's first project deploy started, or null when none has. */
    firstDeployed: string | null

    /** When the first user of one of the organization's applications was created, or null when there is none. */
    firstApplicationUserCreated: string | null

    /** When the rollup that wrote this ran. */
    rolledUp: string

    /** When the organization was deleted, or null while it exists. */
    deleted: string | null

}
