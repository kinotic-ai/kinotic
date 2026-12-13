/**
 * What a {@link RepositoryRef} is.
 */
export enum RepositoryRefType {

    /** A branch, which moves with each commit made to it. */
    BRANCH = 'BRANCH',

    /** A tag, which names one commit. */
    TAG = 'TAG',
}
