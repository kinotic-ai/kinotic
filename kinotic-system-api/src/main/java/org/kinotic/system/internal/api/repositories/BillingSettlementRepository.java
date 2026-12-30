package org.kinotic.system.internal.api.repositories;

import org.kinotic.domain.internal.api.repositories.AbstractRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.system.internal.api.model.BillingSettlement;
import org.springframework.stereotype.Component;

@Component
public class BillingSettlementRepository extends AbstractRepository<BillingSettlement> {

    /** The id of the cluster's one {@link BillingSettlement}. */
    public static final String ID = "settlement";

    public BillingSettlementRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_billing_settlement", BillingSettlement.class, crudServiceTemplate);
    }
}
