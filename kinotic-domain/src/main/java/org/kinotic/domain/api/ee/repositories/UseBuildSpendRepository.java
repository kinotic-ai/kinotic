package org.kinotic.domain.api.ee.repositories;

import io.vertx.core.Future;
import org.kinotic.domain.api.model.use.UseBuildSpend;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.internal.api.repositories.AbstractOrganizationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class UseBuildSpendRepository extends AbstractOrganizationScopedRepository<UseBuildSpend> {

    // starts the spend over in a later week; a cost of an earlier week that arrives after the spend started over is
    // added to the week the spend holds, and ISO weeks compare in their order
    private static final String ADD_SPEND_SCRIPT = """
            if (ctx._source.week == null || params.week.compareTo(ctx._source.week) > 0) {
                ctx._source.week = params.week;
                ctx._source.microDollars = params.microDollars;
            } else {
                ctx._source.microDollars += params.microDollars;
            }
            """;

    public UseBuildSpendRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_use_build_spend", UseBuildSpend.class, crudServiceTemplate);
    }

    /**
     * Adds the cost of a build that ran in {@code week} to the organization's spend and to the system's. Costs
     * added at the same moment are each added once.
     *
     * @param week         the ISO-8601 week in UTC, such as {@code 2026-W51}
     * @param microDollars the cost in millionths of a US dollar
     */
    public Future<Void> addSpend(String orgId, String week, long microDollars) {
        return Future.all(addSpendOf(orgId, week, microDollars), addSpendOf(DomainUtil.SYSTEM_ID, week, microDollars))
                     .mapEmpty();
    }

    /**
     * @return what the organization's builds cost in {@code week}, in millionths of a US dollar
     */
    public Future<Long> findSpend(String orgId, String week) {
        return findById(orgId, orgId)
                .map(spend -> spend != null && week.equals(spend.getWeek()) ? spend.getMicroDollars() : 0L);
    }

    /**
     * @return what the builds of all organizations together cost in {@code week}, in millionths of a US dollar
     */
    public Future<Long> findSystemSpend(String week) {
        return findSpend(DomainUtil.SYSTEM_ID, week);
    }

    private Future<Boolean> addSpendOf(String ownerId, String week, long microDollars) {
        Map<String, Object> first = Map.of("id", ownerId, "organizationId", ownerId);
        return crudServiceTemplate.scriptedUpdate(indexName, composeDocumentId(ownerId, ownerId), ADD_SPEND_SCRIPT,
                                                  Map.of("week", week, "microDollars", microDollars),
                                                  u -> u.routing(ownerId).upsert(first).scriptedUpsert(true));
    }
}
