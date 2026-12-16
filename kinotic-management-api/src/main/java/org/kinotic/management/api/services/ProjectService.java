package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.WatchEvent;
import org.kinotic.domain.api.model.WatchEventType;
import org.kinotic.domain.api.services.ApplicationScopedCrudService;
import org.kinotic.idl.api.annotations.AuthzCheck;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.annotations.AuthzUnchecked;
import org.kinotic.idl.api.utils.AuthzConstants;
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
@AuthzResource(value = ProjectService.RESOURCE_TYPE, parent = AuthzConstants.APPLICATION_TYPE)
public interface ProjectService extends ApplicationScopedCrudService<Project, String> {

    /** The resource type a project is in the authorization model. */
    String RESOURCE_TYPE = AuthzConstants.PROJECT_TYPE;

    /**
     * Returns the project with the given id when the caller may see it: a project the caller may read, or one
     * containing an entity definition the caller may read.
     *
     * @param id the project's id
     * @return a {@link Future} emitting the project, or null when none has the id or the caller may not see it
     */
    @Override
    @AuthzUnchecked
    Future<Project> findById(String id);

    /**
     * Returns the number of projects the caller may see: those the caller may read, and those containing an
     * entity definition the caller may read.
     *
     * @return {@link Future} emitting the number of projects
     */
    @Override
    @AuthzUnchecked
    Future<Long> count();

    /**
     * Returns a {@link Page} of the projects the caller may see: those the caller may read, and those containing
     * an entity definition the caller may read.
     *
     * @param pageable the page settings to be used
     * @return a page of projects
     */
    @Override
    @AuthzUnchecked
    Future<Page<Project>> findAll(Pageable pageable);

    /**
     * Returns a {@link Page} of the projects matching the search text among those the caller may see, as
     * {@link #findAll(Pageable)} lists them.
     *
     * @param searchText the text to search for projects for
     * @param pageable   the page settings to be used
     * @return a page of projects
     */
    @Override
    @AuthzUnchecked
    Future<Page<Project>> search(String searchText, Pageable pageable);

    /**
     * Returns the number of the application's projects the caller may see, as {@link #findAll(Pageable)} lists
     * them.
     *
     * @param applicationId the application's id
     * @return {@link Future} emitting the number of projects
     */
    @Override
    @AuthzUnchecked
    Future<Long> countForApplication(String applicationId);

    /**
     * Returns a {@link Page} of the application's projects the caller may see, as {@link #findAll(Pageable)}
     * lists them.
     *
     * @param applicationId the application's id
     * @param pageable      the page settings to be used
     * @return a page of projects
     */
    @Override
    @AuthzUnchecked
    Future<Page<Project>> findAllForApplication(String applicationId, Pageable pageable);

    /**
     * Creates a new project if it does not already exist. If the project's application already holds a project
     * with the same id, returns the existing project without modification.
     *
     * @param project the project to create; the id is auto-derived from the application id
     *                and slugified name if not set
     * @return a {@link Future} emitting the created or existing project, or failing with an
     *         {@link IllegalArgumentException} when another application's project holds the id
     */
    Future<Project> createProjectIfNotExist(Project project);

    /**
     * Where the repository of a project the caller's organization creates next is hosted: GitHub once the
     * organization has linked it by installing the system's GitHub App, otherwise the system's Gitea server, which
     * needs no linking. Where the system runs no Gitea server it is always GitHub, which the organization must link
     * before it creates a project. Also gives the base URL of a repository's web page.
     */
    @AuthzUnchecked
    Future<RepositoryHost> getRepositoryHost();

    /**
     * Every host the system keeps projects' repositories on, each with the base URL of a repository's web page: the
     * host of a project is the one whose type is the project's {@code repoHost}.
     */
    @AuthzUnchecked
    Future<List<RepositoryHost>> findRepositoryHosts();

    /**
     * Looks up projects in the current participant's organization whose backing GitHub repo
     * has the given {@code owner/repo} full name. Returns the empty list when no project in
     * that organization is backed by the repo.
     */
    @McpTool(title = "Find by GitHub Repo", readOnlyHint = true)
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
    @AuthzCheck(permission = AuthzConstants.CAN_EDIT)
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
    @AuthzCheck(permission = AuthzConstants.CAN_DELETE)
    @McpTool(destructiveHint = true, openWorldHint = true)
    Future<Project> moveRepositoryToGitHub(String projectId);

}
