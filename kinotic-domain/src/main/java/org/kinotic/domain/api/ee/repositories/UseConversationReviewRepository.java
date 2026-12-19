package org.kinotic.domain.api.ee.repositories;

import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.use.UseConversationReview;
import org.kinotic.domain.api.model.use.UseTurnFlagType;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class UseConversationReviewRepository extends AbstractApplicationScopedRepository<UseConversationReview> {

    public UseConversationReviewRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_use_conversation_review", UseConversationReview.class, crudServiceTemplate);
    }

    /**
     * The reviews of every organization's conversations, the most recently updated first. Each comes with its
     * turns, and without the model calls of those turns.
     *
     * @param organizationId the organization whose conversations to return, or null for every organization's
     * @param flags          the flags of which a conversation must carry at least one; empty for every conversation
     */
    public Future<Page<UseConversationReview>> findAllAcrossOrganizations(String organizationId, List<UseTurnFlagType> flags,
                                                                          Pageable pageable) {
        List<Query> filters = new ArrayList<>();
        if (organizationId != null) {
            filters.add(termFilter("organizationId", organizationId));
        }
        if (!flags.isEmpty()) {
            List<FieldValue> names = flags.stream().map(flag -> FieldValue.of(flag.name())).toList();
            filters.add(Query.of(q -> q.terms(t -> t.field("flags").terms(v -> v.value(names)))));
        }
        return findAll(pageable, b -> {
            if (organizationId != null) {
                b.routing(organizationId);
            }
            if (!filters.isEmpty()) {
                b.query(composeFilter(filters.toArray(Query[]::new)));
            }
            // a turn of a build holds an entry for every answer of the model, which a list does not show
            b.source(s -> s.filter(f -> f.excludes("turns.modelCalls")))
             .sort(s -> s.field(f -> f.field("updated").order(SortOrder.Desc)));
        });
    }
}
