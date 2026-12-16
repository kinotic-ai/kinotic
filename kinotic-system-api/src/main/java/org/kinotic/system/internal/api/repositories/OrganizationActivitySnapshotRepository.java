package org.kinotic.system.internal.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.system.api.model.OrganizationActivitySnapshot;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * Stores the {@link OrganizationActivitySnapshot} of each organization for each day the rollup ran.
 */
@Component
public class OrganizationActivitySnapshotRepository extends AbstractRepository<OrganizationActivitySnapshot> {

    public OrganizationActivitySnapshotRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_organization_activity_snapshot", OrganizationActivitySnapshot.class, crudServiceTemplate);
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
        String from = since.toInstant().toString();
        return findAll(pageable, b -> b.query(composeFilter(organizationId != null ? termFilter("organizationId", organizationId) : null,
                                                            Query.of(q -> q.range(r -> r.date(d -> d.field("day").gte(from)))))));
    }

}
