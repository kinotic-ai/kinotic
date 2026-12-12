package org.kinotic.management.api.services;

import io.vertx.core.Future;

/**
 * Decides what a Git request for a repository on the Gitea server the system hosts repositories on may do. Gitea
 * answers the management server alone, which forwards the Git requests it receives, so the tokens Git presents are
 * the system's own: {@code ProjectRepoCredentialService.issueWriteToken} and the deploy job hand them out, each for
 * one repository.
 */
public interface GiteaGitAccessService {

    /**
     * Says whether a token grants a Git request for a repository.
     *
     * @param token        what Git presented as its password
     * @param repoFullName the {@code owner/name} of the repository the request is for, spelled as the clone URL
     *                     issued with the token spells it
     * @param push         whether the request pushes to the repository; otherwise it fetches from it
     * @return whether the system issued the token for that repository, with the access the request needs, less than
     *         an hour ago
     */
    boolean permits(String token, String repoFullName, boolean push);

    /**
     * The value of the {@code Authorization} header a Git request that {@link #permits} granted is forwarded to
     * Gitea with. Gitea accepts it for every repository, so it is sent to Gitea alone.
     */
    Future<String> findGiteaAuthorization();

}
