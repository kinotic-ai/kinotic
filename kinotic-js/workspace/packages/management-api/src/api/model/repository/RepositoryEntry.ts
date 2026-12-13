import type { RepositoryEntryType } from '@/api/model/repository/RepositoryEntryType'

/**
 * One entry of a directory of a repository.
 */
export interface RepositoryEntry {

    /** The entry's name within its directory. */
    name: string

    /** The entry's path from the root of the repository, with `/` between its segments. */
    path: string

    /** What the entry is. */
    type: RepositoryEntryType

    /** The size of a file in bytes; 0 for every other type of entry. */
    size: number
}
