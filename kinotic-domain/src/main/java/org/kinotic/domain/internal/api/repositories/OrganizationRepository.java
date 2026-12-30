package org.kinotic.domain.internal.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import jakarta.annotation.PostConstruct;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;

/**
 * The organizations, and the claim each holds on the slug of its name, which keeps every organization's slug its own.
 */
@Component
public class OrganizationRepository extends AbstractRepository<Organization> {

    // a claim's document id is the slug, so the index refuses a second claim on a slug in the same write that makes it
    private static final String SLUG_INDEX = "kinotic_organization_slug";
    private static final String ORGANIZATION_ID = "organizationId";
    // far longer than a create takes between its claim and its organization's write
    private static final String ABANDONED_CLAIM_AGE = "now-5m";

    public OrganizationRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_organization", Organization.class, crudServiceTemplate);
    }

    @PostConstruct
    public void verifySlugIndexExists() {
        crudServiceTemplate.verifyIndexExists(SLUG_INDEX);
    }

    /** The organization whose name has the slug, or {@code null} when none does. */
    @SuppressWarnings("rawtypes")
    public Future<Organization> findBySlug(String slug) {
        return crudServiceTemplate.findById(SLUG_INDEX, slug, Map.class, null)
                                  .compose(claim -> claim != null
                                          ? findById((String) claim.get(ORGANIZATION_ID))
                                          : Future.<Organization>succeededFuture());
    }

    /**
     * Claims the slug for the organization. Fails with {@link AlreadyExistsException} when another organization holds
     * it.
     */
    public Future<Void> claimSlug(String slug, String organizationId) {
        return createClaim(slug, organizationId)
                .recover(err -> err instanceof AlreadyExistsException taken
                        ? takeOverAbandonedClaim(slug, organizationId, taken)
                        : Future.failedFuture(err));
    }

    private Future<Void> createClaim(String slug, String organizationId) {
        return crudServiceTemplate.createSync(SLUG_INDEX, slug, Map.of(ORGANIZATION_ID, organizationId, "created", new Date()), null)
                                  .mapEmpty();
    }

    // A claim whose organization was never written, because its server stopped between the two writes or the release
    // after a failed write failed too, would hold the slug forever. Such a claim, whose organization does not exist,
    // is deleted once it is older than any create takes, and the slug is claimed again; the age filter keeps the
    // delete from removing a claim that a create still in progress, or another take-over, has just made
    @SuppressWarnings("rawtypes")
    private Future<Void> takeOverAbandonedClaim(String slug, String organizationId, AlreadyExistsException taken) {
        return crudServiceTemplate.findById(SLUG_INDEX, slug, Map.class, null)
                                  .compose(claim -> claim == null
                                          ? createClaim(slug, organizationId)
                                          : findById((String) claim.get(ORGANIZATION_ID))
                                                  .compose(holder -> holder != null
                                                          ? Future.<Void>failedFuture(taken)
                                                          : deleteAbandonedClaim(slug)
                                                                  .compose(deleted -> deleted
                                                                          ? createClaim(slug, organizationId)
                                                                          : Future.<Void>failedFuture(taken))));
    }

    private Future<Boolean> deleteAbandonedClaim(String slug) {
        Query abandoned = Query.of(q -> q.bool(b -> b.filter(f -> f.ids(i -> i.values(slug)))
                                                    .filter(f -> f.range(r -> r.date(d -> d.field("created").lt(ABANDONED_CLAIM_AGE))))));
        return crudServiceTemplate.deleteByQuery(SLUG_INDEX, b -> b.query(abandoned).refresh(true))
                                  .map(response -> response.deleted() != null && response.deleted() > 0);
    }

    /** Releases every claim the organization holds. */
    public Future<Void> releaseSlugs(String organizationId) {
        return crudServiceTemplate.deleteByQuerySync(SLUG_INDEX, b -> b.query(termFilter(ORGANIZATION_ID, organizationId)));
    }
}
