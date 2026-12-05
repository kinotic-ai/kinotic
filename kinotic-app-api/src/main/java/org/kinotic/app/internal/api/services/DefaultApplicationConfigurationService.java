package org.kinotic.app.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.app.api.services.ApplicationConfigurationService;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.persistence.ConfigurationDefinition;
import org.kinotic.domain.api.model.persistence.ConfigurationRecord;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.repositories.ConfigurationDefinitionRepository;
import org.kinotic.domain.api.repositories.ConfigurationRecordRepository;
import org.kinotic.domain.api.services.SecretStorageService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DefaultApplicationConfigurationService implements ApplicationConfigurationService {

    private final SecurityContext securityContext;
    private final ConfigurationDefinitionRepository definitionRepository;
    private final ConfigurationRecordRepository recordRepository;
    private final SecretStorageService secretStorageService;

    @Override
    public Future<Map<String, Object>> findConfiguration(String configurationDefinitionId) {
        OrganizationParticipant caller = securityContext.requireParticipant(OrganizationParticipant.class);
        String runtimeApplicationId = caller.getMetadata().get(DomainUtil.RUNTIME_APPLICATION_ID_METADATA_KEY);
        return definitionRepository.findById(configurationDefinitionId, caller.getOrganizationId())
                                   .compose(definition -> {
                                       // one answer for a configuration that is unknown and one that is another
                                       // application's, so a runtime learns nothing of its neighbors' definitions
                                       if (definition == null || !definition.getApplicationId().equals(runtimeApplicationId)) {
                                           throw new AuthorizationException("Access denied");
                                       }
                                       return recordRepository.findById(configurationDefinitionId, caller.getOrganizationId())
                                                              .compose(record -> record != null
                                                                      ? withSecrets(definition, record)
                                                                      : Future.succeededFuture());
                                   });
    }

    private Future<Map<String, Object>> withSecrets(ConfigurationDefinition definition, ConfigurationRecord record) {
        Map<String, Object> data = new HashMap<>(record.getData());
        Set<String> masked = definition.getSecretFieldNames()
                                       .stream()
                                       .filter(field -> ConfigurationRecord.SECRET_MASK.equals(data.get(field)))
                                       .collect(Collectors.toSet());
        Future<Map<String, Object>> ret;
        if (masked.isEmpty()) {
            ret = Future.succeededFuture(data);
        } else {
            ret = secretStorageService.getSecrets(ConfigurationRecord.secretScope(definition.getId()), masked)
                                      .map(secrets -> {
                                          // a mask is never handed out as the value it stands for
                                          Validate.validState(secrets.keySet().containsAll(masked),
                                                              "The secret storage does not hold every secret of configuration %s",
                                                              definition.getId());
                                          data.putAll(secrets);
                                          return data;
                                      });
        }
        return ret;
    }
}
