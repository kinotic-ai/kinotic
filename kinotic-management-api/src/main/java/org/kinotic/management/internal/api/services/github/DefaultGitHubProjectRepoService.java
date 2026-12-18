package org.kinotic.management.internal.api.services.github;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.ProjectRepoToken;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.model.github.GitHubAppInstallation;
import org.kinotic.management.api.services.github.GitHubProjectRepoService;
import org.kinotic.management.internal.api.repositories.GitHubAppInstallationRepository;
import org.kinotic.management.internal.api.services.ProjectRepoFiles;
import org.kinotic.management.internal.api.services.ProjectRepoTokenIssuer;
import org.kinotic.management.internal.api.services.GitCommit;
import org.kinotic.management.internal.api.services.GitFile;
import org.kinotic.management.internal.api.services.GitTree;
import org.kinotic.management.internal.api.services.github.client.GitHubApiClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultGitHubProjectRepoService implements GitHubProjectRepoService, ProjectRepoTokenIssuer, ProjectRepoFiles {

    private final ProjectRepository projectRepository;
    private final GitHubAppInstallationRepository installationRepository;
    private final GitHubApiClient apiClient;

    @Override
    public RepoHostType repoHost() {
        return RepoHostType.GITHUB;
    }

    @Override
    public Future<ProjectRepoToken> issueReadToken(Project project) {
        return issueToken(project, GitHubApiClient.READ_CONTENTS);
    }

    @Override
    public Future<ProjectRepoToken> issueWriteToken(Project project) {
        return issueToken(project, GitHubApiClient.WRITE_CONTENTS);
    }

    @Override
    public Future<GitTree> findFiles(Project project) {
        return issueReadToken(project).compose(token -> apiClient.findFiles(token.getToken(),
                                                                            project.getRepoFullName(),
                                                                            project.getRepoDefaultBranch()));
    }

    @Override
    public Future<String> findHead(Project project) {
        return issueReadToken(project).compose(token -> apiClient.findHead(token.getToken(),
                                                                           project.getRepoFullName(),
                                                                           project.getRepoDefaultBranch()));
    }

    @Override
    public Future<String> findFile(Project project, String commitSha, String path) {
        return issueReadToken(project).compose(token -> apiClient.findFile(token.getToken(),
                                                                           project.getRepoFullName(),
                                                                           commitSha,
                                                                           path));
    }

    @Override
    public Future<List<GitCommit>> findCommits(Project project, int limit) {
        return issueReadToken(project).compose(token -> apiClient.findCommits(token.getToken(),
                                                                              project.getRepoFullName(),
                                                                              project.getRepoDefaultBranch(),
                                                                              limit));
    }

    @Override
    public Future<String> findCommitDiff(Project project, String commitSha) {
        return issueReadToken(project).compose(token -> apiClient.findCommitDiff(token.getToken(),
                                                                                 project.getRepoFullName(),
                                                                                 commitSha));
    }

    @Override
    public Future<String> commitFiles(Project project, String parentSha, String message, List<GitFile> files) {
        return issueWriteToken(project).compose(token -> apiClient.commitFiles(token.getToken(),
                                                                               project.getRepoFullName(),
                                                                               project.getRepoDefaultBranch(),
                                                                               parentSha,
                                                                               message,
                                                                               files));
    }

    private Future<ProjectRepoToken> issueToken(Project project, Map<String, String> permissions) {
        return requireInstallation(project).compose(install ->
                apiClient.getToken(install.getGithubInstallationId(), project.getRepoId(), permissions)
                         .map(base -> new ProjectRepoToken(
                                 base.getToken(),
                                 base.getExpiresAt(),
                                 "https://github.com/" + project.getRepoFullName() + ".git",
                                 project.getRepoDefaultBranch())));
    }

    @Override
    public Future<Void> createTag(String organizationId, String projectId, String tagName, String sha) {
        return createRef(organizationId, projectId, "refs/tags/" + tagName, sha);
    }

    @Override
    public Future<Void> createBranch(String organizationId, String projectId, String branchName, String sha) {
        return createRef(organizationId, projectId, "refs/heads/" + branchName, sha);
    }

    private Future<Void> createRef(String organizationId, String projectId, String refName, String sha) {
        return resolve(organizationId, projectId).compose(ctx ->
                apiClient.getToken(ctx.install().getGithubInstallationId(),
                                   ctx.project().getRepoId(),
                                   GitHubApiClient.WRITE_CONTENTS)
                         .compose(token -> apiClient.createRef(token.getToken(),
                                                               ctx.project().getRepoFullName(),
                                                               refName, sha)));
    }

    // GitHubProjectRepoService callers are trusted in-process code passing the organizationId, so
    // authorization is validation of that organizationId: the org-scoped project lookup finds nothing
    // for a project of another org
    private Future<RepoContext> resolve(String organizationId, String projectId) {
        return projectRepository.findById(projectId, organizationId).compose(project -> {
            if (project == null || project.getRepoFullName() == null || project.getRepoHost() != RepoHostType.GITHUB) {
                throw new IllegalStateException("Project " + projectId + " of organization "
                        + organizationId + " has no GitHub repo provisioned");
            }
            return requireInstallation(project).map(install -> new RepoContext(project, install));
        });
    }

    // The project's organization must still have a GitHub install
    private Future<GitHubAppInstallation> requireInstallation(Project project) {
        if (project.getRepoId() == null) {
            throw new IllegalStateException("Project " + project.getId() + " of organization "
                    + project.getOrganizationId() + " has no GitHub repo provisioned");
        }
        return installationRepository.findAll(project.getOrganizationId(), Pageable.ofSize(1))
                .map(Page::getContent)
                .map(installs -> {
                    if (installs.isEmpty()) {
                        throw new IllegalStateException(
                                "GitHub install for organization " + project.getOrganizationId() + " no longer exists");
                    }
                    return installs.getFirst();
                });
    }

    private record RepoContext(Project project, GitHubAppInstallation install) {}
}
