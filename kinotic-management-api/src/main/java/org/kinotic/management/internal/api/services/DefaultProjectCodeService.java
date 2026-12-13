package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.OffsetPageable;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.model.repository.RepositoryCommit;
import org.kinotic.management.api.model.repository.RepositoryEntry;
import org.kinotic.management.api.model.repository.RepositoryFile;
import org.kinotic.management.api.model.repository.RepositoryRef;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.services.ProjectCodeService;
import org.kinotic.management.internal.api.services.gitea.GiteaClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

@Component
@RequiredArgsConstructor
public class DefaultProjectCodeService implements ProjectCodeService {

    private final ProjectRepository projectRepository;
    private final SecurityContext securityContext;
    private final Optional<GiteaClient> giteaClient;

    @Override
    public Future<List<RepositoryRef>> findRefs(String projectId) {
        return read(projectId, GiteaClient::findRefs);
    }

    @Override
    public Future<List<RepositoryEntry>> findEntries(String projectId, String ref, String path) {
        Validate.notBlank(ref, "ref must not be blank");
        return read(projectId, (gitea, repoFullName) -> gitea.findEntries(repoFullName, ref, path != null ? path : ""));
    }

    @Override
    public Future<RepositoryFile> findFile(String projectId, String ref, String path) {
        Validate.notBlank(ref, "ref must not be blank");
        Validate.notBlank(path, "path must not be blank");
        return read(projectId, (gitea, repoFullName) -> gitea.findFile(repoFullName, ref, path));
    }

    @Override
    public Future<Page<RepositoryCommit>> findCommits(String projectId, String ref, String path, Pageable pageable) {
        Validate.notBlank(ref, "ref must not be blank");
        Validate.isInstanceOf(OffsetPageable.class, pageable, "pageable must name a page by its number");
        OffsetPageable page = (OffsetPageable) pageable;
        return read(projectId, (gitea, repoFullName) -> gitea.findCommits(repoFullName, ref, path != null ? path : "",
                                                                          page.getPageNumber(), page.getPageSize()));
    }

    // Authorization is the lookup scoped to the caller's organization, which finds nothing for a project of another
    private <T> Future<T> read(String projectId, BiFunction<GiteaClient, String, Future<T>> reading) {
        Validate.notBlank(projectId, "projectId must not be blank");
        String organizationId = securityContext.requireParticipant(OrganizationParticipant.class).getOrganizationId();
        return projectRepository.findById(projectId, organizationId).compose(project -> {
            if (project == null) {
                throw new IllegalArgumentException("Project for id " + projectId + " does not exist");
            }
            if (project.getRepoHost() != RepoHostType.GITEA || project.getRepoFullName() == null) {
                throw new IllegalStateException("The repository of project " + projectId + " is not on Kinotic's host");
            }
            GiteaClient gitea = giteaClient.orElseThrow(
                    () -> new IllegalStateException("This server hosts no repositories on Gitea"));
            return reading.apply(gitea, project.getRepoFullName());
        });
    }

}
