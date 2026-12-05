package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.persistence.ConfigurationDefinition;
import org.kinotic.domain.api.model.persistence.ConfigurationRecord;
import org.kinotic.domain.api.model.persistence.idl.decorators.ConfigurationDecorator;
import org.kinotic.domain.api.model.persistence.idl.decorators.ConfigurationScopeType;
import org.kinotic.domain.api.model.persistence.idl.decorators.SecretDecorator;
import org.kinotic.domain.api.repositories.ConfigurationDefinitionRepository;
import org.kinotic.domain.api.repositories.ConfigurationRecordRepository;
import org.kinotic.domain.api.services.SecretStorageService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.internal.api.services.AbstractProjectScopedService;
import org.kinotic.idl.api.schema.ArrayC3Type;
import org.kinotic.idl.api.schema.C3Type;
import org.kinotic.idl.api.schema.MapC3Type;
import org.kinotic.idl.api.schema.ObjectC3Type;
import org.kinotic.idl.api.schema.PropertyDefinition;
import org.kinotic.idl.api.schema.StringC3Type;
import org.kinotic.idl.api.schema.UnionC3Type;
import org.kinotic.management.api.services.ConfigurationDefinitionService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class DefaultConfigurationDefinitionService extends AbstractProjectScopedService<ConfigurationDefinition>
        implements ConfigurationDefinitionService {

    private static final Pattern NAME = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");

    private final ConfigurationRecordRepository recordRepository;
    private final SecretStorageService secretStorageService;

    public DefaultConfigurationDefinitionService(ConfigurationDefinitionRepository definitionRepository,
                                                 ConfigurationRecordRepository recordRepository,
                                                 SecretStorageService secretStorageService,
                                                 SecurityContext securityContext) {
        super(definitionRepository, securityContext);
        this.recordRepository = recordRepository;
        this.secretStorageService = secretStorageService;
    }

    // Overridden so the @McpTool on ConfigurationDefinitionService's declaration applies: an annotation is looked
    // up from the method that serves the function, which is otherwise the base class's
    @Override
    public Future<Page<ConfigurationDefinition>> findAllForApplication(String applicationId, Pageable pageable) {
        return super.findAllForApplication(applicationId, pageable);
    }

    @Override
    public Future<Map<String, Object>> findConfiguration(String configurationDefinitionId) {
        String organizationId = requireOrganizationId();
        return scopedRepository.findById(configurationDefinitionId, organizationId)
                               .compose(definition -> definition != null
                                       ? recordRepository.findById(configurationDefinitionId, organizationId)
                                                         .map(record -> record != null ? masked(definition, record.getData()) : null)
                                       : Future.succeededFuture());
    }

    @Override
    public Future<Map<String, Object>> saveConfiguration(String configurationDefinitionId,
                                                         Map<String, Object> configuration) {
        Validate.notNull(configuration, "configuration cannot be null");
        return store(configurationDefinitionId, held -> configuration);
    }

    @Override
    public Future<Map<String, Object>> updateConfiguration(String configurationDefinitionId,
                                                           Map<String, Object> configuration) {
        Validate.notNull(configuration, "configuration cannot be null");
        return store(configurationDefinitionId, held -> {
            Map<String, Object> merged = new HashMap<>(held);
            merged.putAll(configuration);
            return merged;
        });
    }

    @Override
    public Future<ConfigurationDefinition> save(ConfigurationDefinition definition) {
        return write(definition, super::save);
    }

    @Override
    public Future<ConfigurationDefinition> saveSync(ConfigurationDefinition definition) {
        return write(definition, super::saveSync);
    }

    @Override
    public Future<ConfigurationDefinition> create(ConfigurationDefinition definition) {
        return write(definition, super::create);
    }

    @Override
    public Future<ConfigurationDefinition> createSync(ConfigurationDefinition definition) {
        return write(definition, super::createSync);
    }

    @Override
    protected Future<Void> beforeDelete(String id) {
        String organizationId = requireOrganizationId();
        return scopedRepository.findById(id, organizationId)
                               .compose(definition -> definition != null
                                       // the record first, so a mask in a record always has a secret behind it
                                       ? recordRepository.deleteById(id, organizationId)
                                                         .compose(v -> deleteSecrets(id, Set.copyOf(definition.getSecretFieldNames())))
                                       : Future.succeededFuture());
    }

    private Future<ConfigurationDefinition> write(ConfigurationDefinition definition,
                                                  Function<ConfigurationDefinition, Future<ConfigurationDefinition>> writeOp) {
        Future<ConfigurationDefinition> ret;
        try {
            prepare(definition);
            ret = scopedRepository.findById(definition.getId(), requireOrganizationId())
                                  .compose(existing -> {
                                      // the id is lowercased, so a class of another name, or of another project of the
                                      // application, can arrive at a definition that holds values
                                      Validate.isTrue(existing == null
                                                              || (existing.getName().equals(definition.getName())
                                                              && existing.getProjectId().equals(definition.getProjectId())),
                                                      "%s is already defined, as %s of project %s",
                                                      definition.getId(),
                                                      existing != null ? existing.getName() : null,
                                                      existing != null ? existing.getProjectId() : null);
                                      Date now = new Date();
                                      definition.setCreated(existing != null ? existing.getCreated() : now)
                                                .setUpdated(now);
                                      // what is held is dropped only once the definition is written, so a write that
                                      // fails leaves it as it was
                                      return writeOp.apply(definition)
                                                    .compose(saved -> existing != null
                                                            ? dropChangedFields(existing, saved).map(saved)
                                                            : Future.succeededFuture(saved));
                                  });
        } catch (Exception e) {
            ret = Future.failedFuture(e);
        }
        return ret;
    }

    /**
     * Validates the definition and sets what is derived from it: its id, its scope and its secret field names.
     */
    private static void prepare(ConfigurationDefinition definition) {
        Validate.isTrue(definition.getName() != null && NAME.matcher(definition.getName()).matches(),
                        "ConfigurationDefinition name must be letters, digits or underscores, and start with a letter or underscore");
        DomainUtil.validateApplicationId(definition.getApplicationId());
        DomainUtil.validateProjectId(definition.getProjectId());
        ObjectC3Type schema = definition.getSchema();
        Validate.isTrue(schema != null, "ConfigurationDefinition schema must not be null");
        ConfigurationDecorator decorator = schema.findDecorator(ConfigurationDecorator.class);
        Validate.isTrue(decorator != null, "ConfigurationDefinition schema must have a ConfigurationDecorator");
        Validate.isTrue(decorator.getScope() == ConfigurationScopeType.APPLICATION,
                        "A configuration of %s scope cannot be defined yet", decorator.getScope());

        List<String> secretFieldNames = new ArrayList<>();
        for (PropertyDefinition property : schema.getProperties()) {
            if (property.containsDecorator(SecretDecorator.class)) {
                Validate.isTrue(property.getType() instanceof StringC3Type,
                                "The secret %s must be a string", property.getName());
                secretFieldNames.add(property.getName());
            } else {
                Validate.isTrue(!declaresSecret(property.getType()),
                                "%s declares a secret below the top level of the configuration", property.getName());
            }
        }

        definition.setId(DomainUtil.createEntityDefinitionId(definition.applicationKey(), definition.getName()))
                  .setScope(decorator.getScope())
                  .setSecretFieldNames(secretFieldNames);
    }

    private static boolean declaresSecret(C3Type type) {
        return switch (type) {
            case ObjectC3Type object -> object.getProperties()
                                              .stream()
                                              .anyMatch(property -> property.containsDecorator(SecretDecorator.class)
                                                      || declaresSecret(property.getType()));
            case ArrayC3Type array -> declaresSecret(array.getContains());
            case MapC3Type map -> declaresSecret(map.getValue());
            case UnionC3Type union -> union.getTypes().stream().anyMatch(DefaultConfigurationDefinitionService::declaresSecret);
            case null, default -> false;
        };
    }

    /**
     * Drops what is held for each field the changed definition no longer declares, and for each field that
     * became or stopped being a secret.
     */
    private Future<Void> dropChangedFields(ConfigurationDefinition existing, ConfigurationDefinition changed) {
        String id = existing.getId();
        Set<String> declared = fieldNames(changed);
        Set<String> secretBefore = Set.copyOf(existing.getSecretFieldNames());
        Set<String> secretNow = Set.copyOf(changed.getSecretFieldNames());
        Set<String> noLongerSecret = new HashSet<>(secretBefore);
        noLongerSecret.removeAll(secretNow);

        return recordRepository.findById(id, existing.getOrganizationId())
                               .compose(record -> {
                                   Future<Void> ret;
                                   // a field that became a secret is dropped too: the record holds its value, which
                                   // every read would go on returning
                                   if (record != null
                                           && record.getData().keySet().removeIf(field -> !declared.contains(field)
                                                   || secretBefore.contains(field) != secretNow.contains(field))) {
                                       ret = recordRepository.save(record.setUpdated(new Date()), existing.getOrganizationId())
                                                             .mapEmpty();
                                   } else {
                                       ret = Future.succeededFuture();
                                   }
                                   return ret;
                               })
                               // after the record, so a mask in the record always has a secret behind it
                               .compose(v -> deleteSecrets(id, noLongerSecret));
    }

    private Future<Map<String, Object>> store(String configurationDefinitionId,
                                              UnaryOperator<Map<String, Object>> configurationFrom) {
        String organizationId = requireOrganizationId();
        return scopedRepository.findById(configurationDefinitionId, organizationId)
                               .compose(definition -> {
                                   Validate.isTrue(definition != null,
                                                   "ConfigurationDefinition cannot be found for id: %s", configurationDefinitionId);
                                   return recordRepository.findById(configurationDefinitionId, organizationId)
                                                          .compose(record -> {
                                                              Map<String, Object> held = record != null ? record.getData() : Map.of();
                                                              return store(definition, held, configurationFrom.apply(held));
                                                          });
                               });
    }

    private Future<Map<String, Object>> store(ConfigurationDefinition definition,
                                              Map<String, Object> held,
                                              Map<String, Object> configuration) {
        Map<String, Object> data = new HashMap<>(configuration);
        data.values().removeIf(Objects::isNull);
        Set<String> undeclared = new HashSet<>(data.keySet());
        undeclared.removeAll(fieldNames(definition));
        Validate.isTrue(undeclared.isEmpty(), "%s does not declare %s", definition.getName(), undeclared);

        Map<String, String> given = new HashMap<>();
        Set<String> removed = new HashSet<>();
        for (String field : definition.getSecretFieldNames()) {
            Object value = data.get(field);
            boolean masked = ConfigurationRecord.SECRET_MASK.equals(value);
            boolean keepsHeld = masked && ConfigurationRecord.SECRET_MASK.equals(held.get(field));
            if (!keepsHeld) {
                Validate.isTrue(!masked, "No secret is held for %s to keep", field);
                if (value == null) {
                    data.remove(field);
                    if (held.containsKey(field)) {
                        removed.add(field);
                    }
                } else {
                    Validate.isTrue(value instanceof String, "The secret %s must be a string", field);
                    given.put(field, (String) value);
                    data.put(field, ConfigurationRecord.SECRET_MASK);
                }
            }
        }

        ConfigurationRecord record = new ConfigurationRecord().setId(definition.getId())
                                                              .setOrganizationId(definition.getOrganizationId())
                                                              .setApplicationId(definition.getApplicationId())
                                                              .setData(data)
                                                              .setUpdated(new Date());
        String secretScope = ConfigurationRecord.secretScope(definition.getId());
        // A secret is stored before the record that masks it and deleted after the record that drops it, so a
        // mask in the record always has a secret behind it
        return (given.isEmpty() ? Future.<Void>succeededFuture() : secretStorageService.setSecrets(secretScope, given))
                .compose(v -> recordRepository.save(record, definition.getOrganizationId()))
                .compose(saved -> deleteSecrets(definition.getId(), removed))
                .map(data);
    }

    private Future<Void> deleteSecrets(String configurationDefinitionId, Set<String> fieldNames) {
        return fieldNames.isEmpty()
                ? Future.succeededFuture()
                : secretStorageService.deleteSecrets(ConfigurationRecord.secretScope(configurationDefinitionId), fieldNames);
    }

    private static Map<String, Object> masked(ConfigurationDefinition definition, Map<String, Object> data) {
        Map<String, Object> ret = new HashMap<>(data);
        // a record is written with its masks; one written while a field was not yet a secret holds that field's value
        for (String field : definition.getSecretFieldNames()) {
            ret.computeIfPresent(field, (name, value) -> ConfigurationRecord.SECRET_MASK);
        }
        return ret;
    }

    private static Set<String> fieldNames(ConfigurationDefinition definition) {
        return definition.getSchema().getProperties().stream().map(PropertyDefinition::getName).collect(Collectors.toSet());
    }
}
