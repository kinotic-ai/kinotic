/**
 * A file of a repository as it is at one commit.
 */
export interface RepositoryFile {

    /** The file's path from the root of the repository. */
    path: string

    /** The size of the file in bytes. */
    size: number

    /** Whether the file holds something other than text, as far as its first bytes tell. */
    binary: boolean

    /** The file's text. Null for a binary file and for one larger than 1 MiB. */
    content: string | null
}
