package org.kinotic.system.internal.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.system.api.model.OrganizationActivity;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * Stores the latest {@link OrganizationActivity} of each organization, keyed by the organization's id.
 */
@Component
public class OrganizationActivityRepository extends AbstractRepository<OrganizationActivity> {

    public OrganizationActivityRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_organization_activity", OrganizationActivity.class, crudServiceTemplate);
    }

    /**
     * Returns the activity of the organizations that signed up at or after the given time and match the given text.
     *
     * @param searchText    the text to match, or null or empty to match every organization
     * @param signedUpSince the earliest sign-up to include, or null to include every organization
     * @param pageable      the page to return
     */
    public Future<Page<OrganizationActivity>> search(String searchText, Date signedUpSince, Pageable pageable) {
        Query text = searchText != null && !searchText.isEmpty()
                ? Query.of(q -> q.queryString(qs -> qs.query(searchText).analyzeWildcard(true)))
                : null;
        Query signedUp = signedUpSince != null
                ? Query.of(q -> q.range(r -> r.date(d -> d.field("created").gte(signedUpSince.toInstant().toString()))))
                : null;
        return findAll(pageable, b -> b.query(composeFilter(text, signedUp)));
    }

}
