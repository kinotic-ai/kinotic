package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.ProjectRepoToken;
import org.kinotic.management.api.model.RepoHostType;

/**
 * Issues short-lived credentials for the repositories of one {@link RepoHostType}. Callers pass a project already
 * loaded for the organization it belongs to, whose repository is provisioned on this issuer's host.
 */
public interface ProjectRepoTokenIssuer {

    /**
     * The host whose repositories this issuer issues credentials for.
     */
    RepoHostType repoHost();

    /**
     * Issues a token authorizing a fetch of the project's repository, with a clone URL a deployment's sync workload
     * reaches.
     */
    Future<ProjectRepoToken> issueReadToken(Project project);

    /**
     * Issues a token authorizing writes to the contents of the project's repository, with a clone URL a person's Git
     * client reaches.
     */
    Future<ProjectRepoToken> issueWriteToken(Project project);

}
