package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.ProjectRepoToken;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.services.ProjectRepoTokenProvider;
import org.kinotic.management.api.services.github.ProjectRepoCredentialService;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Issues the credentials of projects' repositories through the {@link ProjectRepoTokenIssuer} of the host each
 * project's repository is on.
 */
@Component
public class DefaultProjectRepoCredentialService implements ProjectRepoTokenProvider, ProjectRepoCredentialService {

    private final ProjectRepository projectRepository;
    private final SecurityContext securityContext;
    private final Map<RepoHostType, ProjectRepoTokenIssuer> issuers = new EnumMap<>(RepoHostType.class);

    public DefaultProjectRepoCredentialService(ProjectRepository projectRepository,
                                               SecurityContext securityContext,
                                               List<ProjectRepoTokenIssuer> issuers) {
        this.projectRepository = projectRepository;
        this.securityContext = securityContext;
        issuers.forEach(issuer -> this.issuers.put(issuer.repoHost(), issuer));
    }

    @Override
    public Future<ProjectRepoToken> issueRepoToken(String organizationId, String projectId) {
        return issue(organizationId, projectId, ProjectRepoTokenIssuer::issueReadToken);
    }

    @Override
    public Future<ProjectRepoToken> issueWriteToken(String projectId) {
        Validate.notBlank(projectId, "projectId is required");
        OrganizationParticipant participant = securityContext.requireParticipant(OrganizationParticipant.class);
        return issue(participant.getOrganizationId(), projectId, ProjectRepoTokenIssuer::issueWriteToken);
    }

    // Callers pass the organization they act for, issueWriteToken its caller's, so authorization is the org-scoped
    // project lookup, which finds nothing for a project of another organization
    private Future<ProjectRepoToken> issue(String organizationId,
                                           String projectId,
                                           BiFunction<ProjectRepoTokenIssuer, Project, Future<ProjectRepoToken>> issuance) {
        return projectRepository.findById(projectId, organizationId).compose(project -> {
            if (project == null || project.getRepoFullName() == null) {
                throw new IllegalStateException("Project " + projectId + " of organization " + organizationId
                                                + " has no repository provisioned");
            }
            // the delete job removes a Gitea repository's access accounts, which an issuance after it would create again
            if (project.isDeleting()) {
                throw new IllegalStateException("Project " + projectId + " is being deleted");
            }
            ProjectRepoTokenIssuer issuer = issuers.get(project.getRepoHost());
            if (issuer == null) {
                throw new IllegalStateException("Project " + projectId + " is hosted on " + project.getRepoHost()
                                                + ", which this server is not configured for");
            }
            return issuance.apply(issuer, project);
        });
    }

}
