package org.kinotic.domain.internal.api.repositories;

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

    public OrganizationRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_organization", Organization.class, crudServiceTemplate);
    }

    @PostConstruct
    public void verifySlugIndexExists() {
        crudServiceTemplate.verifyIndexExists(SLUG_INDEX);
    }

    /** The organization whose name has the slug, or {@code null} when none does. */
    public Future<Organization> findBySlug(String slug) {
        return findFirst(b -> b.query(termFilter("slug", slug)));
    }

    /**
     * Claims the slug for the organization. Fails with {@link AlreadyExistsException} when another organization holds
     * it.
     */
    public Future<Void> claimSlug(String slug, String organizationId) {
        return crudServiceTemplate.createSync(SLUG_INDEX, slug, Map.of(ORGANIZATION_ID, organizationId, "created", new Date()), null)
                                  .mapEmpty();
    }

    /** Releases the organization's claim on the slug, when the claim is the organization's. */
    @SuppressWarnings("rawtypes")
    public Future<Void> releaseSlug(String slug, String organizationId) {
        return crudServiceTemplate.findById(SLUG_INDEX, slug, Map.class, null)
                                  .compose(claim -> claim != null && organizationId.equals(claim.get(ORGANIZATION_ID))
                                          ? crudServiceTemplate.deleteByIdSync(SLUG_INDEX, slug, null).<Void>mapEmpty()
                                          : Future.<Void>succeededFuture());
    }
}
