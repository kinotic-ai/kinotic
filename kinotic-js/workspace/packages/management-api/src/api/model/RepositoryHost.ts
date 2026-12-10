import type { RepoHostType } from '@/api/model/RepoHostType'

/**
 * A host projects' repositories are kept on.
 */
export interface RepositoryHost {

    /** Which host this is. */
    type: RepoHostType

    /**
     * The base URL of the host's web pages as a person's browser reaches it (no trailing slash): a repository's page is
     * this URL followed by `/` and its `repoFullName`.
     */
    webBaseUrl: string
}
