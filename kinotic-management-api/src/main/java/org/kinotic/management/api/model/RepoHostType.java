package org.kinotic.management.api.model;

/**
 * Where the Git repository behind a project is hosted.
 */
public enum RepoHostType {

    /**
     * GitHub, through the system's GitHub App: a project's repository is in the GitHub account its organization
     * linked by installing the App.
     */
    GITHUB,

    /**
     * The Gitea server the system administers: each organization is a Gitea organization holding its projects'
     * repositories, and nothing is linked.
     */
    GITEA

}
