package org.kinotic.domain.api.ee.services.use;

import io.vertx.core.Future;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.kinotic.core.api.event.CRI;
import org.kinotic.domain.api.ee.exceptions.UseTurnPausedException;
import org.kinotic.idl.api.utils.IdlUtil;
import org.kinotic.domain.api.model.use.UseApproval;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.domain.api.model.McpCallToolResult;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.springframework.ai.tool.definition.ToolDefinition;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.function.BiFunction;

/**
 * One function of a service the turn's user may call, offered to the assistant as a tool. A call is made
 * as the user of the {@link UseTurn} it belongs to, to the function {@code callable} resolves for that
 * turn and the call's arguments. A function hinted read-only is called at once. In a turn that is not
 * {@link UseTurn#isConfirmingChanges() confirming changes} so is one that creates or replaces what it is given, which
 * leaves only a function that may remove something waiting for approval; in any other turn every function that
 * changes something is called only once that user approves it. The tool's input schema states the shape of every
 * type an argument has in the place the argument is declared.
 */
@RequiredArgsConstructor
public class UseServiceTool implements UseTool {

    private static final Duration CALL_TIMEOUT = Duration.ofSeconds(90);
    private static final String APPROVAL_ATTRIBUTE = "kinotic.tool.approval";
    private static final String DECLINED = "The user declined this action. Do not try it again unless they ask.";
    private static final String DEFINITIONS = "$defs";
    private static final String REFERENCE = "$ref";
    private static final String DEFINITION_POINTER = "#/" + DEFINITIONS + "/";

    private final McpToolDefinition tool;
    private final BiFunction<UseTurn, String, Future<McpToolDefinition>> callable;
    private final McpToolDispatcher toolDispatcher;
    private final JsonMapper jsonMapper;

    @Getter(lazy = true)
    private final ToolDefinition toolDefinition = ToolDefinition.builder()
                                                                .name(tool.getName())
                                                                .description(tool.getDescription())
                                                                .inputSchema(selfContained(tool.getInputSchema()).toString())
                                                                .build();

    @Override
    public Future<String> call(String toolInput, UseTurn turn) {
        UseTurnStep step = turn.startStep(tool.getName(), toolInput);
        // the function is resolved before the approval is decided, so the hints that decide it are those of the
        // function that is then called, whatever the listed tool said of an earlier registration
        return callable.apply(turn, toolInput)
                       .compose(resolved -> {
                           Future<String> ret;
                           if (resolved == null) {
                               step.fail("unavailable");
                               ret = Future.succeededFuture("The function failed: This function is no longer available");
                           } else {
                               ret = callResolved(resolved, toolInput, turn, step);
                           }
                           return ret;
                       })
                       .recover(e -> {
                           Future<String> ret;
                           if (e instanceof UseTurnPausedException) {
                               ret = Future.failedFuture(e);
                           } else {
                               step.fail(e);
                               ret = Future.succeededFuture("The function failed: " + e.getMessage());
                           }
                           return ret;
                       })
                       // recorded before the returned future completes, so the steps keep the order the calls were
                       // made in; the only failure left is the turn ending at the call's approval
                       .andThen(done -> {
                           if (done.succeeded()) {
                               step.end(done.result());
                           } else {
                               step.cancel();
                           }
                       });
    }

    private Future<String> callResolved(McpToolDefinition resolved, String toolInput, UseTurn turn, UseTurnStep step) {
        String title = resolved.getTitle() != null ? resolved.getTitle() : resolved.getName();
        step.setTitle(title);
        Future<String> ret;
        // a call the user already decided on is answered by that decision, whatever the function's hints say now
        if (!turn.carriesDecisionOn(tool.getName(), toolInput)
            && (resolved.getAnnotations().isReadOnlyHint() || (!turn.isConfirmingChanges() && keepsState(resolved)))) {
            step.setAttribute(APPROVAL_ATTRIBUTE, "not_required");
            turn.reportProgress(title);
            ret = dispatch(resolved, toolInput, turn, step);
        } else {
            ret = turn.decisionOn(new UseApproval(UUID.randomUUID().toString(), tool.getName(), title, toolInput,
                                                           resolved.getAnnotations().isDestructiveHint()))
                      .compose(approved -> {
                          Future<String> answer;
                          if (approved) {
                              step.setAttribute(APPROVAL_ATTRIBUTE, "approved");
                              turn.reportProgress(title);
                              answer = dispatch(resolved, toolInput, turn, step);
                          } else {
                              step.setAttribute(APPROVAL_ATTRIBUTE, "declined");
                              answer = Future.succeededFuture(DECLINED);
                          }
                          return answer;
                      });
        }
        return ret;
    }

    // Spring AI's Anthropic model sends a tool's properties and required names and nothing else of its schema, so
    // a type left under $defs never reaches the model, which then has to guess the shape of the argument
    private static ObjectNode selfContained(ObjectNode inputSchema) {
        ObjectNode ret = (ObjectNode) resolved(inputSchema, inputSchema.path(DEFINITIONS), new HashSet<>());
        ret.remove(DEFINITIONS);
        return ret;
    }

    // a copy of the schema with each reference replaced by the definition it points at
    private static JsonNode resolved(JsonNode schema, JsonNode definitions, Set<String> resolving) {
        JsonNode ret;
        if (schema.isObject() && schema.has(REFERENCE)) {
            String name = StringUtils.removeStart(schema.get(REFERENCE).asString(), DEFINITION_POINTER);
            ObjectNode definition;
            if (definitions.path(name).isObject() && resolving.add(name)) {
                definition = (ObjectNode) resolved(definitions.get(name), definitions, resolving);
                resolving.remove(name);
            } else {
                // a type that holds itself is stated once: its nested occurrence, like a reference that names no
                // definition, is left an open object
                definition = JsonNodeFactory.instance.objectNode().put("type", "object");
            }
            // what stands beside a reference describes this use of the type, such as a parameter's description
            for (var keyword : schema.properties()) {
                if (!keyword.getKey().equals(REFERENCE)) {
                    definition.set(keyword.getKey(), keyword.getValue());
                }
            }
            ret = definition;
        } else if (schema.isObject()) {
            ObjectNode copy = JsonNodeFactory.instance.objectNode();
            for (var field : schema.properties()) {
                copy.set(field.getKey(), resolved(field.getValue(), definitions, resolving));
            }
            ret = copy;
        } else if (schema.isArray()) {
            ArrayNode copy = JsonNodeFactory.instance.arrayNode();
            for (JsonNode element : schema) {
                copy.add(resolved(element, definitions, resolving));
            }
            ret = copy;
        } else {
            ret = schema;
        }
        return ret;
    }

    // whether a call of the function leaves everything it does not replace in place: one not hinted destructive, or
    // one whose name says it replaces state and names no removal. A destructive function with any other name,
    // or behind no function at all, is taken to remove.
    private static boolean keepsState(McpToolDefinition resolved) {
        boolean ret;
        if (!resolved.getAnnotations().isDestructiveHint()) {
            ret = true;
        } else if (resolved.getCri() == null) {
            ret = false;
        } else {
            String functionName = StringUtils.removeStart(CRI.create(resolved.getCri()).path(), "/");
            ret = IdlUtil.replacesState(functionName) && !IdlUtil.removesState(functionName);
        }
        return ret;
    }

    private Future<String> dispatch(McpToolDefinition resolved, String toolInput, UseTurn turn, UseTurnStep step) {
        Future<McpCallToolResult> reply;
        try {
            reply = toolDispatcher.dispatch(resolved, (ObjectNode) jsonMapper.readTree(toolInput), turn.getParticipant());
        } catch (RuntimeException e) {
            reply = Future.failedFuture(e);
        }
        return turn.within(reply, CALL_TIMEOUT)
                   .map(result -> {
                       String ret;
                       if (result.isError()) {
                           step.fail(result.textContent());
                           ret = "The function failed: " + result.textContent();
                       } else {
                           ret = result.textContent();
                       }
                       return ret;
                   })
                   .recover(e -> {
                       String ret;
                       if (e instanceof TimeoutException) {
                           ret = step.timedOut(CALL_TIMEOUT);
                       } else {
                           step.fail(e);
                           ret = "The function failed: " + e.getMessage();
                       }
                       return Future.succeededFuture(ret);
                   });
    }
}
