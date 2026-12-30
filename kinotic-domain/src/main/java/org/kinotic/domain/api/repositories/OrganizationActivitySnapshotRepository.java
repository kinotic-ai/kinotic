package org.kinotic.domain.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.domain.api.model.OrganizationActivitySnapshot;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * The {@link OrganizationActivitySnapshot} of each organization for each day the rollup ran, an append-only data
 * stream that keeps about the last two years.
 */
@Component
@RequiredArgsConstructor
public class OrganizationActivitySnapshotRepository {

    public static final String DATA_STREAM = "kinotic_organization_activity_snapshot";

    private final CrudServiceTemplate crudServiceTemplate;

    /**
     * Appends the snapshot under its id. A snapshot recorded under the id already is left as it is, so the first
     * rollup of a day is the one kept.
     *
     * @param snapshot the snapshot to append
     * @return a future that completes once the snapshot is accepted, or found recorded already
     */
    public Future<Void> record(OrganizationActivitySnapshot snapshot) {
        Validate.notNull(snapshot, "snapshot cannot be null");
        Validate.notBlank(snapshot.getId(), "snapshot id cannot be blank");
        return crudServiceTemplate.create(DATA_STREAM, snapshot.getId(), snapshot)
                                  .<Void>mapEmpty()
                                  .recover(error -> error instanceof AlreadyExistsException
                                          ? Future.succeededFuture()
                                          : Future.failedFuture(error));
    }

    /**
     * Returns the snapshots of days at or after {@code since}, of the organization or of every organization.
     *
     * @param organizationId the organization whose snapshots to return, or null for every organization's
     * @param since          the earliest day to return
     * @param pageable       the page to return
     */
    public Future<Page<OrganizationActivitySnapshot>> findSince(String organizationId, Date since, Pageable pageable) {
        Validate.notNull(since, "since cannot be null");
        Validate.notNull(pageable, "pageable cannot be null");
        String from = since.toInstant().toString();
        List<Query> filters = new ArrayList<>();
        filters.add(Query.of(q -> q.range(r -> r.date(d -> d.field("@timestamp").gte(from)))));
        if (organizationId != null) {
            filters.add(crudServiceTemplate.termFilter("organizationId", organizationId));
        }
        return crudServiceTemplate.search(DATA_STREAM, pageable, OrganizationActivitySnapshot.class,
                                          b -> b.query(q -> q.bool(bq -> bq.filter(filters))));
    }

    /**
     * Deletes every snapshot of the organization, visible to search when the future completes.
     */
    public Future<Void> deleteAllForOrganization(String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(DATA_STREAM, b -> b.query(crudServiceTemplate.termFilter("organizationId", organizationId)));
    }

}
