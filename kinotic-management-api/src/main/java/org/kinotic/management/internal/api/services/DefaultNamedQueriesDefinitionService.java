package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.internal.api.services.AbstractProjectScopedService;
import org.kinotic.domain.api.model.persistence.NamedQueriesDefinition;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.services.NamedQueriesDefinitionService;
import org.kinotic.domain.api.repositories.NamedQueriesDefinitionRepository;
import org.kinotic.core.api.event.EventService;
import org.kinotic.domain.api.cache.CacheEvictionEvent;
import org.kinotic.domain.api.cache.CacheEvictionException;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;

/**
 * Created by Navíd Mitchell 🤪 on 4/23/24.
 */
@Slf4j
@Component
public class DefaultNamedQueriesDefinitionService extends AbstractProjectScopedService<NamedQueriesDefinition> implements NamedQueriesDefinitionService {

    private final NamedQueriesDefinitionRepository namedQueriesRepository;
    private final EventService eventService;
    private final ProjectRepository projects;
    private final ApplicationRepository applications;

    public DefaultNamedQueriesDefinitionService(NamedQueriesDefinitionRepository repository,
                                                EventService eventService,
                                                ProjectRepository projects,
                                                ApplicationRepository applications,
                                                SecurityContext securityContext) {
        super(repository, securityContext);
        this.namedQueriesRepository = repository;
        this.eventService = eventService;
        this.projects = projects;
        this.applications = applications;
    }


    @Override
    public Future<NamedQueriesDefinition> findByApplicationAndEntityDefinition(String applicationId, String entityDefinitionName) {
        return namedQueriesRepository.findByApplicationAndEntityDefinition(applicationId, entityDefinitionName, requireOrganizationId());
    }

    // The gateway checks a write on the entity definition its id names, so the id must be the one of the definition
    // the queries are written for
    @Override
    protected Future<Void> beforeSave(NamedQueriesDefinition definition) {
        Future<Void> ret;
        try {
            Validate.notBlank(definition.getApplicationId(), "NamedQueriesDefinition applicationId cannot be blank");
            Validate.notBlank(definition.getEntityDefinitionName(), "NamedQueriesDefinition entityDefinitionName cannot be blank");
            String id = DomainUtil.createEntityDefinitionId(definition.applicationKey(), definition.getEntityDefinitionName());
            if (definition.getId() == null) {
                definition.setId(id);
            }
            Validate.isTrue(id.equals(definition.getId()),
                            "NamedQueriesDefinition id '%s' must be the id of its entity definition, '%s'", definition.getId(), id);
            ret = Future.succeededFuture();
        } catch (IllegalArgumentException | NullPointerException e) {
            ret = Future.failedFuture(e);
        }
        return ret;
    }

    // Every mutation below uses the Refresh.WaitFor write/delete variant and evicts after
    // it completes. The cache loader reads through a search, so the mutation must be
    // searchable before the eviction fires — otherwise a reload between the eviction and
    // the index refresh re-caches the old row with no eviction left to clear it. The
    // mutation completes once every node holding the caches has evicted.

    @Override
    public Future<NamedQueriesDefinition> save(NamedQueriesDefinition definition) {
        // TODO: preprocess queries to correct index name and add Metadata about query type to be used by other parts of the system
        //       The Query type information will speed up other areas the need this as well
        return saveSync(definition);
    }

    @Override
    public Future<NamedQueriesDefinition> saveSync(NamedQueriesDefinition definition) {
        return requireScope(definition)
                .compose(v -> requireStoredNotDeleting(definition.getId()))
                .compose(v -> super.saveSync(definition))
                .compose(this::evictModified);
    }

    // A save names the application and project it is made for, which need not be the ones the definition it replaces is kept for
    private Future<Void> requireStoredNotDeleting(String id) {
        return id == null
                ? Future.succeededFuture()
                : findById(id).compose(stored -> stored == null ? Future.succeededFuture() : requireNotDeleting(stored));
    }

    @Override
    public Future<NamedQueriesDefinition> create(NamedQueriesDefinition definition) {
        return createSync(definition);
    }

    @Override
    public Future<NamedQueriesDefinition> createSync(NamedQueriesDefinition definition) {
        return requireScope(definition).compose(v -> super.createSync(definition)).compose(this::evictModified);
    }

    // A definition names an application of the caller's organization and, when it names a project, one of that
    // application's projects
    private Future<Void> requireScope(NamedQueriesDefinition definition) {
        String organizationId = requireOrganizationId();
        // composed so that a blank id fails the returned future instead of throwing
        return Future.succeededFuture()
                     .compose(v -> applications.requireById(definition.getApplicationId(), organizationId))
                           .compose(application -> definition.getProjectId() == null
                                   ? Future.succeededFuture()
                                   : projects.requireOfApplication(definition.getProjectId(),
                                                                   definition.getApplicationId(),
                                                                   organizationId));
    }

    // Neither an application nor a project being deleted takes named queries; the application's mark is what
    // refuses a definition kept for no project
    private Future<Void> requireNotDeleting(NamedQueriesDefinition definition) {
        String organizationId = requireOrganizationId();
        // composed, so a definition that names no application fails the returned future
        return Future.succeededFuture()
                     .compose(v -> applications.requireNotDeleting(new ApplicationKey(organizationId, definition.getApplicationId())))
                     .compose(v -> definition.getProjectId() == null
                             ? Future.succeededFuture()
                             : projects.requireNotDeleting(definition.getProjectId(), organizationId));
    }

    /** Evicts cached queries after a successful write; shared by every save/create path. */
    private Future<NamedQueriesDefinition> evictModified(NamedQueriesDefinition definition) {
        return evict(definition).map(definition);
    }

    /**
     * Evicts the queries every node holding the caches compiled from the definition; the change to it is already
     * written when the eviction fails, and the failure says so.
     */
    private Future<Void> evict(NamedQueriesDefinition definition) {
        CacheEvictionEvent event = CacheEvictionEvent.namedQuery(definition.applicationKey(), definition.getId());
        return eventService.publish(event)
                           .recover(error -> Future.failedFuture(new CacheEvictionException(event, error)));
    }

    @Override
    public Future<Void> deleteById(String id) {
        return deleteAndEvict(id);
    }

    @Override
    public Future<Void> deleteByIdSync(String id) {
        return deleteAndEvict(id);
    }

    private Future<Void> deleteAndEvict(String id) {
        return findById(id)
                .compose(namedQuery -> {
                    // one that is already gone is the outcome the delete asks for
                    return namedQuery == null
                            ? Future.succeededFuture()
                            : super.deleteByIdSync(id).compose(v -> evict(namedQuery));
                });
    }

}
