/**
 * A commit of a repository.
 */
export interface RepositoryCommit {

    /** The commit's SHA, which also reads the repository as it was at this commit when given as a ref. */
    sha: string

    /** The commit's message. */
    message: string

    /** The name of the commit's author. */
    authorName: string

    /** When the author made the commit. */
    authored: string
}
