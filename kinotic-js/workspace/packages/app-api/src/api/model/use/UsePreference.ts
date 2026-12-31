import type { Identifiable } from '@kinotic-ai/core'

/**
 * Something a user asked Kin, the assistant of the User Specific Experience, to remember,
 * such as how they like their data shown. The assistant follows the user's preferences in every turn. A
 * preference belongs to the user who stated it, and only that user reads or removes it.
 */
export interface UsePreference extends Identifiable<string> {

    id: string

    organizationId: string

    /**
     * The application the user is signed in to, or null for a member of the organization itself.
     */
    applicationId: string | null

    /**
     * The id of the participant the preference belongs to.
     */
    ownerId: string

    /**
     * The preference, in the words it was stated in.
     */
    text: string

    created: string
}
