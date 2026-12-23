package org.kinotic.domain.internal.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.ApplicationScoped;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Repository tier for entities that belong to an application within an organization.
 * Adds {@code applicationId}-scoped query helpers, each with an {@code orgId}-aware overload.
 * {@code orgId} parameters are required; callers without an organization context should use
 * the no-arg form.
 */
public abstract class AbstractApplicationScopedRepository<T extends ApplicationScoped<String>>
        extends AbstractOrganizationScopedRepository<T> {

    public AbstractApplicationScopedRepository(String indexName,
                                               Class<T> type,
                                               CrudServiceTemplate crudServiceTemplate) {
        super(indexName, type, crudServiceTemplate);
    }

    public Future<Long> countForApplication(String applicationId, String orgId) {
        return countForApplication(applicationId, orgId, null);
    }

    /**
     * Counts the application's documents among the given ids; every document when {@code ids} is null, none
     * when it is empty.
     */
    public Future<Long> countForApplication(String applicationId, String orgId, Collection<String> ids) {
        Validate.notBlank(orgId, "orgId cannot be blank");
        return count(b -> b.routing(orgId).query(composeOrgFilter(orgId, applicationIdFilter(applicationId), idsFilter(ids))));
    }

    public Future<Page<T>> findAllForApplication(String applicationId, String orgId, Pageable pageable) {
        return findAllForApplication(applicationId, orgId, null, pageable);
    }

    /**
     * The page of the application's documents among the given ids; every document when {@code ids} is null,
     * none when it is empty.
     */
    public Future<Page<T>> findAllForApplication(String applicationId, String orgId, Collection<String> ids, Pageable pageable) {
        Validate.notBlank(orgId, "orgId cannot be blank");
        return findAll(pageable, b -> b.routing(orgId).query(composeOrgFilter(orgId, applicationIdFilter(applicationId), idsFilter(ids))));
    }

    /**
     * The ids of the applications containing the documents with the given ids in {@code orgId}.
     */
    public Future<Set<String>> findApplicationIdsOf(Collection<String> ids, String orgId) {
        return findAllByIds(ids, orgId).map(found -> found.stream().map(ApplicationScoped::getApplicationId).collect(Collectors.toSet()));
    }

    /**
     * The application of each document with one of the given ids in {@code orgId}, by the document's id.
     */
    public Future<Map<String, String>> findApplicationIdsById(Collection<String> ids, String orgId) {
        return findAllByIds(ids, orgId).map(found -> found.stream().collect(Collectors.toMap(ApplicationScoped::getId, ApplicationScoped::getApplicationId)));
    }

    /**
     * Deletes every entity of application {@code applicationId}, visible to search when the future completes. Fails
     * when one was left, such as one saved while the request ran; the others are deleted all the same.
     */
    public Future<Void> deleteAllForApplication(String applicationId, String orgId) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(indexName, b -> b.routing(orgId).query(composeOrgFilter(orgId, applicationIdFilter(applicationId))));
    }

    protected Query applicationIdFilter(String applicationId) {
        return termFilter("applicationId", applicationId);
    }

    /**
     * Builds a bool query whose {@code filter} clauses are {@code extraFilters} AND the scope: the scope's
     * application when it has one, and the whole of its organization otherwise.
     */
    protected Query composeScopeFilter(ParticipantScope scope, Query... extraFilters) {
        Query ret;
        if (scope.applicationId() != null) {
            ret = composeOrgFilter(scope.organizationId(),
                                   ArrayUtils.add(extraFilters, applicationIdFilter(scope.applicationId())));
        } else {
            ret = composeOrgFilter(scope.organizationId(), extraFilters);
        }
        return ret;
    }
}
