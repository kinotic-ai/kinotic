package org.kinotic.domain.api.ee.repositories;

import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class UseConversationRepository extends AbstractApplicationScopedRepository<UseConversation> {

    public UseConversationRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_use_conversation", UseConversation.class, crudServiceTemplate);
    }

    /** The number of conversations in organization {@code organizationId}'s applications updated at or after {@code since}. */
    public Future<Long> countUpdatedSince(String organizationId, Date since) {
        Validate.notNull(since, "since cannot be null");
        String from = since.toInstant().toString();
        return count(b -> b.routing(organizationId)
                           .query(composeOrgFilter(organizationId,
                                                   Query.of(q -> q.range(r -> r.date(d -> d.field("updated").gte(from)))))));
    }

    /** The conversations {@code ownerId} started in the application, the most recently updated first. */
    public Future<Page<UseConversation>> findAllForOwner(ApplicationKey application, String ownerId, Pageable pageable) {
        Validate.notBlank(ownerId, "ownerId cannot be blank");
        return findAll(pageable, b -> b.routing(application.organizationId())
                                       .query(composeOrgFilter(application.organizationId(),
                                                               applicationIdFilter(application.applicationId()),
                                                               termFilter("ownerId", ownerId)))
                                       .sort(s -> s.field(f -> f.field("updated").order(SortOrder.Desc))));
    }
}
