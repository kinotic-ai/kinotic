/**
 * The phases of a view's build.
 */
export enum ExperienceViewStatusType {
    /**
     * A build job is bundling the view's source.
     */
    BUILDING = 'BUILDING',
    /**
     * The bundle of the view's source is stored and can be loaded.
     */
    BUILT = 'BUILT',
    /**
     * The build of the view's source failed.
     */
    FAILED = 'FAILED'
}
