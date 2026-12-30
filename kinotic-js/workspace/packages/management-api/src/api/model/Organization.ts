import type { Identifiable } from '@kinotic-ai/core'

/**
 * Represents an organization developing applications on the Kinotic OS platform.
 * Organizations provide the boundary for teams, applications, users, and the OIDC providers their sign-ins offer.
 *
 * No two organizations' names have the same slug, so a person can name an organization by typing its name.
 */
export class Organization implements Identifiable<string> {
    /**
     * Random lowercase letters and digits, assigned when the organization is created and never given to another
     * organization; the oldest organizations have the slug of their name. It names the organization in its hosts,
     * zones and login URL.
     */
    public id: string | null = null
    public name: string = ''
    /** The slug of {@link name}, which no other organization's name has. */
    public slug: string | null = null
    public description: string | null = null
    public createdBy: string | null = null
    public created: string | null = null
    public updated: string | null = null
}
