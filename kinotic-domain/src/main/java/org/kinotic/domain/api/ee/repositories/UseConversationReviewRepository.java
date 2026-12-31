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
import java.util.Date;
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
        if (!flags.isEmpty()) {
            List<FieldValue> names = flags.stream().map(flag -> FieldValue.of(flag.name())).toList();
            filters.add(Query.of(q -> q.terms(t -> t.field("flags").terms(v -> v.value(names)))));
        }
        return findLatestFirst(organizationId, filters, pageable);
    }

    /**
     * The reviews of the conversations that hold a single message of their user, in which the assistant made no
     * commit, the most recently updated first. Each comes as from {@link #findAllAcrossOrganizations}.
     *
     * @param organizationId the organization whose conversations to return, or null for every organization's
     * @param quietSince     the time a conversation's latest turn must have ended before
     */
    public Future<Page<UseConversationReview>> findAbandonedAcrossOrganizations(String organizationId, Date quietSince,
                                                                                Pageable pageable) {
        // a user's second message follows the reply to their first, so its turn has a higher messageIndex
        Query oneMessageAndNoCommit = Query.of(q -> q.bool(b -> b.mustNot(
                Query.of(n -> n.range(r -> r.number(v -> v.field("turns.messageIndex").gt(0d)))),
                Query.of(n -> n.range(r -> r.number(v -> v.field("turns.commits").gt(0d)))))));
        Query quiet = Query.of(q -> q.range(r -> r.date(d -> d.field("updated").lt(quietSince.toInstant().toString()))));
        return findLatestFirst(organizationId, List.of(oneMessageAndNoCommit, quiet), pageable);
    }

    private Future<Page<UseConversationReview>> findLatestFirst(String organizationId, List<Query> conditions, Pageable pageable) {
        List<Query> filters = new ArrayList<>(conditions);
        if (organizationId != null) {
            filters.add(termFilter("organizationId", organizationId));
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
