package org.kinotic.domain.api.ee.repositories;

import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.use.UseReviewRead;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

@Component
public class UseReviewReadRepository extends AbstractApplicationScopedRepository<UseReviewRead> {

    public UseReviewReadRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_use_review_read", UseReviewRead.class, crudServiceTemplate);
    }

    /**
     * The times system users opened the organization's conversation, the most recent first.
     */
    public Future<Page<UseReviewRead>> findAllForConversation(String conversationId, String orgId, Pageable pageable) {
        Validate.notBlank(conversationId, "conversationId cannot be blank");
        Query filter = composeOrgFilter(orgId, termFilter("conversationId", conversationId));
        return findAll(pageable, b -> b.routing(orgId).query(filter)
                                       .sort(s -> s.field(f -> f.field("read").order(SortOrder.Desc))));
    }
}
