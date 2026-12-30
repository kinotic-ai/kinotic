import type { Identifiable } from '@kinotic-ai/core'

/**
 * A named switch that turns a feature on or off for one scope: the whole system, an organization, one of its
 * applications, or one tenant of that application. A check of a flag reads the most specific flag of that name for
 * the checking scope: the tenant's, else the application's, else the organization's, else the system's. A scope has
 * at most one flag of each name, whose id is derived from the scope and the name:
 * `<organizationId>:<applicationId>:<tenantId>:<name>`, with an empty slot for each id the scope does not have.
 */
export class FeatureFlag implements Identifiable<string> {
    /** Names starting with this are the flags of Kinotic itself, which only the system sets. */
    public static readonly RESERVED_NAME_PREFIX = 'kinotic.'

    /** The most characters a name may hold. */
    public static readonly MAX_NAME_LENGTH = 200

    /** Derived from the scope and the name when the flag is saved. */
    public id: string | null = null

    /**
     * The flag's name, such as `checkout.newFlow`: the same name in each scope names the same feature, so a narrower
     * scope's flag decides for that scope over a broader one's.
     */
    public name: string = ''

    /** The owning organization, set from the caller when the flag is saved; `system` for a flag of the whole system. */
    public organizationId: string | null = null

    /** The application the flag is for, or `null` for the organization's own flag. */
    public applicationId: string | null = null

    /** The tenant of the application the flag is for, or `null` unless it is a tenant's. */
    public tenantId: string | null = null

    /** Whether the feature is on for the flag's scope. */
    public enabled: boolean = false

    public description: string | null = null

    public created: string | null = null

    public updated: string | null = null
}
