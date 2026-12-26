package org.kinotic.management.api.model;

import org.kinotic.domain.api.model.ApplicationScoped;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
public class Project implements ApplicationScoped<String> {

    /**
     * The id of the project.
     * All project ids are unique throughout the entire system.
     */
    private String id;

    private String organizationId;

    /**
     * The id of the application that this project belongs to.
     * All application ids are unique throughout the entire system.
     */
    private String applicationId;

    /**
     * The name of the project.
     */
    private String name;

    /**
     * The description of the project.
     */
    private String description;

    /**
     * The source of truth for the project.
     */
    private ProjectType sourceOfTruth;

    /**
     * Where the repository backing this project is hosted. Stamped at create time by the repo provisioner: GitHub
     * when the project's organization has linked GitHub, otherwise the system's Gitea server where the deployment
     * runs one.
     */
    private RepoHostType repoHost;

    /**
     * Full name ({@code owner/repo}) of the repository backing this project on its {@link #repoHost}.
     * Stamped at create time by the repo provisioner; not synced back from the host.
     */
    private String repoFullName;

    /**
     * The host's stable repository id. Survives a rename on the host's side.
     */
    private Long repoId;

    /**
     * Default branch of the backing repository at the time it was provisioned
     * (e.g. {@code main}).
     */
    private String repoDefaultBranch;

    /**
     * The commit the backing repository was initialized with, the rendered project template, or {@code null} when
     * the host delivers no push for it. Stamped by the repo provisioner.
     */
    private String starterCommitSha;

    /**
     * Visibility chosen for the backing repository at create time. The SPA sets
     * this before save; the platform passes it through to GitHub.
     */
    private boolean repoPrivate;

    /**
     * Connection state between this project and its backing GitHub repository.
     * {@link RepositoryConnectionStatus#CONNECTED} at provision time;
     * webhook handlers flip to {@link RepositoryConnectionStatus#DISCONNECTED}
     * when GitHub revokes access to the repo.
     */
    private RepositoryConnectionStatus repoConnectionStatus;

    /**
     * Whether the project is being deleted: set by the platform when its deletion starts, after which a write of
     * the project, of its entity definitions or named queries, and a run of its migrations are refused. A value a
     * caller saves is replaced.
     */
    private boolean deleting;

    /**
     * When the project was created, or {@code null} for one created before its creation time was kept. Set when the
     * project is created; a value a caller saves is replaced.
     */
    private Date created;

    /**
     * The date and time the project was updated.
     */
    private Date updated;

    /**
     * Whether a push of the given commit delivered the project's starter template rather than the project's own code.
     *
     * @param commitSha the commit pushed
     */
    public boolean isStarterCommit(String commitSha) {
        // the push of a retried initialization can arrive before the project is saved with its commit
        return repoConnectionStatus == RepositoryConnectionStatus.INITIALIZATION_FAILED || commitSha.equals(starterCommitSha);
    }

}
