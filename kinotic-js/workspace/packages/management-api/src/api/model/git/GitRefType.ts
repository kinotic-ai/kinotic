/**
 * What a {@link GitRef} is.
 */
export enum GitRefType {

    /** A branch, which moves with each commit made to it. */
    BRANCH = 'BRANCH',

    /** A tag, which names one commit. */
    TAG = 'TAG',
}
