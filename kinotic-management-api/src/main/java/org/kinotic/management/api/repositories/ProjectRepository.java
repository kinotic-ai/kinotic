package org.kinotic.management.api.repositories;

import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.management.api.model.Project;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ProjectRepository extends AbstractApplicationScopedRepository<Project> {

    public ProjectRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_project", Project.class, crudServiceTemplate);
    }

    /**
     * Marks the project as being deleted, so {@link #requireNotDeleting} refuses it. The mark is visible to search
     * when the future completes, which fails when the project does not exist.
     */
    public Future<Void> markDeleting(String projectId, String orgId) {
        Validate.notBlank(orgId, "orgId cannot be blank");
        return crudServiceTemplate.partialUpdateSync(indexName,
                                                     composeDocumentId(projectId, orgId),
                                                     Map.of("deleting", true),
                                                     false,
                                                     b -> b.routing(orgId));
    }

    /**
     * The guard for writes made for a project: fails with an {@link IllegalStateException} when the project is
     * being deleted, and completes for one that is not or that the organization does not have.
     */
    public Future<Void> requireNotDeleting(String projectId, String orgId) {
        return findById(projectId, orgId).map(project -> {
            Validate.validState(project == null || !project.isDeleting(), "Project %s is being deleted", projectId);
            return null;
        });
    }

    /**
     * The guard for writes that name both an application and one of its projects: fails with an
     * {@link IllegalArgumentException} when application {@code applicationId} of the organization has no project
     * {@code projectId}, and with an {@link IllegalStateException} when the project is being deleted.
     */
    public Future<Void> requireOfApplication(String projectId, String applicationId, String orgId) {
        Validate.notBlank(projectId, "projectId cannot be blank");
        return findById(projectId, orgId).map(project -> {
            // one refusal for a missing project and another application's, so it names no project the caller cannot reach
            Validate.isTrue(project != null && project.getApplicationId().equals(applicationId),
                            "No project of application %s has id %s", applicationId, projectId);
            Validate.validState(!project.isDeleting(), "Project %s is being deleted", projectId);
            return null;
        });
    }

    public Future<List<Project>> findByRepoFullName(String repoFullName) {
        return findAll(Pageable.ofSize(50),
                       b -> b.query(termFilter("repoFullName", repoFullName)))
                .map(Page::getContent);
    }

    public Future<List<Project>> findByRepoFullName(String repoFullName, String orgId) {
        Validate.notBlank(orgId, "orgId cannot be blank");
        return findAll(Pageable.ofSize(50),
                       b -> b.routing(orgId).query(composeOrgFilter(orgId, termFilter("repoFullName", repoFullName))))
                .map(Page::getContent);
    }
}
