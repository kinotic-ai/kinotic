package org.kinotic.domain.internal.api.repositories;

import org.kinotic.domain.internal.api.model.OrganizationSlug;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

/**
 * The {@link OrganizationSlug} of each organization's name, by slug.
 */
@Component
public class OrganizationSlugRepository extends AbstractRepository<OrganizationSlug> {

    public OrganizationSlugRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_organization_slug", OrganizationSlug.class, crudServiceTemplate);
    }
}
