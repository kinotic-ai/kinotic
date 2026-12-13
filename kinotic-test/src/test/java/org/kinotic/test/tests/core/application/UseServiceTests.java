package org.kinotic.test.tests.core.application;

import io.vertx.core.Future;
import io.vertx.core.http.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Resource;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.domain.api.model.use.UseConversation;
import org.kinotic.app.api.model.use.UseEvent;
import org.kinotic.app.api.model.use.UseEventType;
import org.kinotic.domain.api.model.use.UseMessage;
import org.kinotic.domain.api.model.use.UseMessageRole;
import org.kinotic.domain.api.model.use.UsePreference;
import org.kinotic.app.api.services.UseService;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.llm.LlmConfiguration;
import org.kinotic.domain.api.model.llm.LlmProviderType;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.management.api.model.Project;
import org.kinotic.domain.api.model.security.identity.ApplicationParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultApplicationParticipant;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.management.api.services.ApplicationService;
import org.kinotic.management.api.services.EntityDefinitionService;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.services.security.ApplicationAccessService;
import org.kinotic.system.api.services.LlmConfigurationService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.sample.TestDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies a chat turn of the User Specific Experience against a model served over the OpenAI wire format by this
 * test: the turn streams the model's reply and records it in the user's conversation, a tool the model calls is run
 * and its answer sent back to the model, the entities it lists are the ones its user reads, a conversation is its
 * owner's alone, and an application that does not offer the experience refuses every call.
 */
@SpringBootTest
public class UseServiceTests extends KinoticTestBase {

    // the configuration the User Specific Experience reads its model from
    private static final String LLM_CONFIGURATION_NAME = "user-specific-experience";
    private static final String REPLY = "You have three late orders.";
    // a message the served model answers by calling the savePreference tool
    private static final String REMEMBER = "Remember that I want dates day first";
    // a message the served model answers by calling the findEntities tool
    private static final String LIST_ENTITIES = "Which records may I look at?";
    private static final String ENTITIES_SERVICE = DomainUtil.APP_API_ZONE + "~org.kinotic.persistence.api.services.JsonEntitiesRepository";

    @Autowired
    private UseService useService;
    @Autowired
    private ApplicationService applicationService;
    @Autowired
    private LlmConfigurationService llmConfigurations;
    @Autowired
    private ProjectService projectService;
    @Autowired
    private EntityDefinitionService entityDefinitionService;
    @Autowired
    private ApplicationAccessService access;
    @Autowired
    private ParticipantIdentityService identityService;
    @Autowired
    private TestDataService testData;

    private HttpServer model;
    // every chat completion the served model was asked for, as its body
    private final List<String> completions = new CopyOnWriteArrayList<>();

    @BeforeEach
    public void serveModel() throws Exception {
        // answers a chat completion with REPLY, streamed in two chunks, except REMEMBER and LIST_ENTITIES, which it
        // answers with a call of savePreference and of findEntities until the completion carries the tool's answer
        completions.clear();
        model = await(vertx.createHttpServer()
                           .requestHandler(request -> request.body().onSuccess(body -> {
                               String completion = body.toString();
                               completions.add(completion);
                               boolean answered = completion.contains("tool_call_id");
                               String chunks;
                               if (completion.contains(REMEMBER) && !answered) {
                                   chunks = toolCallChunk("savePreference", "{\\\"text\\\":\\\"Dates day first\\\"}")
                                            + chunk(null, "tool_calls");
                               } else if (completion.contains(LIST_ENTITIES) && !answered) {
                                   chunks = toolCallChunk("findEntities", "{}") + chunk(null, "tool_calls");
                               } else {
                                   chunks = chunk("You have three ", null) + chunk("late orders.", null) + chunk(null, "stop");
                               }
                               request.response().putHeader("Content-Type", "text/event-stream").end(chunks + "data: [DONE]\n\n");
                           }))
                           .listen(0, "localhost"));
        LlmConfiguration existing = await(llmConfigurations.findByName(LLM_CONFIGURATION_NAME));
        LlmConfiguration configuration = existing != null ? existing : new LlmConfiguration().setName(LLM_CONFIGURATION_NAME);
        await(llmConfigurations.save(configuration.setProvider(LlmProviderType.OPENAI)
                                                  .setModel("test-model")
                                                  .setEndpoint("http://localhost:" + model.actualPort() + "/v1"),
                                     "sk-test-" + suffix()));
    }

    @AfterEach
    public void stopModel() throws Exception {
        await(model.close());
    }

    @Test
    public void aTurnStreamsTheReplyAndRecordsItInTheConversation() throws Exception {
        ApplicationParticipant user = user(application(true), "user-" + suffix());
        UseConversation conversation = await(runAs(user, useService::createConversation));

        List<UseEvent> events = turn(user, () -> useService.chat(conversation.getId(), "Which orders are late?"));

        assertTrue(events.stream().allMatch(event -> event.getType() == UseEventType.TEXT), describe(events));
        assertEquals(REPLY, events.stream().map(UseEvent::getText).collect(Collectors.joining()));
        UseConversation stored = await(runAs(user, () -> useService.findConversation(conversation.getId())));
        assertEquals("Which orders are late?", stored.getTitle());
        assertEquals(List.of(UseMessageRole.USER, UseMessageRole.ASSISTANT),
                     stored.getMessages().stream().map(UseMessage::getRole).toList());
        assertEquals(REPLY, stored.getMessages().getLast().getText());
        // the turn is over, so following it completes at once
        assertTrue(turn(user, () -> useService.followRunningTurn(conversation.getId())).isEmpty());
    }

    @Test
    public void aToolTheModelCallsIsRunAndAnsweredToTheModel() throws Exception {
        ApplicationParticipant user = user(application(true), "user-" + suffix());
        UseConversation conversation = await(runAs(user, useService::createConversation));

        List<UseEvent> events = turn(user, () -> useService.chat(conversation.getId(), REMEMBER));

        assertEquals(UseEventType.PROGRESS, events.getFirst().getType(), describe(events));
        assertEquals(REPLY, events.stream().filter(event -> event.getType() == UseEventType.TEXT)
                                  .map(UseEvent::getText).collect(Collectors.joining()));
        assertEquals(List.of("Dates day first"),
                     await(runAs(user, useService::findPreferences)).stream().map(UsePreference::getText).toList());
    }

    @Test
    public void theEntitiesTheAssistantListsAreTheOnesItsUserReads() throws Exception {
        String applicationId = application(true);
        EntityDefinition invoice = entity(applicationId, "Invoice");
        EntityDefinition salary = entity(applicationId, "Salary");
        String tenantId = createTenant(applicationId);
        ApplicationParticipantIdentity identity = new ApplicationParticipantIdentity();
        identity.setEmail("reader-" + suffix() + "@kinotic.test");
        identity.setDisplayName("Reader");
        identity.setOrganizationId(TEST_ORG_ID);
        identity.setApplicationId(applicationId);
        identity.setTenantId(tenantId);
        ApplicationParticipantIdentity reader = await(identityService.createUser(identity, "Reader-1"));
        ApplicationParticipant user = new DefaultApplicationParticipant(reader.getId(), TEST_ORG_ID, applicationId, tenantId,
                                                                        Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                                               ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                                        List.of("USER"));
        await(runAsOrganization(() -> access.grant(applicationId, new Subject(SubjectType.USER, reader.getId()),
                                                   AuthzNameUtil.roleId(AuthzConstants.ENTITY_DEFINITION_TYPE, AuthzConstants.VIEWER),
                                                   new Resource(AuthzConstants.TENANT_DEFINITION_TYPE,
                                                                AuthzNameUtil.tenantDefinitionId(invoice.getId(), tenantId)))));
        assertTrue(awaitUntil(() -> admitted(ENTITIES_SERVICE, "findById", user, List.of(invoice.getId(), "row-1"))),
                   "the viewer was never admitted to the invoices");
        UseConversation conversation = await(runAs(user, useService::createConversation));

        turn(user, () -> useService.chat(conversation.getId(), LIST_ENTITIES));

        // the completion that carries the tool's answer back to the model
        String answered = completions.stream().filter(completion -> completion.contains("tool_call_id")).findFirst().orElseThrow();
        assertTrue(answered.contains(invoice.getId()), answered);
        assertFalse(answered.contains(salary.getId()), answered);
    }

    @Test
    public void aConversationIsItsOwnersAlone() throws Exception {
        String applicationId = application(true);
        ApplicationParticipant owner = user(applicationId, "owner-" + suffix());
        ApplicationParticipant other = user(applicationId, "other-" + suffix());
        UseConversation conversation = await(runAs(owner, useService::createConversation));

        assertThrows(ExecutionException.class,
                     () -> await(runAs(other, () -> useService.findConversation(conversation.getId()))));
        assertThrows(ExecutionException.class,
                     () -> await(runAs(other, () -> useService.deleteConversation(conversation.getId()))));
        List<UseEvent> events = turn(other, () -> useService.chat(conversation.getId(), "Which orders are late?"));
        assertEquals(List.of(UseEventType.ERROR), events.stream().map(UseEvent::getType).toList());
        assertTrue(await(runAs(other, () -> useService.findConversations(Pageable.ofSize(10)))).getContent().isEmpty());
        assertEquals(List.of(conversation.getId()),
                     await(runAs(owner, () -> useService.findConversations(Pageable.ofSize(10))))
                             .getContent().stream().map(UseConversation::getId).toList());
        // the owner's conversation took no message from the other user
        assertTrue(await(runAs(owner, () -> useService.findConversation(conversation.getId()))).getMessages().isEmpty());
    }

    @Test
    public void aPreferenceIsItsOwnersAlone() throws Exception {
        String applicationId = application(true);
        ApplicationParticipant owner = user(applicationId, "owner-" + suffix());
        ApplicationParticipant other = user(applicationId, "other-" + suffix());

        UsePreference saved = await(runAs(owner, () -> useService.savePreference(" Show dates as day, month, year ")));

        assertEquals("Show dates as day, month, year", saved.getText());
        assertEquals(List.of(saved.getId()),
                     await(runAs(owner, useService::findPreferences)).stream().map(UsePreference::getId).toList());
        assertTrue(await(runAs(other, useService::findPreferences)).isEmpty());
        assertThrows(ExecutionException.class,
                     () -> await(runAs(other, () -> useService.deletePreference(saved.getId()))));
        await(runAs(owner, () -> useService.deletePreference(saved.getId())));
        assertTrue(await(runAs(owner, useService::findPreferences)).isEmpty());
    }

    @Test
    public void anApplicationThatDoesNotOfferUseRefusesEveryCall() throws Exception {
        ApplicationParticipant user = user(application(false), "user-" + suffix());

        ExecutionException refused = assertThrows(ExecutionException.class,
                                                  () -> await(runAs(user, useService::createConversation)));
        assertTrue(refused.getCause().getMessage().contains("does not offer"), refused.getCause().getMessage());
        List<UseEvent> events = turn(user, () -> useService.chat("any", "Which orders are late?"));
        assertEquals(List.of(UseEventType.ERROR), events.stream().map(UseEvent::getType).toList());
    }

    private String application(boolean useEnabled) throws Exception {
        Application application = new Application("experience-app-" + suffix(), "User Specific Experience application")
                .setUseEnabled(useEnabled);
        application.setOrganizationId(TEST_ORG_ID);
        return await(runAsOrganization(() -> applicationService.createSync(application))).getId();
    }

    // a published entity of the application, in a project of its own
    private EntityDefinition entity(String applicationId, String name) throws Exception {
        Project project = new Project();
        project.setName(name.toLowerCase() + "-" + suffix());
        project.setOrganizationId(TEST_ORG_ID);
        project.setApplicationId(applicationId);
        Project created = await(runAsOrganization(() -> projectService.createProjectIfNotExist(project)));
        EntityDefinition definition = new EntityDefinition();
        definition.setName(name);
        definition.setOrganizationId(TEST_ORG_ID);
        definition.setApplicationId(applicationId);
        definition.setProjectId(created.getId());
        definition.setDescription("Defines a " + name);
        definition.setSchema(testData.createCarSchema(MultiTenancyType.SHARED));
        return await(runAsOrganization(() -> entityDefinitionService.create(definition)
                                                                    .compose(saved -> entityDefinitionService.publish(saved.getId()).map(saved))));
    }

    private static ApplicationParticipant user(String applicationId, String id) {
        return new DefaultApplicationParticipant(id, TEST_ORG_ID, applicationId, "tenant-" + id,
                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                        ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                 List.of("USER"));
    }

    // the events of the turn the call returns, made as the user, once its stream has completed
    private List<UseEvent> turn(ApplicationParticipant user, Supplier<Flux<UseEvent>> call) throws Exception {
        CompletableFuture<List<UseEvent>> events =
                await(runAs(user, () -> Future.succeededFuture(call.get().collectList().toFuture())));
        return events.get(60, TimeUnit.SECONDS);
    }

    // one chat completion chunk of the OpenAI streaming wire format
    private static String chunk(String content, String finishReason) {
        String delta = content != null ? "{\"role\":\"assistant\",\"content\":\"" + content + "\"}" : "{}";
        String finish = finishReason != null ? "\"" + finishReason + "\"" : "null";
        return "data: {\"id\":\"chatcmpl-test\",\"object\":\"chat.completion.chunk\",\"created\":1,\"model\":\"test-model\","
               + "\"choices\":[{\"index\":0,\"delta\":" + delta + ",\"finish_reason\":" + finish + "}]}\n\n";
    }

    // one chat completion chunk in which the model calls a function with the arguments, given as escaped JSON
    private static String toolCallChunk(String function, String escapedArguments) {
        return "data: {\"id\":\"chatcmpl-test\",\"object\":\"chat.completion.chunk\",\"created\":1,\"model\":\"test-model\","
               + "\"choices\":[{\"index\":0,\"delta\":{\"role\":\"assistant\",\"tool_calls\":[{\"index\":0,\"id\":\"call_1\","
               + "\"type\":\"function\",\"function\":{\"name\":\"" + function + "\",\"arguments\":\"" + escapedArguments
               + "\"}}]},\"finish_reason\":null}]}\n\n";
    }

    private static String describe(List<UseEvent> events) {
        return events.stream().map(event -> event.getType() + ":" + event.getText()).collect(Collectors.joining(", "));
    }
}
