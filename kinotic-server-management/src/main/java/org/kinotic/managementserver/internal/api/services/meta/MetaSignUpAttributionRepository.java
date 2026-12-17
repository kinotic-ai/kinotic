package org.kinotic.managementserver.internal.api.services.meta;

import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.springframework.stereotype.Component;

@Component
public class MetaSignUpAttributionRepository extends AbstractRepository<MetaSignUpAttribution> {

    public MetaSignUpAttributionRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_meta_sign_up_attribution", MetaSignUpAttribution.class, crudServiceTemplate);
    }
}
