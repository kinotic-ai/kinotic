package org.kinotic.management.internal.api.services;

import co.elastic.clients.elasticsearch._types.mapping.Property;
import co.elastic.clients.elasticsearch.indices.DataStreamVisibility;
import io.opentelemetry.instrumentation.annotations.SpanAttribute;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import io.vertx.core.Future;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.internal.api.services.AbstractProjectScopedService;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.domain.internal.api.services.EntitySecretService;
import org.kinotic.domain.api.config.DomainPersistenceProperties;
import org.kinotic.management.api.config.EntityDefinitionProperties;
import org.kinotic.management.api.config.ManagementApiProperties;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.EntityDescriptor;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.core.api.event.EventService;
import org.kinotic.domain.api.cache.CacheEvictionEvent;
import org.kinotic.domain.api.cache.CacheEvictionException;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;


@Component
public class DefaultEntityDefinitionService extends AbstractProjectScopedService<EntityDefinition>
        implements EntityDefinitionService {

    private final EventService eventService;
    private final CrudServiceTemplate crudServiceTemplate;
    private final EntityDefinitionConversionService entityDefinitionConversionService;
    private final EntityDefinitionRepository entityDefinitionRepository;
    private final EntitySecretService entitySecretService;
    private final EntityDefinitionProperties entityDefinitionProperties;
    private final DomainPersistenceProperties domainPersistenceProperties;
    private final ProjectRepository projects;
    private final ApplicationRepository applications;

    public DefaultEntityDefinitionService(EventService eventService,
                                          CrudServiceTemplate crudServiceTemplate,
                                          EntityDefinitionConversionService entityDefinitionConversionService,
                                          EntityDefinitionRepository entityDefinitionRepository,
                                          EntitySecretService entitySecretService,
                                          ManagementApiProperties managementApiProperties,
                                          DomainPersistenceProperties domainPersistenceProperties,
                                          ProjectRepository projects,
                                          ApplicationRepository applications,
                                          SecurityContext securityContext) {
        super(entityDefinitionRepository, securityContext);
        this.eventService = eventService;
        this.entitySecretService = entitySecretService;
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

        // The base create uses the ES create op-type, so the uniqueness check is atomic at
        // the shard — a concurrent duplicate fails instead of overwriting.
        return requireScope(entityDefinition)
                .compose(v -> createOp.apply(entityDefinition))
                       .recover(ex -> AlreadyExistsException.isCause(ex)
                               ? Future.failedFuture(new IllegalArgumentException(
                               "EntityDefinition Application+Name must be unique, '" + entityDefinition.getId() + "' already exists."))
                               : Future.failedFuture(ex));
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

    private Future<Void> deleteAndEvict(String entityDefinitionId) {
        return findById(entityDefinitionId)
                .compose(entityDefinition -> {

                    // one that is already gone is the outcome the delete asks for
                    if (entityDefinition == null) {
                        return Future.succeededFuture();
                    }

                    if (entityDefinition.isPublished()) {
                        return Future
                                .failedFuture(new IllegalStateException("EntityDefinition must be Un-Published before Deleting"));
                    }

                    // publish creates the storage before it records the definition as published, so a publish
                    // that failed in between left storage under a definition that reads as unpublished.
                    // Sync delete, then evict: the deletion must be searchable before the
                    // eviction fires, and the eviction must fire last — either way around,
                    // a concurrent read could re-cache the old row with no eviction behind it.
                    // The delete completes once every node holding the caches has evicted.
                    return deleteStorage(entityDefinition)
                            .compose(v -> super.deleteByIdSync(entityDefinitionId))
                            .compose(v -> evict(entityDefinition));
                });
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
        return findById(entityDefinitionId)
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

        return findById(entityDefinition.getId())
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

                        Set<String> addedSecrets = new HashSet<>(descriptor.secretPaths());
                        existingDescriptor.secretPaths().forEach(addedSecrets::remove);
                        if (!descriptor.secretPaths().containsAll(existingDescriptor.secretPaths())) {
                            return Future.failedFuture(
                                    new IllegalArgumentException(
                                            "A published EntityDefinition keeps its Secret fields; un-publish it to change or remove one of: " + existingDescriptor.secretPaths()));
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
                            updateFuture = requireNewFields(entityDefinition.getItemIndex(), addedSecrets)
                                    .compose(v -> crudServiceTemplate.updateIndexMapping(entityDefinition.getItemIndex(), mappings));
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
        return findById(entityDefinitionId)
                .compose(entityDefinition -> {
                    if (entityDefinition == null) {
                        return Future.failedFuture(
                                new IllegalArgumentException("EntityDefinition cannot be found for id: " + entityDefinitionId));
                    }

                    if (!entityDefinition.isPublished()) {
                        return Future.failedFuture(
                                new IllegalStateException("EntityDefinition is not published"));
                    }

                    EntityDescriptor descriptor = entityDefinition.toDescriptor();
                    // the documents are all that names their secrets, so the two are deleted together before the index is
                    Future<Void> secretsDeleted = descriptor.isHoldingSecrets()
                            ? entitySecretService.deleteDocuments(descriptor, query -> { })
                            : Future.succeededFuture();

                    return secretsDeleted.compose(v -> deleteStorage(entityDefinition)).compose(v -> {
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

    // A field that becomes a secret is new to the index. The index maps every field the entity ever had, and the
    // documents keep the values of one its schema has dropped, which would be secrets stored and read as they are
    private Future<Void> requireNewFields(String itemIndex, Set<String> addedSecrets) {
        return addedSecrets.isEmpty()
                ? Future.succeededFuture()
                : crudServiceTemplate.findIndexMapping(itemIndex).map(mapping -> {
                    for (String path : addedSecrets) {
                        Validate.isTrue(!isMapped(mapping, path),
                                        "%s already holds values, so it cannot become a Secret while the EntityDefinition is "
                                                + "published; add the Secret as a new field, or un-publish it", path);
                    }
                    return null;
                });
    }

    private static boolean isMapped(Map<String, Property> mapping, String path) {
        String field = StringUtils.substringBefore(path, ".");
        Property property = mapping.get(field);
        boolean ret;
        if (property == null) {
            ret = false;
        } else if (path.equals(field)) {
            ret = true;
        } else {
            String within = StringUtils.substringAfter(path, ".");
            ret = switch (property._kind()) {
                case Object -> isMapped(property.object().properties(), within);
                case Nested -> isMapped(property.nested().properties(), within);
                // a flattened object does not say which fields its documents hold
                default -> true;
            };
        }
        return ret;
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

    // A new definition names an application of the caller's organization and one of that application's projects
    private Future<Void> requireScope(EntityDefinition entityDefinition) {
        String organizationId = requireOrganizationId();
        // composed so that a blank id fails the returned future instead of throwing
        return Future.succeededFuture()
                     .compose(v -> applications.requireById(entityDefinition.getApplicationId(), organizationId))
                           .compose(application -> projects.requireOfApplication(entityDefinition.getProjectId(),
                                                                                entityDefinition.getApplicationId(),
                                                                                organizationId));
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
