import type { Identifiable } from '@kinotic-ai/core'

/**
 * A group of an organization's members, or of the users of one of its applications, so one grant reaches all of
 * them. Its members are in the authorization store; this record holds its name and description.
 */
export class Group implements Identifiable<string> {
    /** Minted by the server at creation. */
    public id: string | null = null

    /** The organization the group belongs to, set by the server from the caller. */
    public organizationId: string | null = null

    /** The application whose users the group holds, set by the server; null for a group of the organization's members. */
    public applicationId: string | null = null

    /**
     * Whether this is the group every user of the application joins when created, so the roles granted to it are
     * what a new user starts with. Set by the server.
     */
    public defaultGroup: boolean = false

    public name: string = ''

    public description: string | null = null

    public created: string | null = null

    public updated: string | null = null
}
