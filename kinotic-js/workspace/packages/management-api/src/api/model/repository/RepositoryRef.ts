import type { RepositoryRefType } from '@/api/model/repository/RepositoryRefType'

/**
 * A name a repository gives one of its commits: a branch or a tag.
 */
export interface RepositoryRef {

    /** The name, such as `main` or `v1.0.0`. */
    name: string

    /** Whether the name is a branch or a tag. */
    type: RepositoryRefType

    /** The SHA of the commit the name points at. */
    commitSha: string
}
