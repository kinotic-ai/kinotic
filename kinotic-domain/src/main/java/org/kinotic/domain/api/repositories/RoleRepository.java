package org.kinotic.domain.api.repositories;

import org.kinotic.domain.api.model.security.Role;
import org.kinotic.domain.internal.api.repositories.AbstractAccessOwnedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

/**
 * The custom roles of the organizations and of their applications.
 */
@Component
public class RoleRepository extends AbstractAccessOwnedRepository<Role> {

    public RoleRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_role", Role.class, crudServiceTemplate);
    }
}
