package org.kinotic.system.internal.api.repositories;

import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.system.api.model.MetaAd;
import org.springframework.stereotype.Component;

/** Stores the {@link MetaAd}s that brought founders to Kinotic, keyed by Meta's id of the ad. */
@Component
public class MetaAdRepository extends AbstractRepository<MetaAd> {

    public MetaAdRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_meta_ad", MetaAd.class, crudServiceTemplate);
    }

}
