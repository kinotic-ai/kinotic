package org.kinotic.domain.api.ee.repositories;

import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

@Component
public class UseConversationRepository extends AbstractApplicationScopedRepository<UseConversation> {

    public UseConversationRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_use_conversation", UseConversation.class, crudServiceTemplate);
    }

    /**
     * The conversations {@code ownerId} started in the scope, the most recently updated first: those of the
     * application for an application's scope, and every one of the organization's otherwise.
     */
    public Future<Page<UseConversation>> findAllForOwner(ParticipantScope scope, String ownerId, Pageable pageable) {
        Validate.notBlank(ownerId, "ownerId cannot be blank");
        Query owner = termFilter("ownerId", ownerId);
        Query filter = scope.applicationId() != null
                ? composeOrgFilter(scope.organizationId(), applicationIdFilter(scope.applicationId()), owner)
                : composeOrgFilter(scope.organizationId(), owner);
        return findAll(pageable, b -> b.routing(scope.organizationId())
                                       .query(filter)
                                       .sort(s -> s.field(f -> f.field("updated").order(SortOrder.Desc))));
    }
}
