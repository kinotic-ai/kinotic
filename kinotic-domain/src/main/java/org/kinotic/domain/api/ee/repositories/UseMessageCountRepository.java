package org.kinotic.domain.api.ee.repositories;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.use.UseMessageCount;
import org.kinotic.domain.internal.api.repositories.AbstractOrganizationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;

@Component
public class UseMessageCountRepository extends AbstractOrganizationScopedRepository<UseMessageCount> {

    // starts the count over on a later day, and leaves a count that has reached the limit as it is; a message of
    // an earlier day that arrives after the count started over is counted on the day the count holds, and ISO
    // dates compare in the order of their days
    private static final String COUNT_MESSAGE_SCRIPT = """
            if (ctx._source.day == null || params.day.compareTo(ctx._source.day) > 0) {
                ctx._source.day = params.day;
                ctx._source.messages = 1;
            } else if (ctx._source.messages >= params.limit) {
                ctx.op = 'noop';
            } else {
                ctx._source.messages += 1;
            }
            """;

    public UseMessageCountRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_use_message_count", UseMessageCount.class, crudServiceTemplate);
    }

    /**
     * Counts one more message on the count {@code ownerId} of the organization on {@code day}, unless the count
     * has already reached {@code limit} on that day. Messages counted at the same moment are each counted once.
     *
     * @param ownerId the id of the member whose count it is, or of the organization for the count its
     *                applications' users share
     * @return true when the message was counted, and false when the count had reached the limit
     */
    public Future<Boolean> countMessage(String orgId, String ownerId, LocalDate day, int limit) {
        Validate.notBlank(ownerId, "ownerId cannot be blank");
        Map<String, Object> first = Map.of("id", ownerId, "organizationId", orgId);
        return crudServiceTemplate.scriptedUpdate(indexName, composeDocumentId(ownerId, orgId), COUNT_MESSAGE_SCRIPT,
                                                  Map.of("day", day.toString(), "limit", limit),
                                                  u -> u.routing(orgId).upsert(first).scriptedUpsert(true));
    }
}
