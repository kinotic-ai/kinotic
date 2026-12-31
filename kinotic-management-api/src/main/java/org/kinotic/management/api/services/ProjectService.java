package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.WatchEvent;
import org.kinotic.domain.api.model.WatchEventType;
import org.kinotic.domain.api.services.ApplicationScopedCrudService;
import org.kinotic.management.api.model.PackageVersion;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.RepositoryHost;
import org.kinotic.management.api.model.deployment.ProjectDependencies;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.idl.api.annotations.McpTool;

import java.util.List;

/**
 * CRUD service for {@link Project} entities, with application-scoped queries
 * inherited from {@link ApplicationScopedCrudService}. A project is created only in an application of
 * the caller's organization that exists and is not being deleted.
 * <p>
 * Deleting a project runs a job owned by the project's application, listed among its organization's job
 * runs, that deletes everything kept for the project: its deployment, removed in the background with the
 * records and logs of its workloads; its named queries; its entity definitions with the data stored under
 * them; the history of the migrations applied to it; its service directory entries; and its earlier job
 * runs that have ended, which leaves the run of the delete as its record. The project's repository is
 * kept. The delete completes when the job does and
 * fails with the job's failure, which leaves the project with whatever the job had not yet deleted;
 * deleting it again continues. A delete made while the job runs for the project is refused.
 */
@Publish
@McpTool
public interface ProjectService extends ApplicationScopedCrudService<Project, String> {

    /**
     * Creates a new project if it does not already exist. If a project with the same id
     * is already present, returns the existing project without modification.
     *
     * @param project the project to create; the id is auto-derived from the application id
     *                and slugified name if not set
     * @return a {@link Future} emitting the created or existing project
     */
    Future<Project> createProjectIfNotExist(Project project);

    /**
     * Where the repository of a project the caller's organization creates next is hosted: GitHub once the
     * organization has linked it by installing the system's GitHub App, otherwise the system's Gitea server, which
     * needs no linking. Where the system runs no Gitea server it is always GitHub, which the organization must link
     * before it creates a project. Also gives the base URL of a repository's web page.
     */
    Future<RepositoryHost> getRepositoryHost();

    /**
     * Every host the system keeps projects' repositories on, each with the base URL of a repository's web page: the
     * host of a project is the one whose type is the project's {@code repoHost}.
     */
    Future<List<RepositoryHost>> findRepositoryHosts();

    /**
     * Lists the npm packages the project asks for, each with the newest version there is, to tell which are
     * behind. Reads the {@code dependencies}, {@code devDependencies} and {@code catalog} of every
     * {@code package.json} on the default branch of the project's repository. A package of the project's own, or
     * one asked for by anything but a version or a range starting at one, is left out. The newest version of a
     * {@code @kinotic-ai} package is the one this server gives a new project, and that of any other package is the
     * latest one npm offers. The {@code @kinotic-ai} packages the project does not ask for come last, with neither a
     * path nor a requested version, for the version to add one at.
     *
     * @param projectId id of the project whose packages to list
     */
    @McpTool(readOnlyHint = true, openWorldHint = true)
    Future<List<PackageVersion>> findPackageVersions(String projectId);

    /**
     * Looks up projects in the current participant's organization whose backing GitHub repo
     * has the given {@code owner/repo} full name. Returns the empty list when no project in
     * that organization is backed by the repo.
     *
     * @param repoFullName the repository's full name, {@code owner/repo}
     */
    @McpTool(title = "Find by GitHub Repo")
    Future<List<Project>> findByRepoFullName(String repoFullName);

    /**
     * Finds the deployment record of the given project in the current participant's
     * organization.
     *
     * @param projectId id of the project the deployment belongs to
     * @return a {@link Future} emitting the deployment record, or {@code null} when the
     *         project has never been deployed
     */
    Future<ProjectDeployment> findDeployment(String projectId);

    /**
     * Deploys the last commit pushed to the project's default branch again, without a new push: for a
     * deployment that failed for a reason outside the commit. The deployment runs in the background, as
     * a push's does, after the one already running when there is one; the project's deployment record
     * says how it went.
     *
     * @param projectId id of the project to deploy again
     * @return a {@link Future} that completes once the deployment is asked for
     * @throws IllegalStateException when the project has never been deployed, or is being deleted
     */
    Future<Void> redeploy(String projectId);

    /**
     * Lists what happened to the deployment of the given project in the current participant's
     * organization and to the records it made, the deployment jobs, build VMs, microservice
     * deployments and UI deployments, newest first, with what caused each.
     *
     * @param projectId id of the project the deployment belongs to
     * @param pageable  the page to return
     * @return a {@link Future} emitting a page of ledger entries, empty when the project has never
     *         been deployed
     */
    Future<Page<WatchEvent>> findDeploymentHistory(String projectId, Pageable pageable);

    /**
     * Lists what happened to the deployments of every project in the current participant's
     * organization and to the records they made, newest first, with what caused each: the entries
     * {@link #findDeploymentHistory(String, Pageable)} lists for each project, limited to the given
     * kinds.
     *
     * @param kinds    the kinds of entries to list
     * @param pageable the page to return
     * @return a {@link Future} emitting a page of ledger entries
     */
    Future<Page<WatchEvent>> findAllDeploymentHistory(List<WatchEventType> kinds, Pageable pageable);

    /**
     * Finds the SBOM of the given project in the current participant's organization: every
     * package version its lockfile installs, how the project reaches each, and which package
     * depends on which.
     *
     * @param projectId id of the project the SBOM belongs to
     * @return a {@link Future} emitting the dependency tree, or {@code null} when the project has
     *         no SBOM of the dependencies its last sync reported
     */
    Future<ProjectDependencies> findDependencies(String projectId);

    /**
     * Re-runs repository initialization for a project left
     * {@link org.kinotic.management.api.model.RepositoryConnectionStatus#INITIALIZATION_FAILED}
     * by creation, persisting the result. Succeeds with the project marked
     * {@link org.kinotic.management.api.model.RepositoryConnectionStatus#CONNECTED} once the
     * baseline is committed.
     *
     * @param projectId id of the project to retry
     * @return a {@link Future} emitting the updated project
     * @throws IllegalStateException when the project is not awaiting an initialization retry, or is being deleted
     */
    @McpTool(openWorldHint = true)
    Future<Project> retryRepoInitialization(String projectId);

    /**
     * Moves a project's repository from the system's Gitea to the GitHub account the organization linked, so its
     * code can be worked on from anywhere GitHub is reached. A repository of the same name is created in that account
     * and receives every branch and tag with their history; the project then deploys from it on each push to its
     * default branch, and its repository on Gitea is deleted.
     *
     * @param projectId id of a project whose repository is on Gitea
     * @return a {@link Future} emitting the project, hosted on GitHub
     * @throws IllegalStateException when the project's repository is not on Gitea, the organization has not linked
     *                               GitHub, or the project is being deleted
     */
    @McpTool(destructiveHint = true, openWorldHint = true)
    Future<Project> moveRepositoryToGitHub(String projectId);

}
