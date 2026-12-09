package org.kinotic.domain.internal.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.OrganizationScoped;
import org.kinotic.domain.api.model.security.AccessOwner;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;

/**
 * Repository tier for what an organization keeps for its own access control and for that of each of its
 * applications: a document with no {@code applicationId} is the organization's own, and one with it that
 * application's.
 */
public abstract class AbstractAccessOwnedRepository<T extends OrganizationScoped<String>> extends AbstractOrganizationScopedRepository<T> {

    private static final String APPLICATION_ID_FIELD = "applicationId";

    protected AbstractAccessOwnedRepository(String indexName, Class<T> type, CrudServiceTemplate crudServiceTemplate) {
        super(indexName, type, crudServiceTemplate);
    }

    /**
     * The page of what an owner holds: an organization's own, which are those of none of its applications, or an
     * application's.
     */
    public Future<Page<T>> findAllOf(AccessOwner owner, Pageable pageable) {
        Validate.notNull(owner, "owner cannot be null");
        String orgId = owner.organizationId();
        Validate.notBlank(orgId, "orgId cannot be blank");
        Query ofOwner = owner.applicationId() == null
                ? Query.of(q -> q.bool(b -> b.mustNot(m -> m.exists(e -> e.field(APPLICATION_ID_FIELD)))))
                : termFilter(APPLICATION_ID_FIELD, owner.applicationId());
        return findAll(pageable, b -> b.routing(orgId).query(composeOrgFilter(orgId, ofOwner)));
    }

    /**
     * Deletes everything application {@code applicationId} in organization {@code orgId} holds, waiting for the
     * deletions to be visible in search results.
     */
    public Future<Void> deleteAllForApplication(String applicationId, String orgId) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return crudServiceTemplate.deleteByQuery(indexName, b -> b.routing(orgId)
                                                                  .refresh(true)
                                                                  .query(composeOrgFilter(orgId, termFilter(APPLICATION_ID_FIELD, applicationId))))
                                  .mapEmpty();
    }
}
