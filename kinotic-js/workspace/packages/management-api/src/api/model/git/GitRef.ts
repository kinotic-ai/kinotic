import type { GitRefType } from '@/api/model/git/GitRefType'

/**
 * A name a repository gives one of its commits: a branch or a tag.
 */
export interface GitRef {

    /** The name, such as `main` or `v1.0.0`. */
    name: string

    /** Whether the name is a branch or a tag. */
    type: GitRefType

    /** The SHA of the commit the name points at. */
    commitSha: string
}
