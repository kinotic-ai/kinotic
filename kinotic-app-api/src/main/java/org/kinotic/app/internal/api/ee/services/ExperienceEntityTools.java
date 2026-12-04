package org.kinotic.app.internal.api.ee.services;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.directory.McpToolAnnotations;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.EventConstants;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.NamedQueriesDefinition;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.repositories.NamedQueriesDefinitionRepository;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiFunction;

/**
 * The tools the assistant works on an application's entities with: two that tell it which entities the
 * application has published and what one holds, and one for each function of the entities repository it may
 * call, with the id of the entity as an argument. Every call is made as the user of its chat turn, so the
 * entity's own authorization decides what that user reads and writes, and a function that writes is called only
 * once the user approves it.
 */
@Component
@RequiredArgsConstructor
public class ExperienceEntityTools {

    /** The service every entity is read and written through. */
    private static final String ENTITIES_REPOSITORY = DomainUtil.APP_API_ZONE + "~org.kinotic.persistence.api.services.JsonEntitiesRepository";

    /** More entities than one application publishes, so they are listed in one page. */
    private static final int PAGE_SIZE = 500;

    private static final Duration LOOKUP_TIMEOUT = Duration.ofSeconds(30);

    private static final String ENTITY_ID = """
            "entityDefinitionId": {"type": "string", "description": "The id of the entity, as findEntities lists it"}""";

    private static final String PAGEABLE = """
            "pageable": {"type": "object", "description": "The page to return",
                         "properties": {"pageNumber": {"type": "integer", "description": "The page, counted from 0"},
                                        "pageSize": {"type": "integer", "description": "How many records the page holds, at most 50"}},
                         "required": ["pageNumber", "pageSize"]}""";

    private final EntityDefinitionRepository entityDefinitionRepository;
    private final NamedQueriesDefinitionRepository namedQueriesDefinitionRepository;
    private final McpToolDispatcher toolDispatcher;
    private final JsonMapper jsonMapper;

    /**
     * @return the entity tools, which hold no user: each call takes its user from its chat turn
     */
    public List<ToolCallback> tools() {
        return List.of(
                lookup("findEntities", "Find entities",
                       "Lists the entities the application stores records in: the id, name and description of each. "
                               + "Call this before any other entity tool, to learn the ids they take.",
                       "{\"type\": \"object\", \"properties\": {}}",
                       (input, participant) -> findEntities(participant)),
                lookup("readEntityDefinition", "Read entity definition",
                       "Returns what one entity's records hold: its fields with their types, and its named queries. "
                               + "Call this before searching or saving records of an entity.",
                       "{\"type\": \"object\", \"properties\": {" + ENTITY_ID + "}, \"required\": [\"entityDefinitionId\"]}",
                       (input, participant) -> readEntityDefinition((String) input.get("entityDefinitionId"), participant)),
                entityFunction("searchEntities", "search", "Search records",
                               "Returns a page of an entity's records that match a search text in Lucene query string "
                                       + "syntax, such as status:open AND total:>100. Use * to match every record.",
                               "\"searchText\": {\"type\": \"string\"}, " + PAGEABLE,
                               List.of("searchText", "pageable"), true, false),
                entityFunction("findEntityById", "findById", "Find record by id",
                               "Returns the record of an entity with the given id, or null when there is none.",
                               "\"id\": {\"type\": \"string\"}", List.of("id"), true, false),
                entityFunction("countEntities", "countByQuery", "Count records",
                               "Returns how many of an entity's records match a query in Lucene query string syntax.",
                               "\"query\": {\"type\": \"string\"}", List.of("query"), true, false),
                entityFunction("saveEntity", "save", "Save record",
                               "Saves one record of an entity, creating it or replacing the record with the same id, and "
                                       + "returns it as saved. The record must hold every field the entity requires.",
                               "\"entity\": {\"type\": \"object\", \"description\": \"The whole record\"}",
                               List.of("entity"), false, false),
                entityFunction("deleteEntity", "deleteById", "Delete record",
                               "Deletes the record of an entity with the given id.",
                               "\"id\": {\"type\": \"string\"}", List.of("id"), false, true));
    }

    // The entities repository is no service of the application, so its functions are named here, with the CRI
    // a call is sent to, where a service's tool takes both from the directory
    private ToolCallback entityFunction(String name, String function, String title, String description,
                                        String properties, List<String> required, boolean readOnly, boolean destructive) {
        ObjectNode schema = (ObjectNode) jsonMapper.readTree("{\"type\": \"object\", \"properties\": {" + ENTITY_ID + ", " + properties + "}}");
        ArrayNode requiredNames = schema.putArray("required").add("entityDefinitionId");
        required.forEach(requiredNames::add);
        McpToolDefinition definition = new McpToolDefinition()
                .setName(name)
                .setTitle(title)
                .setDescription(description)
                .setInputSchema(schema)
                .setCri(CRI.create(EventConstants.SERVICE_DESTINATION_SCHEME, null, ENTITIES_REPOSITORY, "/" + function, null).raw())
                .setAnnotations(new McpToolAnnotations().setReadOnlyHint(readOnly)
                                                        .setDestructiveHint(destructive)
                                                        .setIdempotentHint(true));
        return new ExperienceServiceTool(definition, participant -> Future.succeededFuture(definition), toolDispatcher, jsonMapper);
    }

    private ToolCallback lookup(String name, String title, String description, String inputSchema,
                                BiFunction<Map<String, Object>, ApplicationParticipant, Future<String>> function) {
        BiFunction<Map<String, Object>, ToolContext, String> call = (input, toolContext) -> {
            ExperienceTurn turn = (ExperienceTurn) toolContext.getContext().get(ExperienceServiceTool.TURN);
            Span span = turn.startToolSpan(name);
            turn.reportProgress(title);
            String ret;
            try {
                // tools run on Spring AI's boundedElastic workers, so blocking on the answer is allowed here
                ret = function.apply(input, turn.getParticipant()).toCompletionStage().toCompletableFuture()
                              .get(LOOKUP_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                ret = "The call was interrupted";
            } catch (ExecutionException e) {
                span.recordException(e.getCause()).setStatus(StatusCode.ERROR);
                ret = "The lookup failed: " + e.getCause().getMessage();
            } catch (TimeoutException e) {
                span.setStatus(StatusCode.ERROR, "timeout");
                ret = "The lookup did not answer within " + LOOKUP_TIMEOUT.toSeconds() + " seconds";
            } finally {
                span.end();
            }
            return ret;
        };
        return FunctionToolCallback.builder(name, call)
                                   .description(description)
                                   .inputSchema(inputSchema)
                                   .inputType(Map.class)
                                   .build();
    }

    private Future<String> findEntities(ApplicationParticipant participant) {
        return entityDefinitionRepository.findAllPublishedForApplication(participant.getApplicationId(), participant.getOrganizationId(),
                                                                         Pageable.ofSize(PAGE_SIZE))
                .map(page -> {
                    ArrayNode entities = jsonMapper.createArrayNode();
                    for (EntityDefinition definition : page.getContent()) {
                        entities.addObject()
                                .put("entityDefinitionId", definition.getId())
                                .put("name", definition.getName())
                                .put("description", definition.getDescription());
                    }
                    return entities.toString();
                });
    }

    private Future<String> readEntityDefinition(String entityDefinitionId, ApplicationParticipant participant) {
        return entityDefinitionRepository.findById(entityDefinitionId, participant.getOrganizationId())
                .compose(definition -> {
                    Future<String> ret;
                    // an id of another application's entity answers as an id of none
                    if (definition == null || !definition.isPublished()
                            || !participant.getApplicationId().equals(definition.getApplicationId())) {
                        ret = Future.succeededFuture("No entity has the id " + entityDefinitionId);
                    } else {
                        ret = namedQueriesDefinitionRepository
                                .findByApplicationAndEntityDefinition(definition.getApplicationId(), definition.getName(),
                                                                      definition.getOrganizationId())
                                .map(namedQueries -> describe(definition, namedQueries));
                    }
                    return ret;
                });
    }

    private String describe(EntityDefinition definition, NamedQueriesDefinition namedQueries) {
        ObjectNode described = jsonMapper.createObjectNode()
                                         .put("entityDefinitionId", definition.getId())
                                         .put("name", definition.getName())
                                         .put("description", definition.getDescription())
                                         .put("idFieldName", definition.getIdFieldName());
        described.set("schema", jsonMapper.valueToTree(definition.getSchema()));
        if (namedQueries != null && namedQueries.getNamedQueries() != null) {
            described.set("namedQueries", jsonMapper.valueToTree(namedQueries.getNamedQueries()));
        }
        return described.toString();
    }
}
