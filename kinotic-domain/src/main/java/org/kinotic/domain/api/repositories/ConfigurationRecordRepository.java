package org.kinotic.domain.api.repositories;

import org.kinotic.domain.api.model.persistence.ConfigurationRecord;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.domain.internal.api.repositories.AbstractApplicationScopedRepository;
import org.springframework.stereotype.Component;

@Component
public class ConfigurationRecordRepository extends AbstractApplicationScopedRepository<ConfigurationRecord> {

    public ConfigurationRecordRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_configuration_record", ConfigurationRecord.class, crudServiceTemplate);
    }
}
