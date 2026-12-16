import type { DeviceType } from '@/api/model/DeviceType'

/**
 * How many organizations reached each step from signing up to using Kinotic, and where their founders signed
 * up from, as of the last daily rollup.
 */
export interface OrganizationActivitySummary {

    /** Whether the system's `kinotic.cloud` feature flag is on, so sign-ups and the daily rollup are recorded. */
    enabled: boolean

    /** The number of organizations. */
    organizationCount: number

    /** The number of organizations whose users connected an LLM assistant. */
    llmConnectedCount: number

    /** The number of organizations with at least one application. */
    withApplicationCount: number

    /** The number of organizations with a user who signed in, or a project deploy that started, in the last 7 days. */
    activeLast7DaysCount: number

    /** The number of organizations by the country their founder signed up from, for those whose country was recorded. */
    countByCountry: Record<string, number>

    /** The number of organizations by the type of device their founder signed up on, for those whose sign-up was recorded. */
    countByDeviceType: Partial<Record<DeviceType, number>>

    /** When the last rollup ran, or null when none has. */
    rolledUp: string | null

}
