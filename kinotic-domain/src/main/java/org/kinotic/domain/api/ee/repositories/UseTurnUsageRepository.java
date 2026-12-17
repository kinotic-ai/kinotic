package org.kinotic.domain.api.ee.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.use.UseTurnUsage;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class UseTurnUsageRepository extends AbstractApplicationScopedRepository<UseTurnUsage> {

    public UseTurnUsageRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_use_turn_usage", UseTurnUsage.class, crudServiceTemplate);
    }

    /**
     * @return how many turns {@code ownerId} started in the organization at or after {@code since}, in every
     * application and in the organization's own conversations
     */
    public Future<Long> countForOwnerSince(String orgId, String ownerId, Instant since) {
        Validate.notBlank(ownerId, "ownerId cannot be blank");
        Query startedSince = Query.of(q -> q.range(r -> r.date(d -> d.field("started").gte(since.toString()))));
        return count(b -> b.routing(orgId).query(composeOrgFilter(orgId, termFilter("ownerId", ownerId), startedSince)));
    }
}
