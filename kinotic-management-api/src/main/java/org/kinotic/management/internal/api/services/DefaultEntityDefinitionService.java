package org.kinotic.management.internal.api.services;

import co.elastic.clients.elasticsearch._types.mapping.Property;
import co.elastic.clients.elasticsearch.indices.DataStreamVisibility;
import io.opentelemetry.instrumentation.annotations.SpanAttribute;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import io.vertx.core.Future;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.RelationshipTuple;
import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.authz.api.services.ObjectLockService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.internal.api.services.AbstractProjectScopedService;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.domain.api.config.DomainPersistenceProperties;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.config.EntityDefinitionProperties;
import org.kinotic.management.api.config.ManagementApiProperties;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.EntityDescriptor;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.internal.api.services.security.CallerPermissions;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.core.api.event.EventService;
import org.kinotic.domain.api.cache.CacheEvictionEvent;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.domain.api.cache.CacheEvictionException;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Slf4j
@Component
public class DefaultEntityDefinitionService extends AbstractProjectScopedService<EntityDefinition>
        implements EntityDefinitionService {

    private final EventService eventService;
    private final CrudServiceTemplate crudServiceTemplate;
    private final EntityDefinitionConversionService entityDefinitionConversionService;
    private final EntityDefinitionRepository entityDefinitionRepository;
    private final EntityDefinitionProperties entityDefinitionProperties;
    private final DomainPersistenceProperties domainPersistenceProperties;
    private final RelationshipService relationships;
    private final ObjectLockService locks;
    private final CallerPermissions permissions;
    private final ProjectRepository projects;
    private final ApplicationRepository applications;

    public DefaultEntityDefinitionService(EventService eventService,
                                          CrudServiceTemplate crudServiceTemplate,
                                          EntityDefinitionConversionService entityDefinitionConversionService,
                                          EntityDefinitionRepository entityDefinitionRepository,
                                          ManagementApiProperties managementApiProperties,
                                          DomainPersistenceProperties domainPersistenceProperties,
                                          SecurityContext securityContext,
                                          RelationshipService relationships,
                                          ObjectLockService locks,
                                          CallerPermissions permissions,
                                          ProjectRepository projects,
                                          ApplicationRepository applications) {
        super(entityDefinitionRepository, securityContext);
        this.relationships = relationships;
        this.locks = locks;
        this.permissions = permissions;
        this.eventService = eventService;
        this.crudServiceTemplate = crudServiceTemplate;
        this.entityDefinitionConversionService = entityDefinitionConversionService;
        this.entityDefinitionRepository = entityDefinitionRepository;
        this.entityDefinitionProperties = managementApiProperties.getEntityDefinition();
        this.domainPersistenceProperties = domainPersistenceProperties;
        this.projects = projects;
        this.applications = applications;
    }

    @WithSpan
    @Override
    public Future<EntityDefinition> create(@SpanAttribute("entityDefinition") EntityDefinition entityDefinition) {
        return validateAndCreate(entityDefinition, super::create);
    }

    @WithSpan
    @Override
    public Future<EntityDefinition> createSync(@SpanAttribute("entityDefinition") EntityDefinition entityDefinition) {
        return validateAndCreate(entityDefinition, super::createSync);
    }

    private Future<EntityDefinition> validateAndCreate(EntityDefinition entityDefinition,
                                                       Function<EntityDefinition,
                                                               Future<EntityDefinition>> createOp) {
        try {
            // will throw an exception if invalid
            DomainUtil.validateEntityDefinition(entityDefinition);
            // checked before the lock and the removal below, which name the organization the definition carries
            // and which the write's own organization check comes too late for
            String organizationId = requireOrganizationId();
            if (!organizationId.equals(entityDefinition.getOrganizationId())) {
                throw new AuthorizationException("Cannot create an entity definition of organization '" + entityDefinition.getOrganizationId()
                                                 + "' while authenticated as organization '" + organizationId + "'");
            }

            entityDefinition.setApplicationId(entityDefinition.getApplicationId().trim());
            entityDefinition.setProjectId(entityDefinition.getProjectId().trim());
            entityDefinition.setName(entityDefinition.getName().trim());
            String logicalIndexName = DomainUtil.createEntityDefinitionId(entityDefinition.applicationKey(), entityDefinition.getName());

            if (logicalIndexName.length() > 255) {
                return Future.failedFuture(new IllegalArgumentException(
                        "EntityDefinition Id is too long, 'applicationId.name' must be less than 256 characters"));
            }

            // TODO: how to ensure EntityDefinition application name match the C3Type name
            // Should we just use the EntityDefinition one?

            entityDefinition.setId(logicalIndexName);
            entityDefinition.setCreated(new Date());
            entityDefinition.setUpdated(entityDefinition.getCreated());
            // Store name of the elastic search index for items
            entityDefinition.setItemIndex(DomainUtil.INDEX_PREFIX + logicalIndexName);

            ElasticConversionResult result = entityDefinitionConversionService.convertToElasticMapping(entityDefinition);

            entityDefinition.setDecoratedProperties(result.decoratedProperties());
            entityDefinition.setMultiTenancyType(result.entityDecorator().getMultiTenancyType());
            entityDefinition.setEntityType(result.entityDecorator().getEntityType());
            entityDefinition.setIdFieldName(result.idFieldName());
            entityDefinition.setVersionFieldName(result.versionFieldName());
            entityDefinition.setTenantIdFieldName(result.tenantIdFieldName());
            entityDefinition.setTimeReferenceFieldName(result.timeReferenceFieldName());

        } catch (Exception e) {
            // never throw synchronously from a Future-returning method: it strands callers.
            return Future.failedFuture(e);
        }

        String organizationId = requireOrganizationId();
        // composed so that a blank id fails the returned future instead of throwing
        return Future.succeededFuture()
                .compose(v -> applications.requireById(entityDefinition.getApplicationId(), organizationId))
                .compose(application -> projects.requireNotDeleting(entityDefinition.getProjectId(), organizationId))
                .compose(v -> requireProject(entityDefinition))
                .compose(v -> locks.createExclusively(containment(entityDefinition).object(),
                                                              () -> super.findById(entityDefinition.getId()),
                                                              () -> removed(entityDefinition),
                                                              () -> createOp.apply(entityDefinition).compose(this::contained)))
                .recover(ex -> AlreadyExistsException.isCause(ex)
                        ? Future.failedFuture(new IllegalArgumentException(
                        "EntityDefinition Application+Name must be unique, '" + entityDefinition.getId() + "' already exists."))
                        : Future.failedFuture(ex));
    }

    // Whoever reads a definition reaches the project it names, so its author names a project of the definition's
    // application that the author may edit. One refusal answers a missing project, another application's and one
    // the author may not edit, so it tells the author nothing of a project they cannot reach
    private Future<Void> requireProject(EntityDefinition entityDefinition) {
        String projectId = entityDefinition.getProjectId();
        return projects.findById(projectId, requireOrganizationId())
                       .compose(project -> project != null && project.getApplicationId().equals(entityDefinition.getApplicationId())
                               ? permissions.holds(ProjectService.RESOURCE_TYPE, AuthzConstants.CAN_EDIT, projectId)
                               : Future.succeededFuture(false))
                       .map(editable -> {
                           if (!editable) {
                               throw new IllegalArgumentException("No project of application " + entityDefinition.getApplicationId()
                                                                          + " that the caller may edit has id " + projectId);
                           }
                           return null;
                       });
    }

    // The definition's place in the graph, written once the record is: in the system's store, where the
    // organization's members hold it, and in the application's, where its rows are reached through it. A record
    // whose place could not be written is removed again, with whatever of its place was written, since nothing
    // places it later and nobody could reach it, so the create can be made again
    private Future<EntityDefinition> contained(EntityDefinition entityDefinition) {
        return relationships.ensure(AuthzStoreService.SYSTEM, List.of(containment(entityDefinition)))
                .compose(v -> relationships.ensure(storeOf(entityDefinition), List.of(containment(entityDefinition))))
                .map(entityDefinition)
                .recover(err -> deleted(entityDefinition)
                                     .onFailure(deleteErr -> log.warn("Could not remove entity definition {} after its graph placement failed: {}",
                                                                      entityDefinition.getId(), deleteErr.getMessage()))
                                     .transform(v -> Future.failedFuture(err)));
    }

    // The definition leaves both stores with every grant made on it and on its rows within a tenant, so one created
    // again under its id starts with none. Its rows within a tenant hold the definition's edge once they are granted
    // on, so the ones granted on are read from the store
    private Future<Void> removed(EntityDefinition entityDefinition) {
        String object = containment(entityDefinition).object();
        String store = storeOf(entityDefinition);
        return relationships.removeObject(AuthzStoreService.SYSTEM, object)
                            .compose(v -> relationships.removeObjectsOf(store, object, AuthzConstants.TENANT_DEFINITION_TYPE))
                            .compose(v -> relationships.removeObject(store, object));
    }

    private static String storeOf(EntityDefinition entityDefinition) {
        return AuthzGraphUtil.authzApplicationId(entityDefinition.getOrganizationId(), entityDefinition.getApplicationId());
    }

    static RelationshipTuple containment(EntityDefinition entityDefinition) {
        return AuthzGraphUtil.containment(AuthzGraphUtil.authzApplication(entityDefinition.getOrganizationId(), entityDefinition.getApplicationId()),
                                          AuthzNameUtil.object(EntityDefinitionService.RESOURCE_TYPE, entityDefinition.getId()));
    }

    @WithSpan
    @Override
    public Future<Void> deleteById(@SpanAttribute("entityDefinitionId") String entityDefinitionId) {
        return deleteAndEvict(entityDefinitionId);
    }

    @WithSpan
    @Override
    public Future<Void> deleteByIdSync(@SpanAttribute("entityDefinitionId") String entityDefinitionId) {
        return deleteAndEvict(entityDefinitionId);
    }

    // The definition is read once the lock is held, so the one deleted is the one stored then: a definition
    // created under the id after another caller's delete is deleted only if it too is unpublished
    private Future<Void> deleteAndEvict(String entityDefinitionId) {
        return locks.exclusively(AuthzNameUtil.object(EntityDefinitionService.RESOURCE_TYPE, entityDefinitionId),
                                         () -> super.findById(entityDefinitionId).compose(entityDefinition -> {

                    // one that is already gone is the outcome the delete asks for
                    if (entityDefinition == null) {
                        return Future.succeededFuture();
                    }

                    if (entityDefinition.isPublished()) {
                        return Future
                                .failedFuture(new IllegalStateException("EntityDefinition must be Un-Published before Deleting"));
                    }

                    return deleted(entityDefinition);
                }));
    }

    // Publish creates the storage before it records the definition as published, so a publish that failed in
    // between left storage under a definition that reads as unpublished; the storage goes first. Sync delete, then
    // evict: the deletion must be searchable before the eviction fires, and the eviction must fire last; either way
    // around, a concurrent read could re-cache the old row with no eviction behind it. The delete completes once
    // every node holding the caches has evicted, then the definition leaves the graph. It leaves the graph when the
    // eviction failed too: the record is deleted by then, so no later delete finds the definition to remove it
    private Future<Void> deleted(EntityDefinition entityDefinition) {
        return deleteStorage(entityDefinition)
                .compose(v -> super.deleteByIdSync(entityDefinition.getId()))
                .compose(v -> evict(entityDefinition).transform(evicted -> removed(entityDefinition).compose(w -> evicted.succeeded()
                        ? Future.<Void>succeededFuture()
                        : Future.failedFuture(evicted.cause()))));
    }

    // Read before the engine is asked, so a missing id never leaves a denial in the engine's caches for the
    // record's creation to outlive; the functions the gateway checked on the definition read it with
    // super.findById
    @Override
    public Future<EntityDefinition> findById(String id) {
        return super.findById(id).compose(entityDefinition -> entityDefinition == null
                ? Future.succeededFuture(null)
                : permissions.holds(EntityDefinitionService.RESOURCE_TYPE, AuthzConstants.CAN_READ, id)
                             .map(held -> held ? entityDefinition : null));
    }

    // The definitions the caller may read through any grant that reaches them, null for every definition of the
    // organization
    @Override
    protected Future<List<String>> visibleIds() {
        return permissions.findAccessibleIds(EntityDefinitionService.RESOURCE_TYPE, AuthzConstants.CAN_READ);
    }

    // A caller reading every definition of the application is answered by one check, without a listing
    @Override
    protected Future<List<String>> visibleIdsWithin(String applicationId) {
        return permissions.holdsThroughout(applicationId, EntityDefinitionService.RESOURCE_TYPE, AuthzConstants.CAN_READ)
                          .compose(held -> held ? Future.succeededFuture(null) : visibleIds());
    }

    @WithSpan
    @Override
    public Future<Page<EntityDefinition>> findAllPublishedForApplication(@SpanAttribute("applicationId") String applicationId,
                                                                         Pageable pageable) {
        return entityDefinitionRepository.findAllPublishedForApplication(applicationId, requireOrganizationId(), pageable);
    }

    @WithSpan
    @Override
    public Future<Void> publish(@SpanAttribute("entityDefinitionId") String entityDefinitionId) {
        return super.findById(entityDefinitionId)
                .compose(this::requireNotDeleting)
                .compose(entityDefinition -> {
                    if (entityDefinition == null) {
                        return Future.failedFuture(
                                new IllegalArgumentException("EntityDefinition cannot be found for id: " + entityDefinitionId));
                    }
                    if (entityDefinition.isPublished()) {
                        return Future.failedFuture(
                                new IllegalStateException("EntityDefinition is already published"));
                    }

                    ElasticConversionResult result = entityDefinitionConversionService.convertToElasticMapping(entityDefinition);
                    Map<String, Property> mappings = result.objectProperty().properties();
                    String templateName = entityDefinition.getItemIndex() + "_tpl";
                    boolean allowCustomRouting = entityDefinition.getMultiTenancyType() == MultiTenancyType.SHARED;

                    EntityDescriptor descriptor = entityDefinition.toDescriptor();

                    Future<Void> creationFuture = descriptor.isStream()
                            ? crudServiceTemplate
                              .createIndexTemplate(templateName,
                                                   entityDefinition.getItemIndex() + "*",
                                                   DataStreamVisibility.of(b -> b.allowCustomRouting(allowCustomRouting)),
                                                   entityDefinitionProperties.getNumberOfShards(),
                                                   entityDefinitionProperties.getNumberOfReplicas(),
                                                   mappings)
                              .compose(v -> crudServiceTemplate.createDataStream(entityDefinition.getItemIndex()))
                            : crudServiceTemplate
                              .createIndex(entityDefinition.getItemIndex(),
                                           true,
                                           entityDefinitionProperties.getNumberOfShards(),
                                           entityDefinitionProperties.getNumberOfReplicas(),
                                           mappings);

                    return creationFuture.compose(v -> {
                        entityDefinition.setPublished(true);
                        entityDefinition.setPublishedTimestamp(new Date());
                        entityDefinition.setUpdated(entityDefinition.getPublishedTimestamp());
                        // saveSync so the published state is searchable before the eviction fires; the publish
                        // completes once every node holding the caches has evicted
                        return super.saveSync(entityDefinition)
                                    .compose(this::evict);
                    });
                });
    }

    /**
     * Saves like {@link #save} — the writes behind every save path already wait for search
     * visibility, because the cache loaders read through searches and the eviction events
     * fire only after the write is searchable.
     */
    @WithSpan
    @Override
    public Future<EntityDefinition> saveSync(EntityDefinition entityDefinition) {
        return save(entityDefinition);
    }

    @WithSpan
    @Override
    public Future<EntityDefinition> save(@SpanAttribute("entityDefinition") EntityDefinition entityDefinition) {
        try {
            Validate.notBlank(entityDefinition.getId(), "EntityDefinition Id Invalid");
            DomainUtil.validateEntityDefinition(entityDefinition);
        } catch (IllegalArgumentException e) {
            return Future.failedFuture(e);
        }

        return super.findById(entityDefinition.getId())
                .compose(this::requireNotDeleting)
                .compose(existingEntityDefinition -> {
                    if (existingEntityDefinition == null) {
                        return Future.failedFuture(
                                new IllegalArgumentException("EntityDefinition cannot be found for id: " + entityDefinition.getId()));
                    }

                    entityDefinition.setUpdated(new Date());
                    entityDefinition.setCreated(existingEntityDefinition.getCreated());
                    entityDefinition.setName(existingEntityDefinition.getName());
                    entityDefinition.setApplicationId(existingEntityDefinition.getApplicationId());
                    entityDefinition.setProjectId(existingEntityDefinition.getProjectId());
                    entityDefinition.setItemIndex(existingEntityDefinition.getItemIndex());
                    entityDefinition.setPublished(existingEntityDefinition.isPublished());
                    entityDefinition.setPublishedTimestamp(existingEntityDefinition.getPublishedTimestamp());

                    ElasticConversionResult result = entityDefinitionConversionService.convertToElasticMapping(entityDefinition);
                    Map<String, Property> mappings = result.objectProperty().properties();

                    entityDefinition.setDecoratedProperties(result.decoratedProperties());
                    entityDefinition.setMultiTenancyType(result.entityDecorator().getMultiTenancyType());
                    entityDefinition.setEntityType(result.entityDecorator().getEntityType());
                    entityDefinition.setIdFieldName(result.idFieldName());
                    entityDefinition.setVersionFieldName(result.versionFieldName());
                    entityDefinition.setTenantIdFieldName(result.tenantIdFieldName());
                    entityDefinition.setTimeReferenceFieldName(result.timeReferenceFieldName());

                    EntityDescriptor existingDescriptor = existingEntityDefinition.toDescriptor();
                    EntityDescriptor descriptor = entityDefinition.toDescriptor();

                    if (entityDefinition.isPublished()) {
                        if (!existingDescriptor.isMultiTenantSelectionEnabled()
                                && descriptor.isMultiTenantSelectionEnabled()
                                && !domainPersistenceProperties.getTenantIdFieldName()
                                                               .equals(entityDefinition.getTenantIdFieldName())) {
                            return Future.failedFuture(
                                    new IllegalArgumentException(
                                            "When enabling multi-tenant selection for an existing published EntityDefinition, the tenantId field must be set to: " + domainPersistenceProperties.getTenantIdFieldName()));
                        }

                        if (!existingDescriptor.isStream() && descriptor.isStream()) {
                            return Future.failedFuture(
                                    new IllegalArgumentException(
                                            "Cannot change an existing published EntityDefinition from a non-stream to a stream"));
                        }

                        // FIXME: how to best handle an operation where the mapping completes but the save fails.
                        //        Additionally this could have serious race conditions if multiple clients are updating the same EntityDefinition
                        //        This could probably be solved by verifying the mapping is still valid before saving
                        //        (diff the fields and make sure only fields are added and no types are changed)
                        //        Then this could be moved to save the EntityDefinition first with optimistic locking, and if that succeeds then update the mapping

                        Future<Void> updateFuture;
                        if (descriptor.isStream()) {
                            String templateName = entityDefinition.getItemIndex() + "_tpl";
                            // Update both the template (for future indices) and the data stream's current indices
                            updateFuture = crudServiceTemplate.updateIndexTemplate(templateName, mappings)
                                                              .compose(v -> crudServiceTemplate.updateIndexMapping(
                                                                      entityDefinition.getItemIndex(), mappings));
                        } else {
                            // For regular indices, just update the mappings
                            updateFuture = crudServiceTemplate.updateIndexMapping(entityDefinition.getItemIndex(), mappings);
                        }

                        // saveSync so the new definition is searchable before the eviction
                        // fires — a reload racing the index refresh would re-cache the old
                        // row with no eviction left to clear it. The save completes once every
                        // node holding the caches has evicted.
                        return updateFuture.compose(
                                v -> super.saveSync(entityDefinition)
                                          .compose(entityDefinition1 -> evict(entityDefinition1).map(entityDefinition1)));
                    } else {
                        return super.saveSync(entityDefinition);
                    }
                });
    }

    @WithSpan
    @Override
    public Future<Void> unPublish(@SpanAttribute("entityDefinitionId") String entityDefinitionId) {
        return super.findById(entityDefinitionId)
                .compose(entityDefinition -> {
                    if (entityDefinition == null) {
                        return Future.failedFuture(
                                new IllegalArgumentException("EntityDefinition cannot be found for id: " + entityDefinitionId));
                    }

                    if (!entityDefinition.isPublished()) {
                        return Future.failedFuture(
                                new IllegalStateException("EntityDefinition is not published"));
                    }

                    return deleteStorage(entityDefinition).compose(v -> {
                        entityDefinition.setPublished(false);
                        entityDefinition.setPublishedTimestamp(null);
                        entityDefinition.setUpdated(new Date());
                        // saveSync so the unpublished state is searchable before the eviction fires; the unpublish
                        // completes once every node holding the caches has evicted
                        return super.saveSync(entityDefinition)
                                    .compose(this::evict);
                    });
                });
    }

    // Removes whatever is stored under the definition's index name: a data stream with its template, or an index.
    // Which one is there follows what the definition was when it was published, which a save since can have
    // changed, and Elasticsearch answers a removal aimed at the other kind as it does one of storage that is gone,
    // so each kind is removed and none of the three calls fails on storage that is not there.
    private Future<Void> deleteStorage(EntityDefinition entityDefinition) {
        String itemIndex = entityDefinition.getItemIndex();
        return crudServiceTemplate.deleteDataStream(itemIndex)
                                  .compose(v -> crudServiceTemplate.deleteIndexTemplate(itemIndex + "_tpl"))
                                  .compose(v -> crudServiceTemplate.deleteIndex(itemIndex));
    }

    // Neither an application nor a project being deleted takes new entity definitions or a change to those its
    // delete job has yet to delete; the application's mark is what refuses a definition that names a project the
    // application no longer has. A definition that was not found passes through for its caller to report
    private Future<EntityDefinition> requireNotDeleting(EntityDefinition entityDefinition) {
        Future<EntityDefinition> ret;
        if (entityDefinition == null) {
            ret = Future.succeededFuture();
        } else {
            String organizationId = requireOrganizationId();
            ret = applications.requireNotDeleting(new ApplicationKey(organizationId, entityDefinition.getApplicationId()))
                              .compose(v -> projects.requireNotDeleting(entityDefinition.getProjectId(), organizationId))
                              .map(entityDefinition);
        }
        return ret;
    }

    /**
     * Evicts the caches every node holding them has for the entity definition; the change to it is already written
     * when the eviction fails, and the failure says so.
     */
    private Future<Void> evict(EntityDefinition entityDefinition) {
        CacheEvictionEvent event = CacheEvictionEvent.entityDefinition(entityDefinition.applicationKey(), entityDefinition.getId());
        return eventService.publish(event)
                           .recover(error -> Future.failedFuture(new CacheEvictionException(event, error)));
    }
}
