package org.kinotic.domain.api.repositories;

import org.kinotic.domain.api.model.OrganizationSignUp;
import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

/**
 * The {@link OrganizationSignUp} of each organization, keyed by the organization's id.
 */
@Component
public class OrganizationSignUpRepository extends AbstractRepository<OrganizationSignUp> {

    public OrganizationSignUpRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_organization_sign_up", OrganizationSignUp.class, crudServiceTemplate);
    }
}
