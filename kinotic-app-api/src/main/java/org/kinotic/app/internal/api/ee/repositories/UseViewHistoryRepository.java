package org.kinotic.app.internal.api.ee.repositories;

import org.kinotic.app.internal.api.ee.model.UseViewHistory;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

@Component
public class UseViewHistoryRepository extends AbstractApplicationScopedRepository<UseViewHistory> {

    public UseViewHistoryRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_use_view_history", UseViewHistory.class, crudServiceTemplate);
    }
}
