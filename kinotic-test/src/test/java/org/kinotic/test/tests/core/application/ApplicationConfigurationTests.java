package org.kinotic.test.tests.core.application;

import io.vertx.core.Future;
import org.junit.jupiter.api.Test;
import org.kinotic.app.api.services.ApplicationConfigurationService;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.model.persistence.ConfigurationDefinition;
import org.kinotic.domain.api.model.persistence.ConfigurationRecord;
import org.kinotic.domain.api.model.persistence.idl.decorators.ConfigurationDecorator;
import org.kinotic.domain.api.model.persistence.idl.decorators.ConfigurationScopeType;
import org.kinotic.domain.api.model.persistence.idl.decorators.SecretDecorator;
import org.kinotic.domain.api.model.security.identity.MachineParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.MachineType;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.repositories.ConfigurationRecordRepository;
import org.kinotic.domain.api.services.SecretStorageService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.schema.ArrayC3Type;
import org.kinotic.idl.api.schema.IntC3Type;
import org.kinotic.idl.api.schema.ObjectC3Type;
import org.kinotic.idl.api.schema.StringC3Type;
import org.kinotic.management.api.services.ConfigurationDefinitionService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies an application's configurations: an organization saves a configuration's values and reads them back
 * with a mask in place of each secret, a runtime of the application reads them with the secrets, and nobody else
 * is given a secret. A secret lasts until a save leaves it out, an update sets it to null, its field stops being
 * a secret, or its definition is deleted.
 */
@SpringBootTest
public class ApplicationConfigurationTests extends KinoticTestBase {

    private static final String PROJECT_ID = "configuration-project";

    @Autowired
    private ConfigurationDefinitionService configurationDefinitionService;

    @Autowired
    private ApplicationConfigurationService applicationConfigurationService;

    @Autowired
    private ConfigurationRecordRepository configurationRecordRepository;

    @Autowired
    private SecretStorageService secretStorageService;

    @Autowired
    private ServiceDirectory serviceDirectory;

    @Test
    public void aSecretIsMaskedForTheOrganizationAndGivenToTheApplicationsRuntime() throws Exception {
        String appId = "config-app-" + suffix();
        String id = define(appId, paymentsSchema());
        assertEquals((TEST_ORG_ID + "." + appId + ".paymentsconfig"), id);

        Map<String, Object> saved = await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(
                id, Map.of("endpoint", "https://pay.example.com", "retries", 3, "apiKey", "sk-live-1"))));

        Map<String, Object> masked = Map.of("endpoint", "https://pay.example.com", "retries", 3,
                                            "apiKey", ConfigurationRecord.SECRET_MASK);
        assertEquals(masked, saved);
        assertEquals(masked, await(runAsOrganization(() -> configurationDefinitionService.findConfiguration(id))));
        // the stored record never holds the secret
        assertEquals(masked, await(configurationRecordRepository.findById(id, TEST_ORG_ID)).getData());

        assertEquals(Map.of("endpoint", "https://pay.example.com", "retries", 3, "apiKey", "sk-live-1"),
                     await(runAs(runtimeOf(appId), () -> applicationConfigurationService.findConfiguration(id))));
    }

    @Test
    public void aConfigurationNeverSavedReadsAsNull() throws Exception {
        String appId = "config-app-" + suffix();
        String id = define(appId, paymentsSchema());

        assertNull(await(runAsOrganization(() -> configurationDefinitionService.findConfiguration(id))));
        assertNull(await(runAs(runtimeOf(appId), () -> applicationConfigurationService.findConfiguration(id))));
    }

    @Test
    public void savingTheMaskKeepsTheSecretAndLeavingItOutDeletesIt() throws Exception {
        String appId = "config-app-" + suffix();
        String id = define(appId, paymentsSchema());
        await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(
                id, Map.of("endpoint", "https://pay.example.com", "apiKey", "sk-live-1"))));

        // what a read returned, saved back with another field changed
        await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(
                id, Map.of("endpoint", "https://pay2.example.com", "apiKey", ConfigurationRecord.SECRET_MASK))));
        assertEquals(Map.of("endpoint", "https://pay2.example.com", "apiKey", "sk-live-1"),
                     await(runAs(runtimeOf(appId), () -> applicationConfigurationService.findConfiguration(id))));

        Map<String, Object> saved = await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(
                id, Map.of("endpoint", "https://pay2.example.com"))));
        assertEquals(Map.of("endpoint", "https://pay2.example.com"), saved);
        assertEquals(Map.of("endpoint", "https://pay2.example.com"),
                     await(runAs(runtimeOf(appId), () -> applicationConfigurationService.findConfiguration(id))));
        assertNull(await(secretStorageService.getSecret(ConfigurationRecord.secretScope(id), "apiKey")));

        // a mask with no secret behind it has nothing to keep
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> configurationDefinitionService.saveConfiguration(
                                 id, Map.of("endpoint", "https://pay2.example.com", "apiKey", ConfigurationRecord.SECRET_MASK))));
    }

    @Test
    public void anUpdateChangesOnlyTheFieldsItNames() throws Exception {
        String appId = "config-app-" + suffix();
        String id = define(appId, paymentsSchema());
        await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(
                id, Map.of("endpoint", "https://pay.example.com", "retries", 3, "apiKey", "sk-live-1"))));

        Map<String, Object> updated = await(runAsOrganization(() -> configurationDefinitionService.updateConfiguration(
                id, Map.of("retries", 5))));
        assertEquals(Map.of("endpoint", "https://pay.example.com", "retries", 5, "apiKey", ConfigurationRecord.SECRET_MASK),
                     updated);
        assertEquals(Map.of("endpoint", "https://pay.example.com", "retries", 5, "apiKey", "sk-live-1"),
                     await(runAs(runtimeOf(appId), () -> applicationConfigurationService.findConfiguration(id))));

        await(runAsOrganization(() -> configurationDefinitionService.updateConfiguration(id, Map.of("apiKey", "sk-live-2"))));
        assertEquals("sk-live-2",
                     await(runAs(runtimeOf(appId), () -> applicationConfigurationService.findConfiguration(id))).get("apiKey"));

        Map<String, Object> cleared = new HashMap<>();
        cleared.put("apiKey", null);
        cleared.put("retries", null);
        assertEquals(Map.of("endpoint", "https://pay.example.com"),
                     await(runAsOrganization(() -> configurationDefinitionService.updateConfiguration(id, cleared))));
        assertNull(await(secretStorageService.getSecret(ConfigurationRecord.secretScope(id), "apiKey")));
    }

    @Test
    public void onlyARuntimeOfTheApplicationIsGivenTheSecrets() throws Exception {
        String appId = "config-app-" + suffix();
        String id = define(appId, paymentsSchema());
        await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(id, Map.of("apiKey", "sk-live-1"))));

        assertInstanceOf(AuthorizationException.class,
                         failure(TEST_ORGANIZATION_PARTICIPANT, () -> applicationConfigurationService.findConfiguration(id)));
        assertInstanceOf(AuthorizationException.class,
                         failure(runtimeOf("other-" + appId), () -> applicationConfigurationService.findConfiguration(id)));
        assertInstanceOf(AuthorizationException.class,
                         failure(applicationParticipant(), () -> applicationConfigurationService.findConfiguration(id)));
        // a configuration that does not exist is refused as another application's is
        assertInstanceOf(AuthorizationException.class,
                         failure(runtimeOf(appId), () -> applicationConfigurationService.findConfiguration(id + "x")));
    }

    @Test
    public void aDefinitionOrValuesOfTheWrongShapeAreRefused() throws Exception {
        String appId = "config-app-" + suffix();

        ObjectC3Type undecorated = paymentsSchema();
        undecorated.setDecorators(null);
        assertInstanceOf(IllegalArgumentException.class, failure(() -> save(appId, undecorated)));

        ObjectC3Type tenantScoped = paymentsSchema();
        tenantScoped.findDecorator(ConfigurationDecorator.class).setScope(ConfigurationScopeType.TENANT);
        assertInstanceOf(IllegalArgumentException.class, failure(() -> save(appId, tenantScoped)));

        ObjectC3Type numericSecret = paymentsSchema().addProperty("pin", new IntC3Type(), List.of(new SecretDecorator()));
        assertInstanceOf(IllegalArgumentException.class, failure(() -> save(appId, numericSecret)));

        ObjectC3Type nestedSecret = paymentsSchema().addProperty(
                "providers",
                new ArrayC3Type(new ObjectC3Type().setName("Provider")
                                                  .setNamespace(appId)
                                                  .addProperty("token", new StringC3Type(), List.of(new SecretDecorator()))));
        assertInstanceOf(IllegalArgumentException.class, failure(() -> save(appId, nestedSecret)));

        String id = define(appId, paymentsSchema());
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> configurationDefinitionService.saveConfiguration(id, Map.of("endpiont", "https://pay.example.com"))));
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> configurationDefinitionService.saveConfiguration(id, Map.of("apiKey", 42))));
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> configurationDefinitionService.saveConfiguration(id + "x", Map.of("endpoint", "https://pay.example.com"))));
        assertNull(await(runAsOrganization(() -> configurationDefinitionService.findConfiguration(id))));
    }

    @Test
    public void aFieldThatChangesLosesTheValueHeldForIt() throws Exception {
        String appId = "config-app-" + suffix();
        String id = define(appId, paymentsSchema());
        await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(
                id, Map.of("endpoint", "https://pay.example.com", "retries", 3, "apiKey", "sk-live-1"))));

        // endpoint becomes a secret, apiKey stops being one and retries is no longer declared
        ObjectC3Type changed = new ObjectC3Type().setName("PaymentsConfig")
                                                 .setNamespace(appId)
                                                 .addDecorator(new ConfigurationDecorator())
                                                 .addProperty("endpoint", new StringC3Type(), List.of(new SecretDecorator()))
                                                 .addProperty("apiKey", new StringC3Type())
                                                 .addProperty("region", new StringC3Type());
        ConfigurationDefinition saved = await(runAsOrganization(() -> save(appId, changed)));

        assertEquals(List.of("endpoint"), saved.getSecretFieldNames());
        assertEquals(Map.of(), await(runAsOrganization(() -> configurationDefinitionService.findConfiguration(id))));
        assertNull(await(secretStorageService.getSecret(ConfigurationRecord.secretScope(id), "apiKey")));
    }

    @Test
    public void aDefinitionThatIsNotWrittenLeavesTheValuesHeld() throws Exception {
        String appId = "config-app-" + suffix();
        String id = define(appId, paymentsSchema());
        Map<String, Object> held = Map.of("endpoint", "https://pay.example.com", "retries", 3, "apiKey", "sk-live-1");
        await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(id, held)));

        ObjectC3Type regionOnly = new ObjectC3Type().setName("PaymentsConfig")
                                                    .setNamespace(appId)
                                                    .addDecorator(new ConfigurationDecorator())
                                                    .addProperty("region", new StringC3Type());
        // the definition exists, so it cannot be created
        failure(() -> configurationDefinitionService.create(definition(appId, PROJECT_ID, regionOnly)));
        // the same id reached under another name, and from another project
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> configurationDefinitionService.save(definition(appId, PROJECT_ID, regionOnly.setName("paymentsCONFIG")))));
        assertInstanceOf(IllegalArgumentException.class,
                         failure(() -> configurationDefinitionService.save(definition(appId, "another-project", regionOnly.setName("PaymentsConfig")))));

        assertEquals(held, await(runAs(runtimeOf(appId), () -> applicationConfigurationService.findConfiguration(id))));
    }

    @Test
    public void aSecretsValueLeftInTheRecordIsMaskedAndASecretMissingFromStorageFailsTheRead() throws Exception {
        String appId = "config-app-" + suffix();
        String id = define(appId, paymentsSchema());
        await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(id, Map.of("apiKey", "sk-live-1"))));

        // a record written while apiKey was not a secret holds its value
        ConfigurationRecord record = await(configurationRecordRepository.findById(id, TEST_ORG_ID));
        record.getData().put("apiKey", "sk-plain");
        await(configurationRecordRepository.save(record, TEST_ORG_ID));
        assertEquals(Map.of("apiKey", ConfigurationRecord.SECRET_MASK),
                     await(runAsOrganization(() -> configurationDefinitionService.findConfiguration(id))));

        // a mask the secret storage holds nothing for is never returned as the secret
        record.getData().put("apiKey", ConfigurationRecord.SECRET_MASK);
        await(configurationRecordRepository.save(record, TEST_ORG_ID));
        await(secretStorageService.deleteSecret(ConfigurationRecord.secretScope(id), "apiKey"));
        assertInstanceOf(IllegalStateException.class,
                         failure(runtimeOf(appId), () -> applicationConfigurationService.findConfiguration(id)));
    }

    @Test
    public void deletingTheDefinitionDeletesItsValuesAndSecrets() throws Exception {
        String appId = "config-app-" + suffix();
        String id = define(appId, paymentsSchema());
        await(runAsOrganization(() -> configurationDefinitionService.saveConfiguration(id, Map.of("apiKey", "sk-live-1"))));

        await(runAsOrganization(() -> configurationDefinitionService.deleteById(id)));

        assertNull(await(runAsOrganization(() -> configurationDefinitionService.findById(id))));
        assertNull(await(configurationRecordRepository.findById(id, TEST_ORG_ID)));
        assertNull(await(secretStorageService.getSecret(ConfigurationRecord.secretScope(id), "apiKey")));

        // a definition that holds no values is deleted the same way
        String unused = define("other-" + appId, paymentsSchema());
        await(runAsOrganization(() -> configurationDefinitionService.deleteById(unused)));
        assertNull(await(runAsOrganization(() -> configurationDefinitionService.findById(unused))));
    }

    @Test
    public void anOrganizationsAssistantListsAndSetsConfigurationsButDefinesNone() throws Exception {
        String service = "management-api~org.kinotic.management.api.services.ConfigurationDefinitionService";
        Set<String> reads = Set.of(KinoticUtil.mcpToolName(service, "findAllForApplication"),
                                   KinoticUtil.mcpToolName(service, "findConfiguration"));
        Set<String> writes = Set.of(KinoticUtil.mcpToolName(service, "saveConfiguration"),
                                    KinoticUtil.mcpToolName(service, "updateConfiguration"));
        // the directory publishes once the application is ready, so the tools may not be listed yet
        Map<String, McpToolDefinition> tools = Map.of();
        long deadline = System.currentTimeMillis() + 30_000;
        while (System.currentTimeMillis() < deadline
                && !(tools.keySet().containsAll(reads) && tools.keySet().containsAll(writes))) {
            Thread.sleep(tools.isEmpty() ? 0 : 1000);
            tools = await(serviceDirectory.findMcpToolsCallableBy(null, null, Pageable.create(null, 1000, Sort.by("id"))))
                    .getTools()
                    .stream()
                    .collect(Collectors.toMap(McpToolDefinition::getName, tool -> tool));
        }

        assertTrue(tools.keySet().containsAll(reads) && tools.keySet().containsAll(writes),
                   "timed out waiting for the configuration tools in the directory listing");
        for (String read : reads) {
            assertTrue(tools.get(read).getAnnotations().isReadOnlyHint());
        }
        for (String write : writes) {
            assertFalse(tools.get(write).getAnnotations().isReadOnlyHint());
            assertTrue(tools.get(write).getAnnotations().isDestructiveHint());
            assertTrue(tools.get(write).getAnnotations().isIdempotentHint());
        }
        assertFalse(tools.containsKey(KinoticUtil.mcpToolName(service, "save")));
        assertFalse(tools.containsKey(KinoticUtil.mcpToolName(service, "deleteById")));
    }

    private String define(String applicationId, ObjectC3Type schema) throws Exception {
        ConfigurationDefinition saved = await(runAsOrganization(() -> save(applicationId, schema)));
        assertEquals(ConfigurationScopeType.APPLICATION, saved.getScope());
        return saved.getId();
    }

    private Future<ConfigurationDefinition> save(String applicationId, ObjectC3Type schema) {
        return configurationDefinitionService.save(definition(applicationId, PROJECT_ID, schema));
    }

    private static ConfigurationDefinition definition(String applicationId, String projectId, ObjectC3Type schema) {
        return new ConfigurationDefinition().setOrganizationId(TEST_ORG_ID)
                                            .setApplicationId(applicationId)
                                            .setProjectId(projectId)
                                            .setName(schema.getName())
                                            .setSchema(schema);
    }

    private static ObjectC3Type paymentsSchema() {
        return new ObjectC3Type().setName("PaymentsConfig")
                                 .setNamespace("payments")
                                 .addDecorator(new ConfigurationDecorator())
                                 .addProperty("endpoint", new StringC3Type())
                                 .addProperty("retries", new IntC3Type())
                                 .addProperty("apiKey", new StringC3Type(), List.of(new SecretDecorator()));
    }

    /** The participant a microservice of {@code applicationId} connects as, built as a login builds it. */
    private static ScopedParticipant runtimeOf(String applicationId) {
        MachineParticipantIdentity machine = new MachineParticipantIdentity().setOrganizationId(TEST_ORG_ID)
                                                                             .setMachineType(MachineType.APP_RUNTIME)
                                                                             .setRuntimeApplicationId(applicationId);
        machine.setId("runtime-" + applicationId);
        machine.setDisplayName("runtime of " + applicationId);
        return (ScopedParticipant) DomainUtil.createParticipant(machine);
    }

    private Throwable failure(Supplier<Future<?>> call) {
        return failure(TEST_ORGANIZATION_PARTICIPANT, call);
    }

    private Throwable failure(ScopedParticipant participant, Supplier<Future<?>> call) {
        return assertThrows(ExecutionException.class, () -> await(runAs(participant, call::get))).getCause();
    }
}
