package org.kinotic.app.internal.api.ee.repositories;

import org.kinotic.app.internal.api.ee.model.ExperienceViewHistory;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

@Component
public class ExperienceViewHistoryRepository extends AbstractApplicationScopedRepository<ExperienceViewHistory> {

    public ExperienceViewHistoryRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_experience_view_history", ExperienceViewHistory.class, crudServiceTemplate);
    }
}
