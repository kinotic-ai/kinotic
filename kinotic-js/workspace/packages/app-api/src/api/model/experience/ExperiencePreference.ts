import type { Identifiable } from '@kinotic-ai/core'

/**
 * Something a user of an application asked the Kinotic assistant of the User Specific Experience to remember,
 * such as how they like their data shown. The assistant follows the user's preferences in every turn. A
 * preference belongs to the user who stated it, and only that user reads or removes it.
 */
export interface ExperiencePreference extends Identifiable<string> {

    id: string

    organizationId: string

    applicationId: string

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
