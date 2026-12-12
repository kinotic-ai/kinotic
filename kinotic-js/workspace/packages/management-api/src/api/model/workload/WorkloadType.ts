/**
 * What a workload is for, which decides the secrets its node is issued each time it starts the VM. A
 * workload without a type is issued none.
 */
export enum WorkloadType {
    /** Brings a project's checkout to a commit and synchronizes the project, as the project's sync machine. */
    PROJECT_SYNC = 'PROJECT_SYNC',
    /** Records the SBOM of a project's checkout, as the project's sync machine. */
    PROJECT_SBOM = 'PROJECT_SBOM',
    /** Serves one microservice of a project, as the microservice's own machine. */
    MICROSERVICE = 'MICROSERVICE',
    /** Uploads the built UIs of a deploy to their sites. */
    UI_PUBLISH = 'UI_PUBLISH',
    /** Deletes the files of a site. */
    SITE_REMOVAL = 'SITE_REMOVAL',
    /** Builds and stores the bundle of one version of a user's view. */
    VIEW_BUILD = 'VIEW_BUILD'
}
