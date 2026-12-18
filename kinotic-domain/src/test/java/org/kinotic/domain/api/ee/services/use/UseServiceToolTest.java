package org.kinotic.domain.api.ee.services.use;

import io.opentelemetry.api.OpenTelemetry;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.ee.exceptions.UseTurnPausedException;
import org.kinotic.domain.api.model.use.UseApproval;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
import org.kinotic.domain.api.model.use.UseToolFailure;
import org.kinotic.domain.api.model.use.UseTranscriptEntry;
import org.kinotic.domain.api.model.use.UseTurnOutcome;
import org.kinotic.core.api.directory.McpToolAnnotations;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.domain.api.model.McpCallToolResult;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.services.McpToolDispatcher;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers when {@link UseServiceTool} calls its function: a function hinted read-only is called at once, and
 * any other only after the turn's user approves it, with the call pending until then; a turn that confirms no
 * changes asks only before a function that may remove something. Every call is dispatched as the turn's participant,
 * and recorded with its turn. Also covers the input schema the tool gives the assistant, which states each type an
 * argument refers to in the argument's own place.
 */
class UseServiceToolTest {

    private static final String ORGANIZATION = "acme";
    private static final String APPLICATION = "orders";
    private static final String TOOL_NAME = "tool1";
    private static final String ARGUMENTS = "{\"id\":\"42\"}";

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final ServiceDirectory serviceDirectory = mock(ServiceDirectory.class);
    private final McpToolDispatcher toolDispatcher = mock(McpToolDispatcher.class);
    private final ApplicationParticipant participant = participant();
    private final Vertx vertx = Vertx.vertx();
    private final UseTurn turn = new UseTurn(participant, "conversation1",
                                              new UseTelemetry(OpenTelemetry.noop().getTracer("test"),
                                                               OpenTelemetry.noop().getMeter("test").counterBuilder("tokens").build()),
                                              vertx);
    private final List<UseEvent> events = new CopyOnWriteArrayList<>();

    UseServiceToolTest() {
        turn.toolEvents().subscribe(events::add);
        when(toolDispatcher.dispatch(any(), any(), any())).thenReturn(Future.succeededFuture(McpCallToolResult.text("\"done\"")));
    }

    @AfterEach
    void closeVertx() {
        vertx.close();
    }

    @Test
    void callsAReadOnlyFunctionAtOnceAsTheTurnsParticipant() throws Exception {
        String result = tool(new McpToolAnnotations().setReadOnlyHint(true)).call(ARGUMENTS, turn).toCompletionStage()
                                                                            .toCompletableFuture().get(10, TimeUnit.SECONDS);

        assertEquals("\"done\"", result);
        verify(toolDispatcher).dispatch(any(), any(ObjectNode.class), org.mockito.ArgumentMatchers.same(participant));
        assertEquals(List.of(UseEventType.PROGRESS), events.stream().map(UseEvent::getType).toList());
    }

    @Test
    void endsTheTurnAtAChangingFunctionAndCallsItOnceTheUserApproves() throws Exception {
        UseServiceTool tool = tool(new McpToolAnnotations().setDestructiveHint(true));

        UseApproval approval = pausedAt(tool.call(ARGUMENTS, turn));
        verify(toolDispatcher, never()).dispatch(any(), any(), any());
        assertEquals(TOOL_NAME, approval.getTool());
        assertEquals("Order Service: Delete Order", approval.getTitle());
        assertEquals(ARGUMENTS, approval.getArguments());
        assertTrue(approval.isDestructive());
        assertTrue(turn.steps().isEmpty());

        turn.carryOnFrom(approval, true);

        assertEquals("\"done\"", tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS));
        verify(toolDispatcher).dispatch(any(), any(ObjectNode.class), org.mockito.ArgumentMatchers.same(participant));
    }

    @Test
    void asksBeforeAFunctionThatCarriesNoHint() {
        assertFalse(pausedAt(tool(new McpToolAnnotations()).call(ARGUMENTS, turn)).isDestructive());
    }

    @Test
    void asksBeforeAFunctionThatStoppedBeingReadOnlySinceItWasListed() {
        UseServiceTool tool = tool(new McpToolAnnotations().setReadOnlyHint(true));
        when(serviceDirectory.findMcpToolByName(TOOL_NAME, ORGANIZATION, APPLICATION))
                .thenReturn(Future.succeededFuture(definition(new McpToolAnnotations().setDestructiveHint(true))));

        assertTrue(pausedAt(tool.call(ARGUMENTS, turn)).isDestructive());
        verify(toolDispatcher, never()).dispatch(any(), any(), any());
    }

    @Test
    void neverCallsAFunctionTheUserDeclines() throws Exception {
        UseServiceTool tool = tool(new McpToolAnnotations());

        turn.carryOnFrom(pausedAt(tool.call(ARGUMENTS, turn)), false);
        String result = tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);

        assertTrue(result.startsWith("The user declined"));
        verify(toolDispatcher, never()).dispatch(any(), any(), any());
    }

    @Test
    void neverCallsADeclinedFunctionThatBecameReadOnlyWhileItWaited() throws Exception {
        UseServiceTool tool = tool(new McpToolAnnotations());
        UseApproval approval = pausedAt(tool.call(ARGUMENTS, turn));
        when(serviceDirectory.findMcpToolByName(TOOL_NAME, ORGANIZATION, APPLICATION))
                .thenReturn(Future.succeededFuture(definition(new McpToolAnnotations().setReadOnlyHint(true))));

        turn.carryOnFrom(approval, false);
        String result = tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);

        assertTrue(result.startsWith("The user declined"));
        verify(toolDispatcher, never()).dispatch(any(), any(), any());
    }

    @Test
    void aDecisionAnswersTheOneCallItWasMadeOn() throws Exception {
        UseServiceTool tool = tool(new McpToolAnnotations());
        UseApproval approval = pausedAt(tool.call(ARGUMENTS, turn));

        // a call with other arguments is another action
        turn.carryOnFrom(approval, true);
        pausedAt(tool.call("{\"id\":\"another\"}", turn));
        tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);
        // and the same call made again asks again
        pausedAt(tool.call(ARGUMENTS, turn));

        verify(toolDispatcher).dispatch(any(), any(), any());
    }

    @Test
    void callsAFunctionThatCreatesOrReplacesAtOnceInATurnThatConfirmsNoChanges() throws Exception {
        turn.setConfirmingChanges(false);

        String created = tool(new McpToolAnnotations(), "createOrder").call(ARGUMENTS, turn).toCompletionStage()
                                                                      .toCompletableFuture().get(10, TimeUnit.SECONDS);
        String saved = tool(new McpToolAnnotations().setDestructiveHint(true), "saveOrder").call(ARGUMENTS, turn).toCompletionStage()
                                                                                           .toCompletableFuture().get(10, TimeUnit.SECONDS);

        assertEquals("\"done\"", created);
        assertEquals("\"done\"", saved);
        assertEquals(List.of(UseEventType.PROGRESS, UseEventType.PROGRESS), events.stream().map(UseEvent::getType).toList());
    }

    @Test
    void aFailedCallIsRecordedInFullWithWhetherALaterCallOfTheToolWorked() throws Exception {
        String refusal = "Order 42 is locked\n" + "x".repeat(1_000);
        when(toolDispatcher.dispatch(any(), any(), any())).thenReturn(Future.succeededFuture(McpCallToolResult.error(refusal)),
                                                                      Future.succeededFuture(McpCallToolResult.text("\"done\"")));
        UseServiceTool tool = tool(new McpToolAnnotations().setReadOnlyHint(true));

        tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);

        UseToolFailure failure = turn.record(UseTurnOutcome.ANSWERED).getFailures().getFirst();
        assertEquals(TOOL_NAME, failure.getTool());
        assertEquals("Order Service: Delete Order", failure.getTitle());
        assertEquals("The function failed: Order 42 is locked", failure.getError());
        assertFalse(failure.isRecovered());
        // the transcript keeps the whole answer, and the step its start
        UseTranscriptEntry call = turn.transcript().getFirst();
        assertEquals(ARGUMENTS, call.getInput());
        assertEquals("The function failed: " + refusal, call.getResult());
        assertTrue(call.isFailed());
        assertEquals(600, turn.steps().getFirst().getResult().length());

        tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);

        assertEquals(List.of(true), turn.record(UseTurnOutcome.ANSWERED).getFailures().stream().map(UseToolFailure::isRecovered).toList());
    }

    @Test
    void asksBeforeAFunctionThatMayRemoveInATurnThatConfirmsNoChanges() {
        turn.setConfirmingChanges(false);

        // one names a removal, the other is destructive under a name that says nothing of how
        for (String functionName : List.of("deleteOrder", "moveOrders")) {
            pausedAt(tool(new McpToolAnnotations().setDestructiveHint(true), functionName).call(ARGUMENTS, turn));
            verify(toolDispatcher, never()).dispatch(any(), any(), any());
        }
    }

    // a tool whose function the directory resolves, at call time, with the annotations
    @Test
    void statesEachReferencedTypeInTheArgumentThatRefersToIt() {
        String inputSchema = toolWithInputSchema("""
                {"type": "object",
                 "properties": {"applicationId": {"type": "string"},
                                "pageable": {"$ref": "#/$defs/Pageable", "description": "The page to return"}},
                 "required": ["applicationId"],
                 "$defs": {"Order": {"type": "object", "properties": {"property": {"type": "string"}}},
                           "Pageable": {"type": "object",
                                        "properties": {"pageSize": {"type": "integer"}, "sort": {"$ref": "#/$defs/Sort"}},
                                        "required": ["pageSize"]},
                           "Sort": {"type": "object",
                                    "properties": {"orders": {"type": "array", "items": {"$ref": "#/$defs/Order"}}}}}}
                """).getToolDefinition().inputSchema();

        assertEquals(jsonMapper.readTree("""
                {"type": "object",
                 "properties": {"applicationId": {"type": "string"},
                                "pageable": {"type": "object",
                                             "properties": {"pageSize": {"type": "integer"},
                                                            "sort": {"type": "object",
                                                                     "properties": {"orders": {"type": "array",
                                                                                               "items": {"type": "object",
                                                                                                         "properties": {"property": {"type": "string"}}}}}}},
                                             "required": ["pageSize"],
                                             "description": "The page to return"}},
                 "required": ["applicationId"]}
                """), jsonMapper.readTree(inputSchema));
    }

    @Test
    void statesATypeThatHoldsItselfOnceAndLeavesItsNestedOccurrenceOpen() {
        String inputSchema = toolWithInputSchema("""
                {"type": "object",
                 "properties": {"folder": {"$ref": "#/$defs/Folder"}},
                 "$defs": {"Folder": {"type": "object",
                                      "properties": {"name": {"type": "string"},
                                                     "children": {"type": "array", "items": {"$ref": "#/$defs/Folder"}}}}}}
                """).getToolDefinition().inputSchema();

        assertEquals(jsonMapper.readTree("""
                {"type": "object",
                 "properties": {"folder": {"type": "object",
                                           "properties": {"name": {"type": "string"},
                                                          "children": {"type": "array", "items": {"type": "object"}}}}}}
                """), jsonMapper.readTree(inputSchema));
    }

    private UseServiceTool toolWithInputSchema(String inputSchema) {
        McpToolDefinition definition = definition(new McpToolAnnotations()).setInputSchema((ObjectNode) jsonMapper.readTree(inputSchema));
        return new UseServiceTool(definition, (turn, toolInput) -> Future.succeededFuture(definition), toolDispatcher, jsonMapper);
    }

    private UseServiceTool tool(McpToolAnnotations annotations) {
        return tool(annotations, "deleteOrder");
    }

    // a tool whose function of the name the directory resolves, at call time, with the annotations
    private UseServiceTool tool(McpToolAnnotations annotations, String functionName) {
        McpToolDefinition definition = definition(annotations);
        when(serviceDirectory.findMcpToolByName(TOOL_NAME, ORGANIZATION, APPLICATION))
                .thenReturn(Future.succeededFuture(definition(annotations).setCri("srv://app.acme.orders~OrderService/" + functionName)));
        return new UseServiceTool(definition,
                                         (turn, toolInput) -> serviceDirectory.findMcpToolByName(definition.getName(),
                                                                                   turn.getParticipant().getScope().organizationId(),
                                                                                   turn.getParticipant().getScope().applicationId()),
                                         toolDispatcher, jsonMapper);
    }

    private McpToolDefinition definition(McpToolAnnotations annotations) {
        return new McpToolDefinition().setName(TOOL_NAME)
                                      .setTitle("Order Service: Delete Order")
                                      .setDescription("Order Service: Delete Order: Deletes an order.")
                                      .setInputSchema(jsonMapper.createObjectNode().put("type", "object"))
                                      .setAnnotations(annotations);
    }

    // the approval a call ended the turn at
    private static UseApproval pausedAt(Future<String> call) {
        ExecutionException failed = assertThrows(ExecutionException.class,
                                                 () -> call.toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS));
        return assertInstanceOf(UseTurnPausedException.class, failed.getCause()).getApproval();
    }

    private static ApplicationParticipant participant() {
        ApplicationParticipant ret = mock(ApplicationParticipant.class);
        when(ret.getScope()).thenReturn(new ParticipantScope(ORGANIZATION, APPLICATION, null));
        return ret;
    }
}
