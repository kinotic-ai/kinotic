package org.kinotic.management.api.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * A host projects' repositories are kept on.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class RepositoryHost {

    /** Which host this is. */
    private RepoHostType type;

    /**
     * The base URL of the host's web pages as a person's browser reaches it (no trailing slash): a repository's page is
     * this URL followed by {@code /} and its {@code repoFullName}. Null for the system's Gitea, whose pages are not
     * published.
     */
    private String webBaseUrl;

}
