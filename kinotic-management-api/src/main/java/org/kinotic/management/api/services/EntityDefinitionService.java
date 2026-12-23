
package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.services.ProjectScopedCrudService;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.idl.api.annotations.AuthzCheck;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.annotations.AuthzUnchecked;
import org.kinotic.idl.api.utils.AuthzConstants;

/**
 * Public service for managing {@link EntityDefinition} lifecycle: creation, publication,
 * un-publication, and deletion. Extends {@link ProjectScopedCrudService} so application-
 * and project-scoped queries are inherited with automatic organization enforcement.
 */
@Publish
@AuthzResource(resourceType = EntityDefinitionService.RESOURCE_TYPE, parent = AuthzConstants.APPLICATION_TYPE)
public interface EntityDefinitionService extends ProjectScopedCrudService<EntityDefinition, String> {

    /** The resource type an entity definition is in the system's authorization model. */
    String RESOURCE_TYPE = AuthzConstants.ENTITY_DEFINITION_TYPE;

    /**
     * Returns the entity definition with the given id when the caller may read it.
     *
     * @param id the definition's id
     * @return a {@link Future} emitting the definition, or null when none has the id or the caller may not read it
     */
    @Override
    @AuthzUnchecked
    Future<EntityDefinition> findById(String id);

    /**
     * Counts the entity definitions of the caller's organization that the caller may read.
     *
     * @return a {@link Future} emitting the count
     */
    @Override
    @AuthzUnchecked
    Future<Long> count();

    /**
     * Returns the entity definitions of the caller's organization that the caller may read.
     *
     * @param pageable the paging parameters
     * @return a {@link Future} emitting a page of definitions
     */
    @Override
    @AuthzUnchecked
    Future<Page<EntityDefinition>> findAll(Pageable pageable);

    /**
     * Searches the entity definitions of the caller's organization that the caller may read.
     *
     * @param searchText the text to match definitions against
     * @param pageable   the paging parameters
     * @return a {@link Future} emitting a page of matching definitions
     */
    @Override
    @AuthzUnchecked
    Future<Page<EntityDefinition>> search(String searchText, Pageable pageable);

    /**
     * Counts the entity definitions of the given application that the caller may read.
     *
     * @param applicationId the application to count definitions for
     * @return a {@link Future} emitting the count
     */
    @Override
    @AuthzUnchecked
    Future<Long> countForApplication(String applicationId);

    /**
     * Returns the entity definitions of the given application that the caller may read.
     *
     * @param applicationId the application to find definitions for
     * @param pageable      the paging parameters
     * @return a {@link Future} emitting a page of definitions
     */
    @Override
    @AuthzUnchecked
    Future<Page<EntityDefinition>> findAllForApplication(String applicationId, Pageable pageable);

    /**
     * Counts the entity definitions of the given project that the caller may read.
     *
     * @param projectId the project to count definitions for
     * @return a {@link Future} emitting the count
     */
    @Override
    @AuthzUnchecked
    Future<Long> countForProject(String projectId);

    /**
     * Returns the entity definitions of the given project that the caller may read.
     *
     * @param projectId the project to find definitions for
     * @param pageable  the paging parameters
     * @return a {@link Future} emitting a page of definitions
     */
    @Override
    @AuthzUnchecked
    Future<Page<EntityDefinition>> findAllForProject(String projectId, Pageable pageable);

    /**
     * Creates a new {@link EntityDefinition}. Validates the definition, derives the logical
     * index name, and persists it. The definition is not usable for data operations until
     * {@link #publish(String)} is called.
     * <p>
     * The definition names a project of its application that the caller may edit; a definition naming any other
     * project is refused with an {@link IllegalArgumentException}.
     *
     * @param entityDefinition the definition to create
     * @return a {@link Future} emitting the saved definition with system-managed
     *         fields populated (id, created, itemIndex, etc.)
     */
    Future<EntityDefinition> create(EntityDefinition entityDefinition);

    /**
     * Finds all published {@link EntityDefinition}s for the given application.
     *
     * @param applicationId the application to find definitions for
     * @param pageable      the paging parameters
     * @return a {@link Future} emitting a page of published definitions
     */
    Future<Page<EntityDefinition>> findAllPublishedForApplication(String applicationId, Pageable pageable);

    /**
     * Publishes the {@link EntityDefinition} with the given id, making it available for
     * data read and write operations.
     *
     * @param entityDefinitionId the id of the definition to publish
     * @return a {@link Future} that completes when the definition has been published
     */
    @AuthzCheck(permission = AuthzConstants.CAN_EDIT)
    Future<Void> publish(String entityDefinitionId);

    /**
     * Forces an immediate Elasticsearch index refresh so recent writes to the entity
     * definition index are searchable. Reserved for test and batch-load scenarios.
     *
     * @return a {@link Future} that completes when the refresh is done
     */
    Future<Void> syncIndex();

    /**
     * Un-publishes the {@link EntityDefinition} with the given id, removing the
     * underlying data index and making the definition unavailable for data operations.
     *
     * @param entityDefinitionId the id of the definition to un-publish
     * @return a {@link Future} that completes when the definition has been un-published
     */
    @AuthzCheck(permission = AuthzConstants.CAN_DELETE)
    Future<Void> unPublish(String entityDefinitionId);

    /**
     * Saves the given {@link EntityDefinition} with {@code refresh=wait_for} semantics,
     * guaranteeing the write is searchable before the future completes.
     *
     * @param entity the definition to save
     * @return a {@link Future} emitting the saved definition
     */
    Future<EntityDefinition> saveSync(EntityDefinition entity);

}
