package org.kinotic.domain.api.ee.services.use;

import io.opentelemetry.api.OpenTelemetry;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.model.use.UseApproval;
import org.kinotic.domain.api.model.use.UseEvent;
import org.kinotic.domain.api.model.use.UseEventType;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers when {@link UseServiceTool} calls its function: a function hinted read-only is called at once, and
 * any other only after the turn's user approves it, with the call pending until then; a turn that confirms no
 * changes asks only before a function that may remove something. Every call is dispatched as the turn's participant.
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
    void callsAChangingFunctionOnceTheUserApproves() throws Exception {
        UseServiceTool tool = tool(new McpToolAnnotations().setDestructiveHint(true));

        CompletableFuture<String> result = tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture();
        UseApproval approval = awaitApproval();
        verify(toolDispatcher, never()).dispatch(any(), any(), any());
        assertEquals("Order Service: Delete Order", approval.getTitle());
        assertEquals(ARGUMENTS, approval.getArguments());
        assertTrue(approval.isDestructive());

        assertTrue(turn.decide(approval.getId(), true));

        assertEquals("\"done\"", result.get(10, TimeUnit.SECONDS));
        verify(toolDispatcher).dispatch(any(), any(ObjectNode.class), org.mockito.ArgumentMatchers.same(participant));
    }

    @Test
    void asksBeforeAFunctionThatCarriesNoHint() throws Exception {
        UseServiceTool tool = tool(new McpToolAnnotations());

        CompletableFuture<String> result = tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture();
        UseApproval approval = awaitApproval();
        assertFalse(approval.isDestructive());
        turn.decide(approval.getId(), true);

        assertEquals("\"done\"", result.get(10, TimeUnit.SECONDS));
    }

    @Test
    void asksBeforeAFunctionThatStoppedBeingReadOnlySinceItWasListed() throws Exception {
        UseServiceTool tool = tool(new McpToolAnnotations().setReadOnlyHint(true));
        when(serviceDirectory.findMcpToolByName(TOOL_NAME, ORGANIZATION, APPLICATION))
                .thenReturn(Future.succeededFuture(definition(new McpToolAnnotations().setDestructiveHint(true))));

        CompletableFuture<String> result = tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture();

        assertTrue(awaitApproval().isDestructive());
        verify(toolDispatcher, never()).dispatch(any(), any(), any());
        turn.decide(events.getFirst().getApproval().getId(), false);
        assertTrue(result.get(10, TimeUnit.SECONDS).startsWith("The user declined"));
    }

    @Test
    void neverCallsAFunctionTheUserDeclines() throws Exception {
        UseServiceTool tool = tool(new McpToolAnnotations());

        CompletableFuture<String> result = tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture();
        turn.decide(awaitApproval().getId(), false);

        assertTrue(result.get(10, TimeUnit.SECONDS).startsWith("The user declined"));
        verify(toolDispatcher, never()).dispatch(any(), any(), any());
    }

    @Test
    void neverCallsAFunctionStillWaitingWhenTheTurnEnds() throws Exception {
        UseServiceTool tool = tool(new McpToolAnnotations());

        CompletableFuture<String> result = tool.call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture();
        awaitApproval();
        turn.end();

        assertTrue(result.get(10, TimeUnit.SECONDS).startsWith("The user declined"));
        verify(toolDispatcher, never()).dispatch(any(), any(), any());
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
    void asksBeforeAFunctionThatMayRemoveInATurnThatConfirmsNoChanges() throws Exception {
        turn.setConfirmingChanges(false);

        // one names a removal, the other is destructive under a name that says nothing of how
        for (String functionName : List.of("deleteOrder", "moveOrders")) {
            events.clear();
            CompletableFuture<String> result = tool(new McpToolAnnotations().setDestructiveHint(true), functionName)
                    .call(ARGUMENTS, turn).toCompletionStage().toCompletableFuture();
            UseApproval approval = awaitApproval();
            verify(toolDispatcher, never()).dispatch(any(), any(), any());
            turn.decide(approval.getId(), false);
            assertTrue(result.get(10, TimeUnit.SECONDS).startsWith("The user declined"));
        }
    }

    @Test
    void refusesADecisionOnAnApprovalTheTurnDoesNotWaitOn() {
        assertFalse(turn.decide("unknown", true));
    }

    // a tool whose function the directory resolves, at call time, with the annotations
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

    private UseApproval awaitApproval() throws InterruptedException {
        long deadline = System.currentTimeMillis() + 10_000;
        while (events.isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertEquals(UseEventType.APPROVAL_REQUIRED, events.getFirst().getType());
        return events.getFirst().getApproval();
    }

    private static ApplicationParticipant participant() {
        ApplicationParticipant ret = mock(ApplicationParticipant.class);
        when(ret.getScope()).thenReturn(new ParticipantScope(ORGANIZATION, APPLICATION, null));
        return ret;
    }
}
