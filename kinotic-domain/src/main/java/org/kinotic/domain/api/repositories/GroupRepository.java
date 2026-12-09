package org.kinotic.domain.api.repositories;

import org.kinotic.domain.api.model.security.Group;
import org.kinotic.domain.internal.api.repositories.AbstractAccessOwnedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

/**
 * The groups of the organizations and of their applications.
 */
@Component
public class GroupRepository extends AbstractAccessOwnedRepository<Group> {

    public GroupRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_group", Group.class, crudServiceTemplate);
    }
}
