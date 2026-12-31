package org.kinotic.test.tests.core.entity;

import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import io.vertx.core.Future;
import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.model.RawJson;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.NamedQueriesDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.EntityDecorator;
import org.kinotic.domain.api.model.persistence.idl.decorators.EntityType;
import org.kinotic.domain.api.model.persistence.idl.decorators.IdDecorator;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.model.persistence.idl.decorators.NotIndexedDecorator;
import org.kinotic.domain.api.model.persistence.idl.decorators.QueryDecorator;
import org.kinotic.domain.api.model.persistence.idl.decorators.SecretDecorator;
import org.kinotic.domain.api.model.persistence.idl.decorators.TimeReferenceDecorator;
import org.kinotic.domain.api.model.persistence.idl.decorators.VersionDecorator;
import org.kinotic.domain.api.services.SecretStorageService;
import org.kinotic.idl.api.schema.ArrayC3Type;
import org.kinotic.idl.api.schema.DateC3Type;
import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.IntC3Type;
import org.kinotic.idl.api.schema.ObjectC3Type;
import org.kinotic.idl.api.schema.StringC3Type;
import org.kinotic.idl.api.schema.decorators.C3Decorator;
import org.kinotic.management.api.model.MigrationDefinition;
import org.kinotic.management.api.model.MigrationRequest;
import org.kinotic.management.api.model.MigrationResult;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.MigrationService;
import org.kinotic.management.api.services.NamedQueriesDefinitionService;
import org.kinotic.persistence.api.model.EntityContext;
import org.kinotic.persistence.internal.api.model.DefaultEntityContext;
import org.kinotic.persistence.internal.api.services.EntitiesService;
import org.kinotic.persistence.internal.api.services.sql.ListParameterHolder;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.sample.TestDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.util.TokenBuffer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the {@code Secret} fields of an entity: the stored document and every read carry a reference, the secret
 * storage holds the value under it, and a secret lasts exactly as long as its document refers to it, through saves,
 * updates, bulk writes, refused writes, each way of deleting, and the entity being un-published.
 */
@SpringBootTest
public class EntitySecretTests extends KinoticTestBase {

    private static final String REFERENCE = "secret:[0-9a-f-]{36}";

    @Autowired
    private ElasticsearchAsyncClient esAsyncClient;
    @Autowired
    private EntitiesService entitiesService;
    @Autowired
    private EntityDefinitionService entityDefinitionService;
    @Autowired
    private MigrationService migrationService;
    @Autowired
    private NamedQueriesDefinitionService namedQueriesDefinitionService;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private SecretStorageService secretStorageService;
    @Autowired
    private TestDataService testDataService;

    private final EntityContext organization = new DefaultEntityContext(TEST_ORGANIZATION_PARTICIPANT);

    @Test
    public void aSecretIsStoredApartFromItsRecordWhichCarriesAReference() throws Exception {
        EntityDefinition definition = publish(providerSchema());

        String reference = save(definition, organization, Map.of("id", "p1", "label", "Main", "apiKey", "sk-1")).get("apiKey").asString();

        assertTrue(reference.matches(REFERENCE), reference);
        assertEquals("sk-1", secret(definition, "p1", reference));
        assertEquals(reference, stored(definition, "p1").get("apiKey").asString());
        assertEquals(reference, find(definition, organization, "p1").get("apiKey").asString());
        assertFalse(find(definition, organization, "p1").toString().contains("sk-1"));
    }

    @Test
    public void aSaveKeepsReplacesOrDeletesASecretByWhatItGives() throws Exception {
        EntityDefinition definition = publish(providerSchema());
        String first = save(definition, organization, Map.of("id", "p1", "label", "Main", "apiKey", "sk-1")).get("apiKey").asString();

        // what a read returned, saved back with another field changed
        assertEquals(first, save(definition, organization, Map.of("id", "p1", "label", "Renamed", "apiKey", first)).get("apiKey").asString());
        assertEquals("sk-1", secret(definition, "p1", first));

        String second = save(definition, organization, Map.of("id", "p1", "apiKey", "sk-2")).get("apiKey").asString();
        assertNotEquals(first, second);
        assertEquals("sk-2", secret(definition, "p1", second));
        assertNull(secret(definition, "p1", first), "the replaced secret is gone");

        // the first reference, from a read made before the replacement, no longer names a secret of the record
        assertInstanceOf(IllegalArgumentException.class, failure(() -> saving(definition, organization, Map.of("id", "p1", "apiKey", first))));
        assertEquals("sk-2", secret(definition, "p1", second));

        save(definition, organization, Map.of("id", "p1", "label", "No key"));
        assertNull(secret(definition, "p1", second), "a save that leaves the secret out deletes it");
    }

    @Test
    public void anUpdateTouchesOnlyTheSecretsItNames() throws Exception {
        EntityDefinition definition = publish(providerSchema());
        String first = save(definition, organization, Map.of("id", "p1", "label", "Main", "apiKey", "sk-1")).get("apiKey").asString();

        update(definition, organization, Map.of("id", "p1", "label", "Renamed"));
        assertEquals(first, find(definition, organization, "p1").get("apiKey").asString());
        assertEquals("sk-1", secret(definition, "p1", first));

        String second = update(definition, organization, Map.of("id", "p1", "apiKey", "sk-2")).get("apiKey").asString();
        assertEquals("sk-2", secret(definition, "p1", second));
        assertNull(secret(definition, "p1", first));

        Map<String, Object> cleared = new HashMap<>();
        cleared.put("id", "p1");
        cleared.put("apiKey", null);
        update(definition, organization, cleared);
        assertTrue(find(definition, organization, "p1").get("apiKey").isNull());
        assertNull(secret(definition, "p1", second));

        // an empty string holds no secret
        assertEquals("", update(definition, organization, Map.of("id", "p1", "apiKey", "")).get("apiKey").asString());
    }

    @Test
    public void aRefusedWriteLeavesTheSecretAsItWas() throws Exception {
        EntityDefinition definition = publish(providerSchema().addProperty("version", new StringC3Type(), List.of(new VersionDecorator())));
        JsonNode created = save(definition, organization, Map.of("id", "p1", "apiKey", "sk-1"));
        JsonNode replaced = save(definition, organization, Map.of("id", "p1", "apiKey", "sk-2", "version", created.get("version").asString()));
        String current = replaced.get("apiKey").asString();

        failure(() -> saving(definition, organization, Map.of("id", "p1", "apiKey", "sk-stale", "version", created.get("version").asString())));

        assertEquals(current, find(definition, organization, "p1").get("apiKey").asString());
        assertEquals("sk-2", secret(definition, "p1", current));
    }

    @Test
    public void secretsAreFoundWhereverTheSchemaDeclaresThem() throws Exception {
        // the same type under two fields, and within an array
        ObjectC3Type credentials = new ObjectC3Type().setName("Credentials")
                                                     .setNamespace("org.kinotic.sample")
                                                     .addProperty("user", new StringC3Type())
                                                     .addProperty("password", new StringC3Type(), List.of(new SecretDecorator()));
        EntityDefinition definition = publish(entity(MultiTenancyType.NONE).addProperty("primary", credentials)
                                                                          .addProperty("backup", credentials)
                                                                          .addProperty("others", new ArrayC3Type(credentials)));

        JsonNode saved = save(definition, organization, Map.of("id", "p1",
                                                               "primary", Map.of("user", "a", "password", "pw-a"),
                                                               "backup", Map.of("user", "b", "password", "pw-b"),
                                                               "others", List.of(Map.of("user", "c", "password", "pw-c"),
                                                                                 Map.of("user", "d", "password", "pw-d"))));

        assertFalse(stored(definition, "p1").toString().contains("pw-"));
        assertEquals("pw-a", secret(definition, "p1", saved.at("/primary/password").asString()));
        assertEquals("pw-b", secret(definition, "p1", saved.at("/backup/password").asString()));
        assertEquals("pw-c", secret(definition, "p1", saved.at("/others/0/password").asString()));
        assertEquals("pw-d", secret(definition, "p1", saved.at("/others/1/password").asString()));

        // dropping one element of the array drops its secret alone
        save(definition, organization, Map.of("id", "p1", "others", List.of(Map.of("user", "d", "password", saved.at("/others/1/password").asString()))));
        assertNull(secret(definition, "p1", saved.at("/primary/password").asString()));
        assertNull(secret(definition, "p1", saved.at("/others/0/password").asString()));
        assertEquals("pw-d", secret(definition, "p1", saved.at("/others/1/password").asString()));
    }

    @Test
    public void bulkWritesAndEveryKindOfDeleteKeepTheSecretsInStep() throws Exception {
        EntityDefinition definition = publish(providerSchema());
        // more records than one page of a delete by query
        List<Map<String, Object>> records = new ArrayList<>();
        for (int i = 0; i < 620; i++) {
            records.add(Map.of("id", "p" + i, "label", i == 0 ? "keep" : "drop", "apiKey", "sk-" + i));
        }
        await(runAsOrganization(() -> entitiesService.bulkSave(definition.getId(), buffer(records), organization)));
        // every record, since each shard of the index holds only some of them
        List<String> references = new ArrayList<>();
        for (int i = 0; i < records.size(); i++) {
            references.add(stored(definition, "p" + i).get("apiKey").asString());
            assertEquals("sk-" + i, secret(definition, "p" + i, references.get(i)));
        }

        await(runAsOrganization(() -> entitiesService.bulkUpdate(definition.getId(), buffer(List.of(Map.of("id", "p2", "apiKey", "sk-new"))), organization)));
        assertNull(secret(definition, "p2", references.get(2)));
        references.set(2, stored(definition, "p2").get("apiKey").asString());
        assertEquals("sk-new", secret(definition, "p2", references.get(2)));

        await(runAsOrganization(() -> entitiesService.deleteById(definition.getId(), "p1", organization)));
        assertNull(secret(definition, "p1", references.get(1)));

        await(runAsOrganization(() -> entitiesService.syncIndex(definition.getId(), organization)));
        await(runAsOrganization(() -> entitiesService.deleteByQuery(definition.getId(), "label: drop", organization)));
        assertEquals(1L, await(runAsOrganization(() -> entitiesService.count(definition.getId(), organization))));
        for (int i = 1; i < records.size(); i++) {
            assertNull(secret(definition, "p" + i, references.get(i)));
        }
        assertEquals("sk-0", secret(definition, "p0", references.getFirst()));

        // un-publishing deletes the records, and with them what is left of the secrets
        await(runAsOrganization(() -> entityDefinitionService.unPublish(definition.getId())));
        assertNull(secret(definition, "p0", references.getFirst()));
    }

    @Test
    public void aReferenceNamesNoSecretOfAnotherTenantsRecord() throws Exception {
        EntityDefinition definition = publish(entity(MultiTenancyType.SHARED).addProperty("apiKey", new StringC3Type(), List.of(new SecretDecorator())));
        EntityContext tenant1 = new DefaultEntityContext(applicationParticipant("tenant1", "user1"));
        EntityContext tenant2 = new DefaultEntityContext(applicationParticipant("tenant2", "user2"));

        String first = save(definition, tenant1, Map.of("id", "p1", "apiKey", "sk-1")).get("apiKey").asString();
        String second = save(definition, tenant2, Map.of("id", "p1", "apiKey", "sk-2")).get("apiKey").asString();
        assertEquals("sk-1", secret(definition, "tenant1:p1", first));
        assertEquals("sk-2", secret(definition, "tenant2:p1", second));

        assertInstanceOf(IllegalArgumentException.class, failure(() -> saving(definition, tenant2, Map.of("id", "p1", "apiKey", first))));

        await(runAsOrganization(() -> entitiesService.deleteById(definition.getId(), "p1", tenant1)));
        assertNull(secret(definition, "tenant1:p1", first));
        assertEquals("sk-2", secret(definition, "tenant2:p1", second));
    }

    @Test
    public void statementsReadTheReferenceOfASecretAndCannotWriteItsEntity() throws Exception {
        EntityDefinition definition = publish(providerSchema());
        FunctionDefinition rename = new FunctionDefinition().setName("rename");
        rename.setDecorators(List.of(new QueryDecorator().setStatements("UPDATE " + definition.getName() + " SET label = 'x' WHERE id = 'p1'")));
        NamedQueriesDefinition queries = new NamedQueriesDefinition();
        queries.setId(definition.getId());
        queries.setOrganizationId(definition.getOrganizationId());
        queries.setApplicationId(definition.getApplicationId());
        queries.setProjectId(definition.getProjectId());
        queries.setEntityDefinitionName(definition.getName());
        FunctionDefinition read = new FunctionDefinition().setName("read");
        read.setDecorators(List.of(new QueryDecorator().setStatements("SELECT id, apiKey FROM " + definition.getName() + " WHERE label = 'Main'")));
        FunctionDefinition findByKey = new FunctionDefinition().setName("findByKey");
        findByKey.setDecorators(List.of(new QueryDecorator().setStatements("SELECT id FROM " + definition.getName() + " WHERE apiKey = 'sk-1'")));
        queries.setNamedQueries(List.of(rename, read, findByKey));
        await(runAsOrganization(() -> namedQueriesDefinitionService.saveSync(queries)));

        String reference = save(definition, organization, Map.of("id", "p1", "label", "Main", "apiKey", "sk-1")).get("apiKey").asString();
        assertEquals(List.of(Map.of("id", "p1", "apiKey", reference)),
                     await(runAsOrganization(() -> entitiesService.namedQuery(definition.getId(), "read", new ListParameterHolder(List.of()), Map.class, organization))));
        // a secret is not searchable, by its value or its reference
        Throwable unsearchable = failure(() -> entitiesService.namedQuery(definition.getId(), "findByKey", new ListParameterHolder(List.of()), Map.class, organization));
        assertTrue(unsearchable.getMessage().contains("Cannot search on field [apiKey]"), unsearchable.toString());

        Throwable refused = failure(() -> entitiesService.namedQuery(definition.getId(), "rename", new ListParameterHolder(List.of()), Map.class, organization));
        assertTrue(refused.getMessage().contains("holds secrets"), refused.toString());

        MigrationResult migrated = await(runAsOrganization(() -> migrationService.executeMigrations(
                new MigrationRequest(TestDataService.SAMPLE_PROJECT_ID,
                                     List.of(new MigrationDefinition(1, "seed-provider", "INSERT INTO " + definition.getName() + " (id, apiKey) VALUES ('p1', 'sk-1') WITH REFRESH;"))))));
        assertFalse(migrated.success());
        assertTrue(migrated.errorMessage().contains("holds secrets"), migrated.errorMessage());
    }

    @Test
    public void aSecretThatCouldNotBeKeptIsRefusedWhenTheEntityIsDefined() {
        assertRefused("a string", entity(MultiTenancyType.NONE).addProperty("pin", new IntC3Type(), List.of(new SecretDecorator())));
        assertRefused("both a Secret and a Version",
                      entity(MultiTenancyType.NONE).addProperty("version", new StringC3Type(), List.of(new VersionDecorator(), new SecretDecorator())));
        assertRefused("tenant field", entity(MultiTenancyType.SHARED).addProperty("tenantId", new StringC3Type(), List.of(new SecretDecorator())));

        ObjectC3Type stream = entity(MultiTenancyType.NONE).addProperty("at", new DateC3Type(), List.of(new TimeReferenceDecorator()))
                                                           .addProperty("apiKey", new StringC3Type(), List.of(new SecretDecorator()));
        stream.findDecorator(EntityDecorator.class).setEntityType(EntityType.STREAM);
        assertRefused("stream", stream);
    }

    @Test
    public void aPublishedEntityGainsSecretsOnlyAsNewFields() throws Exception {
        EntityDefinition definition = publish(providerSchema().addProperty("token", new StringC3Type(), List.of(new NotIndexedDecorator())));
        String reference = save(definition, organization, Map.of("id", "p1", "apiKey", "sk-1", "token", "plain")).get("apiKey").asString();

        redefine(definition, providerSchema().addProperty("webhookKey", new StringC3Type(), List.of(new SecretDecorator())));
        String added = update(definition, organization, Map.of("id", "p1", "webhookKey", "wh-1")).get("webhookKey").asString();
        assertEquals("wh-1", secret(definition, "p1", added));

        // the secrets the records hold would be left without a field that says so
        assertRedefinitionRefused("keeps its Secret fields", definition, entity(MultiTenancyType.NONE).addProperty("label", new StringC3Type())
                                                                                                    .addProperty("apiKey", new StringC3Type()));
        // the schema has dropped token by now, but the record still holds the value it was given
        assertRedefinitionRefused("already holds values", definition, providerSchema().addProperty("webhookKey", new StringC3Type(), List.of(new SecretDecorator()))
                                                                                     .addProperty("token", new StringC3Type(), List.of(new SecretDecorator())));
        assertEquals("sk-1", secret(definition, "p1", reference));
    }

    private static ObjectC3Type entity(MultiTenancyType multiTenancyType) {
        return new ObjectC3Type().setName("Provider")
                                 .setNamespace("org.kinotic.sample")
                                 .addDecorator(new EntityDecorator().setMultiTenancyType(multiTenancyType))
                                 .addProperty("id", new StringC3Type(), List.<C3Decorator>of(new IdDecorator()));
    }

    private static ObjectC3Type providerSchema() {
        return entity(MultiTenancyType.NONE).addProperty("label", new StringC3Type())
                                            .addProperty("apiKey", new StringC3Type(), List.of(new SecretDecorator()));
    }

    private EntityDefinition publish(ObjectC3Type schema) throws Exception {
        return await(runAsOrganization(() -> testDataService.createEntityDefinition("Provider_" + suffix(), schema)));
    }

    private void redefine(EntityDefinition definition, ObjectC3Type schema) throws Exception {
        await(runAsOrganization(() -> redefining(definition, schema)));
    }

    private Future<EntityDefinition> redefining(EntityDefinition definition, ObjectC3Type schema) {
        return entityDefinitionService.findById(definition.getId())
                                      .compose(current -> entityDefinitionService.save(current.setSchema(schema)));
    }

    private void assertRedefinitionRefused(String reason, EntityDefinition definition, ObjectC3Type schema) {
        Throwable refused = failure(() -> redefining(definition, schema));
        assertTrue(refused.getMessage().contains(reason), refused.toString());
    }

    private void assertRefused(String reason, ObjectC3Type schema) {
        Throwable refused = failure(() -> testDataService.createEntityDefinition("Provider_" + suffix(), schema));
        assertTrue(refused.getMessage().contains(reason), refused.toString());
    }

    /** What the secret storage holds for a reference in a document, or null when it holds nothing. */
    private String secret(EntityDefinition definition, String documentId, String reference) throws Exception {
        return await(secretStorageService.getSecret("entity:" + definition.getId(), documentId + ":" + reference));
    }

    private JsonNode stored(EntityDefinition definition, String documentId) throws Exception {
        return objectMapper.valueToTree(esAsyncClient.get(b -> b.index(definition.getItemIndex()).id(documentId), Map.class).get().source());
    }

    private JsonNode find(EntityDefinition definition, EntityContext context, String id) throws Exception {
        return objectMapper.readTree(await(runAsOrganization(() -> entitiesService.findById(definition.getId(), id, RawJson.class, context))).data());
    }

    private JsonNode save(EntityDefinition definition, EntityContext context, Map<String, ?> entity) throws Exception {
        return objectMapper.readTree(await(runAsOrganization(() -> saving(definition, context, entity))).data());
    }

    private Future<RawJson> saving(EntityDefinition definition, EntityContext context, Map<String, ?> entity) {
        return entitiesService.save(definition.getId(), buffer(entity), context);
    }

    private JsonNode update(EntityDefinition definition, EntityContext context, Map<String, ?> entity) throws Exception {
        return objectMapper.readTree(await(runAsOrganization(() -> entitiesService.update(definition.getId(), buffer(entity), context))).data());
    }

    private TokenBuffer buffer(Object value) {
        TokenBuffer buffer = new TokenBuffer(objectMapper._serializationContext(), false);
        buffer.writePOJO(value);
        return buffer;
    }

    private Throwable failure(Supplier<Future<?>> call) {
        return assertThrows(ExecutionException.class, () -> await(runAsOrganization(call::get))).getCause();
    }
}
