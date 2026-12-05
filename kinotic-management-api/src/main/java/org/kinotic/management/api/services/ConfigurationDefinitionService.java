package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.persistence.ConfigurationDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.ConfigurationScopeType;
import org.kinotic.domain.api.services.ProjectScopedCrudService;
import org.kinotic.idl.api.annotations.McpTool;

import java.util.Map;

/**
 * The configurations the caller's organization's projects declare for their applications, and the values the
 * organization holds for each. A {@link ConfigurationDefinition} says which fields a configuration has and which
 * of them are secrets; its values are saved and read here by the definition's id. A secret's value is kept in the
 * secret storage from the save that gives it, and every read here returns a mask in its place: only the
 * application's microservices are given the value.
 */
@Publish
public interface ConfigurationDefinitionService extends ProjectScopedCrudService<ConfigurationDefinition, String> {

    /**
     * Saves a definition, new or changed, under the id {@code <organizationId>.<applicationId>.<name>}, lowercased.
     * Its schema carries a {@code Configuration} decorator of {@link ConfigurationScopeType#APPLICATION} scope, and
     * a {@code Secret} decorator only on top-level string fields. A field the schema no longer declares, and a
     * field that became or stopped being a secret, loses the value held for it, its secret included. A definition
     * whose id is already another's, of another name or another project, is refused.
     *
     * @param definition the definition
     * @return the definition as saved, with its id, scope and secret field names
     */
    @Override
    Future<ConfigurationDefinition> save(ConfigurationDefinition definition);

    /**
     * Deletes the definition with the given id, with the values and secrets held for it.
     *
     * @param id the id of the definition
     */
    @Override
    Future<Void> deleteById(String id);

    /**
     * The definitions declared for one of the organization's applications, a page at a time.
     */
    @Override
    @McpTool(readOnlyHint = true)
    Future<Page<ConfigurationDefinition>> findAllForApplication(String applicationId, Pageable pageable);

    /**
     * The values held for a definition's configuration, with a mask in place of each secret.
     *
     * @param configurationDefinitionId the id of the definition
     * @return the value of each field that has one, or {@code null} when none have been saved
     */
    @McpTool(readOnlyHint = true)
    Future<Map<String, Object>> findConfiguration(String configurationDefinitionId);

    /**
     * Replaces the values held for a definition's configuration. Each field named is one the definition
     * declares, and a secret's value is a string other than the mask. A secret given as the mask a read returned
     * keeps the value held for it, and a secret left out or given as {@code null} is deleted.
     *
     * @param configurationDefinitionId the id of the definition
     * @param configuration             the value of each field that has one
     * @return the values as saved, with a mask in place of each secret
     */
    @McpTool(destructiveHint = true, idempotentHint = true)
    Future<Map<String, Object>> saveConfiguration(String configurationDefinitionId, Map<String, Object> configuration);

    /**
     * Changes some of the values held for a definition's configuration, leaving the fields not named as they
     * are. Each field named is one the definition declares, and a secret's value is a string other than the mask.
     * A field given as {@code null} loses its value, and a secret given as {@code null} is deleted.
     *
     * @param configurationDefinitionId the id of the definition
     * @param configuration             the value of each field to change
     * @return the values as saved, with a mask in place of each secret
     */
    @McpTool(destructiveHint = true, idempotentHint = true)
    Future<Map<String, Object>> updateConfiguration(String configurationDefinitionId, Map<String, Object> configuration);
}
