import type { ExperienceViewStatusType } from '@/api/model/experience/ExperienceViewStatusType'

/**
 * A view the assistant wrote for the user, as the application's page needs it to list and load it.
 */
export interface ExperienceViewInfo {

    id: string

    name: string

    /**
     * What the view shows.
     */
    description: string | null

    /**
     * Whether the user keeps the view among their saved views.
     */
    pinned: boolean

    /**
     * The path of the built bundle within the application's site, an ES module that exports mount, or
     * null while none is built.
     */
    url: string | null

    /**
     * The number of the view's latest saved version, counted from 1.
     */
    version: number

    /**
     * The phase the build of the view's latest version is in.
     */
    status: ExperienceViewStatusType

    /**
     * Why the last build failed, or null when it did not.
     */
    failure: string | null

    /**
     * When the view was last changed, as an ISO-8601 timestamp.
     */
    updated: string
}
