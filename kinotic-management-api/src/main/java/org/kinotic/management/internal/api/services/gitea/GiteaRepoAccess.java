package org.kinotic.management.internal.api.services.gitea;

/**
 * The access a token issued for a project's Gitea repository grants.
 */
enum GiteaRepoAccess {

    /** Fetching the repository, as a deployment's sync workload does. */
    READ,

    /** Fetching the repository and pushing to it, as a person or a coding agent committing to the project does. */
    WRITE

}
