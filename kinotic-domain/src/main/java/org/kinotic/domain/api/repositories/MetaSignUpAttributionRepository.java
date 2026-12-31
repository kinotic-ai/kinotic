package org.kinotic.domain.api.repositories;

import org.kinotic.domain.api.model.MetaSignUpAttribution;
import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

/**
 * The {@link MetaSignUpAttribution} of each organization whose sign-up was reported to Meta, keyed by the
 * organization's id.
 */
@Component
public class MetaSignUpAttributionRepository extends AbstractRepository<MetaSignUpAttribution> {

    public MetaSignUpAttributionRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_meta_sign_up_attribution", MetaSignUpAttribution.class, crudServiceTemplate);
    }
}
