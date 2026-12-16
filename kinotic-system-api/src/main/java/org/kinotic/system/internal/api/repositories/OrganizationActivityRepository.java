package org.kinotic.system.internal.api.repositories;

import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.system.api.model.OrganizationActivity;
import org.springframework.stereotype.Component;

/**
 * Stores the latest {@link OrganizationActivity} of each organization, keyed by the organization's id.
 */
@Component
public class OrganizationActivityRepository extends AbstractRepository<OrganizationActivity> {

    public OrganizationActivityRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_organization_activity", OrganizationActivity.class, crudServiceTemplate);
    }

}
