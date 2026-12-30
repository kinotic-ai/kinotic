

package org.kinotic.test.tests.core.entity;

import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import co.elastic.clients.elasticsearch.indices.DataStreamVisibility;
import io.vertx.core.Future;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.idl.api.converter.C3ConversionException;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.persistence.internal.api.services.EntitiesService;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.NamedQueriesDefinitionService;
import org.kinotic.persistence.internal.api.model.DefaultEntityContext;
import org.kinotic.test.support.sample.Person;
import org.kinotic.test.support.sample.TestDataService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.util.TokenBuffer;

import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

// FIXME: Migrate to E2E tests
@SpringBootTest
public class EntityDefinitionCrudTests extends KinoticTestBase {

	@Autowired
	private EntityDefinitionService entityDefinitionService;
	@Autowired
	private TestDataService testDataService;
	@Autowired
	private EntitiesService entitiesService;
	@Autowired
	private CrudServiceTemplate crudServiceTemplate;
	@Autowired
	private NamedQueriesDefinitionService namedQueriesDefinitionService;
	@Autowired
	private ElasticsearchAsyncClient asyncClient;
	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	public void createSampleProject() throws Exception {
		await(runAsOrganization(() -> testDataService.createSampleProjectIfNotExist()));
	}

	@Test
	public void createPublishAndDeleteStructure() throws Exception {

		Thread.sleep(2000);

		EntityDefinition entityDefinition = new EntityDefinition();
		entityDefinition.setName("PersonWat")
						.setOrganizationId(TEST_ORG_ID)
						.setApplicationId(TEST_APP_ID)
						.setProjectId(TestDataService.SAMPLE_PROJECT_ID)
						.setDescription("Defines a Person")
						.setSchema(testDataService.createPersonSchema(MultiTenancyType.NONE, false));

		Future<EntityDefinition> future = runAsOrganization(() -> entityDefinitionService.create(entityDefinition));

		StepVerifier.create(Mono.fromCompletionStage(future.toCompletionStage()))
					.expectNextMatches(savedStructure -> {
						Assertions.assertNotNull(savedStructure.getId());
						Assertions.assertNotNull(savedStructure.getCreated());
						Assertions.assertNotNull(savedStructure.getUpdated());
						Assertions.assertEquals(entityDefinition.getName(), savedStructure.getName());
						Assertions.assertEquals(entityDefinition.getDescription(), savedStructure.getDescription());
						Assertions.assertEquals(entityDefinition.getSchema(), savedStructure.getSchema());
						return true;
					})
					.expectComplete()
					.verify();

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entityDefinitionService.publish(future.await().getId())).toCompletionStage()))
					.expectComplete()
					.verify();

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entityDefinitionService.unPublish(future.await().getId())).toCompletionStage()))
					.expectComplete()
					.verify();

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entityDefinitionService.deleteById(future.await().getId())).toCompletionStage()))
					.expectComplete()
					.verify();
	}

	@Test
	public void unPublishCompletesWhenTheIndexIsAlreadyGone() throws Exception {
		EntityDefinition entityDefinition = new EntityDefinition();
		entityDefinition.setName("PersonGone")
						.setOrganizationId(TEST_ORG_ID)
						.setApplicationId(TEST_APP_ID)
						.setProjectId(TestDataService.SAMPLE_PROJECT_ID)
						.setDescription("Defines a Person")
						.setSchema(testDataService.createPersonSchema(MultiTenancyType.NONE, false));
		EntityDefinition published = await(runAsOrganization(() -> entityDefinitionService.create(entityDefinition)));
		await(runAsOrganization(() -> entityDefinitionService.publish(published.getId())));

		// what an unpublish leaves when it fails after removing the index: a published definition with no index
		await(crudServiceTemplate.deleteIndex(published.getItemIndex()));

		await(runAsOrganization(() -> entityDefinitionService.unPublish(published.getId())));
		Assertions.assertFalse(await(runAsOrganization(() -> entityDefinitionService.findById(published.getId()))).isPublished());
		await(runAsOrganization(() -> entityDefinitionService.deleteById(published.getId())));
		// a delete of one that is already gone, as two deletes of its project or application reaching it make, completes
		await(runAsOrganization(() -> entityDefinitionService.deleteById(published.getId())));
		await(runAsOrganization(() -> namedQueriesDefinitionService.deleteById(published.getId())));
	}

	@Test
	public void deletingADefinitionRemovesTheStorageLeftUnderItsName() throws Exception {
		Supplier<EntityDefinition> definition = () -> new EntityDefinition()
				.setName("PersonHalfPublished")
				.setOrganizationId(TEST_ORG_ID)
				.setApplicationId(TEST_APP_ID)
				.setProjectId(TestDataService.SAMPLE_PROJECT_ID)
				.setDescription("Defines a Person")
				.setSchema(testDataService.createPersonSchema(MultiTenancyType.NONE, false));

		// what a publish leaves when it fails after creating the index: an unpublished definition with an index
		EntityDefinition withIndex = await(runAsOrganization(() -> entityDefinitionService.create(definition.get())));
		String itemIndex = withIndex.getItemIndex();
		await(crudServiceTemplate.createIndex(itemIndex, true, 1, 0, null));
		await(runAsOrganization(() -> entityDefinitionService.deleteById(withIndex.getId())));
		Assertions.assertFalse(asyncClient.indices().exists(e -> e.index(itemIndex)).get().value());

		// a data stream, which is what a definition that was a stream when it was published left, although the
		// definition as it is now stored is none
		EntityDefinition withStream = await(runAsOrganization(() -> entityDefinitionService.create(definition.get())));
		await(crudServiceTemplate.createIndexTemplate(itemIndex + "_tpl", itemIndex + "*",
													  DataStreamVisibility.of(b -> b.allowCustomRouting(false)), 1, 0, null));
		await(crudServiceTemplate.createDataStream(itemIndex));
		await(runAsOrganization(() -> entityDefinitionService.deleteById(withStream.getId())));
		Assertions.assertFalse(asyncClient.indices().exists(e -> e.index(itemIndex)).get().value());

		// publishing creates the index and its template's name is free again
		EntityDefinition again = await(runAsOrganization(() -> entityDefinitionService.create(definition.get())));
		await(runAsOrganization(() -> entityDefinitionService.publish(again.getId())));
		await(runAsOrganization(() -> entityDefinitionService.unPublish(again.getId())));
		await(runAsOrganization(() -> entityDefinitionService.deleteById(again.getId())));
	}

	@Test
	public void aSaveToAnIndexThatWasDeletedFailsAndLeavesItDeleted() throws Exception {
		EntityDefinition entityDefinition = new EntityDefinition();
		entityDefinition.setName("PersonStale")
						.setOrganizationId(TEST_ORG_ID)
						.setApplicationId(TEST_APP_ID)
						.setProjectId(TestDataService.SAMPLE_PROJECT_ID)
						.setDescription("Defines a Person")
						.setSchema(testDataService.createPersonSchema(MultiTenancyType.NONE, false));
		EntityDefinition published = await(runAsOrganization(() -> entityDefinitionService.create(entityDefinition)));
		await(runAsOrganization(() -> entityDefinitionService.publish(published.getId())));
		DefaultEntityContext context = new DefaultEntityContext(applicationParticipant());
		Person person = await(testDataService.createTestPerson());

		// the save caches the entity's service, which a node that missed the definition's eviction goes on using
		await(runAsOrganization(() -> entitiesService.save(published.getId(), buffer(person), context)));
		await(crudServiceTemplate.deleteIndex(published.getItemIndex()));

		Assertions.assertThrows(ExecutionException.class,
								() -> await(runAsOrganization(() -> entitiesService.save(published.getId(), buffer(person), context))));
		Assertions.assertFalse(asyncClient.indices().exists(e -> e.index(published.getItemIndex())).get().value());

		await(runAsOrganization(() -> entityDefinitionService.unPublish(published.getId())));
		await(runAsOrganization(() -> entityDefinitionService.deleteById(published.getId())));
	}

	private TokenBuffer buffer(Object value) {
		TokenBuffer buffer = new TokenBuffer(objectMapper._serializationContext(), false);
		buffer.writePOJO(value);
		return buffer;
	}

	@Test
	public void tryOperationsOnPublishedStructure() throws Exception{
		EntityDefinition entityDefinition = new EntityDefinition();
		entityDefinition.setName("PersonBum")
						.setOrganizationId(TEST_ORG_ID)
						.setApplicationId(TEST_APP_ID)
						.setProjectId(TestDataService.SAMPLE_PROJECT_ID)
						.setDescription("Defines a Person")
						.setSchema(testDataService.createPersonSchema(MultiTenancyType.NONE, false));

		Future<EntityDefinition> future = runAsOrganization(() -> entityDefinitionService.create(entityDefinition));

		StepVerifier.create(Mono.fromCompletionStage(future.toCompletionStage()))
					.expectNextMatches(savedStructure -> {
						Assertions.assertNotNull(savedStructure.getId());
						Assertions.assertNotNull(savedStructure.getCreated());
						Assertions.assertNotNull(savedStructure.getUpdated());
						Assertions.assertEquals(entityDefinition.getName(), savedStructure.getName());
						Assertions.assertEquals(entityDefinition.getDescription(), savedStructure.getDescription());
						Assertions.assertEquals(entityDefinition.getSchema(), savedStructure.getSchema());
						return true;
					})
					.expectComplete()
					.verify();

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entityDefinitionService.publish(future.await().getId())).toCompletionStage()))
					.expectComplete()
					.verify();

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entityDefinitionService.deleteById(future.await().getId())).toCompletionStage()))
					.expectError(IllegalStateException.class)
					.verify();

		// TODO: add rename name and application operations
	}

	@Test
	public void createStructureInvalidField(){
		EntityDefinition entityDefinition = new EntityDefinition();
		entityDefinition.setName("PersonStupid")
						.setOrganizationId(TEST_ORG_ID)
						.setApplicationId(TEST_APP_ID)
						.setProjectId(TestDataService.SAMPLE_PROJECT_ID)
						.setDescription("Defines a Person")
						.setSchema(testDataService.createPersonSchema(MultiTenancyType.NONE, true));

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entityDefinitionService.create(entityDefinition)).toCompletionStage()))
					.expectError(C3ConversionException.class)
					.verify();
	}

	@Test
	public void createStructureWithSameNameError() throws Exception {
		EntityDefinition entityDefinition = new EntityDefinition();
		entityDefinition.setName("PersonHomer")
						.setOrganizationId(TEST_ORG_ID)
						.setApplicationId(TEST_APP_ID)
						.setProjectId(TestDataService.SAMPLE_PROJECT_ID)
						.setDescription("Defines a Person")
						.setSchema(testDataService.createPersonSchema(MultiTenancyType.NONE, false));

		Future<EntityDefinition> future = runAsOrganization(() -> entityDefinitionService.create(entityDefinition));

		StepVerifier.create(Mono.fromCompletionStage(future.toCompletionStage()))
					.expectNextMatches(savedStructure -> {
						Assertions.assertNotNull(savedStructure.getId());
						Assertions.assertNotNull(savedStructure.getCreated());
						Assertions.assertNotNull(savedStructure.getUpdated());
						Assertions.assertEquals(entityDefinition.getName(), savedStructure.getName());
						Assertions.assertEquals(entityDefinition.getDescription(), savedStructure.getDescription());
						Assertions.assertEquals(entityDefinition.getSchema(), savedStructure.getSchema());
						return true;
					})
					.expectComplete()
					.verify();

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entityDefinitionService.create(entityDefinition)).toCompletionStage()))
					.expectError(IllegalArgumentException.class)
					.verify();

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entityDefinitionService.deleteById(future.await().getId())).toCompletionStage()))
					.expectComplete()
					.verify();
	}

	@Test
	public void tryOperationOnNotPublishedStructure() throws Exception {
		EntityDefinition entityDefinition = new EntityDefinition();
		entityDefinition.setName("PersonStoned")
						.setOrganizationId(TEST_ORG_ID)
						.setApplicationId(TEST_APP_ID)
						.setProjectId(TestDataService.SAMPLE_PROJECT_ID)
						.setDescription("Defines a Person")
						.setSchema(testDataService.createPersonSchema(MultiTenancyType.NONE, false));

		Future<EntityDefinition> future = runAsOrganization(() -> entityDefinitionService.create(entityDefinition));

		StepVerifier.create(Mono.fromCompletionStage(future.toCompletionStage()))
					.expectNextMatches(savedStructure -> {
						Assertions.assertNotNull(savedStructure.getId());
						Assertions.assertNotNull(savedStructure.getCreated());
						Assertions.assertNotNull(savedStructure.getUpdated());
						Assertions.assertEquals(entityDefinition.getName(), savedStructure.getName());
						Assertions.assertEquals(entityDefinition.getDescription(), savedStructure.getDescription());
						Assertions.assertEquals(entityDefinition.getSchema(), savedStructure.getSchema());
						return true;
					})
					.expectComplete()
					.verify();

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entitiesService.count(future.await().getId(), new DefaultEntityContext(applicationParticipant()))).toCompletionStage()))
					.expectError(IllegalArgumentException.class)
					.verify();

		StepVerifier.create(Mono.fromCompletionStage(runAsOrganization(() -> entityDefinitionService.deleteById(future.await().getId())).toCompletionStage()))
					.expectComplete()
					.verify();
	}
}
