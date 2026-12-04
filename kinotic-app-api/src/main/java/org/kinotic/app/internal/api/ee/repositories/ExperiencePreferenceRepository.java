package org.kinotic.app.internal.api.ee.repositories;

import co.elastic.clients.elasticsearch._types.SortOrder;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.app.api.model.experience.ExperiencePreference;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

@Component
public class ExperiencePreferenceRepository extends AbstractApplicationScopedRepository<ExperiencePreference> {

    public ExperiencePreferenceRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_experience_preference", ExperiencePreference.class, crudServiceTemplate);
    }

    /** The preferences {@code ownerId} asked the assistant to remember in the application, the oldest first. */
    public Future<Page<ExperiencePreference>> findAllForOwner(ApplicationKey application, String ownerId, Pageable pageable) {
        Validate.notBlank(ownerId, "ownerId cannot be blank");
        return findAll(pageable, b -> b.routing(application.organizationId())
                                       .query(composeOrgFilter(application.organizationId(),
                                                               applicationIdFilter(application.applicationId()),
                                                               termFilter("ownerId", ownerId)))
                                       .sort(s -> s.field(f -> f.field("created").order(SortOrder.Asc))));
    }
}
