package org.kinotic.domain.api.repositories;

import org.kinotic.domain.api.model.persistence.ConfigurationDefinition;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.domain.internal.api.repositories.AbstractProjectScopedRepository;
import org.springframework.stereotype.Component;

@Component
public class ConfigurationDefinitionRepository extends AbstractProjectScopedRepository<ConfigurationDefinition> {

    public ConfigurationDefinitionRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_configuration_definition", ConfigurationDefinition.class, crudServiceTemplate);
    }
}
