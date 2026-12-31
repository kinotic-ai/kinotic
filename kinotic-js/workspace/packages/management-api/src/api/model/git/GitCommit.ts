/**
 * A commit of a repository.
 */
export interface GitCommit {

    /** The commit's SHA, which also reads the repository as it was at this commit when given as a ref. */
    sha: string

    /** The commit's message. */
    message: string

    /** The name of the commit's author. */
    authorName: string

    /** When the author made the commit. */
    authored: string

    /**
     * Each file the commit changed: the host's word for how it changed, then the file's path, such as
     * `modified packages/ui/src/App.vue`. Empty when the commit was read without its files.
     */
    changes: string[]
}
