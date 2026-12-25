package org.kinotic.system.internal.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.system.api.model.ActivityFunnelStepType;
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
     * Returns the activity of the organizations that signed up at or after the given time, reached the given step and
     * match the given text.
     *
     * @param searchText    the text to match, or null or empty to match every organization
     * @param signedUpSince the earliest sign-up to include, or null to include every organization
     * @param reached       the step an organization must have reached, or null to include every organization
     * @param pageable      the page to return
     */
    public Future<Page<OrganizationActivity>> search(String searchText, Date signedUpSince, ActivityFunnelStepType reached,
                                                     Pageable pageable) {
        Query text = searchText != null && !searchText.isEmpty()
                ? Query.of(q -> q.queryString(qs -> qs.query(searchText).analyzeWildcard(true)))
                : null;
        Query signedUp = signedUpSince != null
                ? Query.of(q -> q.range(r -> r.date(d -> d.field("created").gte(signedUpSince.toInstant().toString()))))
                : null;
        Query step = reached != null ? reachedFilter(reached) : null;
        return findAll(pageable, b -> b.query(composeFilter(text, signedUp, step)));
    }

    private Query reachedFilter(ActivityFunnelStepType step) {
        return switch (step) {
            case WITH_APPLICATION -> atLeastOne("applicationCount");
            case WITH_PROJECT -> atLeastOne("projectCount");
            case BUILT_WITH_KIN -> existsFilter("firstBuiltWithKin");
            case RETURNED_TO_BUILD -> atLeastOne("returningBuilderCount");
            case LLM_CONNECTED -> atLeastOne("llmConnectionCount");
            case ACTIVE_LAST_7_DAYS -> termFilter("active", true);
        };
    }

    private static Query atLeastOne(String field) {
        return Query.of(q -> q.range(r -> r.number(n -> n.field(field).gte(1.0))));
    }

}
