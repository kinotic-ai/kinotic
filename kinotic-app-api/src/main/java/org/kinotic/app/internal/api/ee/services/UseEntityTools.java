package org.kinotic.app.internal.api.ee.services;

import org.kinotic.domain.api.ee.services.use.UseServiceTool;
import org.kinotic.domain.api.ee.services.use.UseFunctionTool;
import org.kinotic.domain.api.ee.services.use.UseTool;
import io.vertx.core.Future;
import io.vertx.core.json.JsonObject;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.directory.McpToolAnnotations;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.EventConstants;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.RequestAuthorizer;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.NamedQueriesDefinition;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.repositories.NamedQueriesDefinitionRepository;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * The tools the assistant works on an application's entities with: two that tell it which of the entities the
 * application has published the user reads and what one holds, and one for each function of the entities
 * repository it may call, with the id of the entity as an argument. Every call is made as the user of its chat
 * turn, so the entity's own authorization decides what that user reads and writes, and a function that writes is
 * called only once the user approves it. The status line and the approval of a call name the entity it works
 * on, when the user reads that entity.
 */
@Component
@RequiredArgsConstructor
public class UseEntityTools {

    /** The service every entity is read and written through. */
    private static final String ENTITIES_REPOSITORY = DomainUtil.APP_API_ZONE + "~org.kinotic.persistence.api.services.JsonEntitiesRepository";

    /** The function whose check decides that a user reads an entity's records. */
    private static final CRI READ_FUNCTION = functionCri("findById");

    /** More entities than one application publishes, so they are listed in one page. */
    private static final int PAGE_SIZE = 500;

    private static final Duration LOOKUP_TIMEOUT = Duration.ofSeconds(30);

    /** Stands for the entity's name in a title, for a call that names no entity of the application. */
    private static final String UNNAMED_ENTITY = "entity";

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
    private final RequestAuthorizer requestAuthorizer;
    private final JsonMapper jsonMapper;

    /**
     * @return the entity tools, which hold no user: each call takes its user from its chat turn
     */
    public List<UseTool> tools() {
        return List.of(
                new UseFunctionTool("findEntities", "Find entities",
                       "Lists the entities the application stores records in: the id, name and description of each. "
                               + "Call this before any other entity tool, to learn the ids they take.",
                       "{\"type\": \"object\", \"properties\": {}}", LOOKUP_TIMEOUT,
                       (input, turn) -> findEntities(turn.requireParticipant(ApplicationParticipant.class))),
                new UseFunctionTool("readEntityDefinition",
                       (input, turn) -> entityTitle("Read %s definition", (String) input.get("entityDefinitionId"), turn.requireParticipant(ApplicationParticipant.class)),
                       "Returns what one entity's records hold: its fields with their types, and its named queries. "
                               + "Call this before searching or saving records of an entity.",
                       "{\"type\": \"object\", \"properties\": {" + ENTITY_ID + "}, \"required\": [\"entityDefinitionId\"]}", LOOKUP_TIMEOUT,
                       (input, turn) -> readEntityDefinition((String) input.get("entityDefinitionId"), turn.requireParticipant(ApplicationParticipant.class))),
                entityFunction("searchEntities", "search", "Search %s records",
                               "Returns a page of an entity's records that match a search text in Lucene query string "
                                       + "syntax, such as status:open AND total:>100. Use * to match every record.",
                               "\"searchText\": {\"type\": \"string\"}, " + PAGEABLE,
                               List.of("searchText", "pageable"), true, false),
                entityFunction("findEntityById", "findById", "Find %s record by id",
                               "Returns the record of an entity with the given id, or null when there is none.",
                               "\"id\": {\"type\": \"string\"}", List.of("id"), true, false),
                entityFunction("countEntities", "countByQuery", "Count %s records",
                               "Returns how many of an entity's records match a query in Lucene query string syntax.",
                               "\"query\": {\"type\": \"string\"}", List.of("query"), true, false),
                entityFunction("saveEntity", "save", "Save %s record",
                               "Saves one record of an entity, creating it or replacing the record with the same id, and "
                                       + "returns it as saved. The record must hold every field the entity requires.",
                               "\"entity\": {\"type\": \"object\", \"description\": \"The whole record\"}",
                               List.of("entity"), false, false),
                entityFunction("deleteEntity", "deleteById", "Delete %s record",
                               "Deletes the record of an entity with the given id.",
                               "\"id\": {\"type\": \"string\"}", List.of("id"), false, true));
    }

    // The entities repository is no service of the application, so its functions are named here, with the CRI
    // a call is sent to, where a service's tool takes both from the directory. titleFormat takes the entity's name.
    private UseTool entityFunction(String name, String function, String titleFormat, String description,
                                   String properties, List<String> required, boolean readOnly, boolean destructive) {
        ObjectNode schema = (ObjectNode) jsonMapper.readTree("{\"type\": \"object\", \"properties\": {" + ENTITY_ID + ", " + properties + "}}");
        ArrayNode requiredNames = schema.putArray("required").add("entityDefinitionId");
        required.forEach(requiredNames::add);
        Function<String, McpToolDefinition> titled = title -> new McpToolDefinition()
                .setName(name)
                .setTitle(title)
                .setDescription(description)
                .setInputSchema(schema)
                .setCri(functionCri(function).raw())
                .setAnnotations(new McpToolAnnotations().setReadOnlyHint(readOnly)
                                                        .setDestructiveHint(destructive)
                                                        .setIdempotentHint(true));
        return new UseServiceTool(titled.apply(String.format(titleFormat, UNNAMED_ENTITY)),
                                  (turn, toolInput) -> Future.succeededFuture(toolInput)
                                          .map(input -> new JsonObject(input).getString("entityDefinitionId"))
                                          .compose(entityDefinitionId -> entityTitle(titleFormat, entityDefinitionId,
                                                                                     turn.requireParticipant(ApplicationParticipant.class)))
                                          .map(titled),
                                  toolDispatcher, jsonMapper);
    }

    private static CRI functionCri(String function) {
        return CRI.create(EventConstants.SERVICE_DESTINATION_SCHEME, null, ENTITIES_REPOSITORY, "/" + function, null);
    }

    // the title with the name of the entity in words, as "Search Service Request records"
    private Future<String> entityTitle(String titleFormat, String entityDefinitionId, ApplicationParticipant participant) {
        return findPublished(entityDefinitionId, participant)
                .map(definition -> String.format(titleFormat, definition == null
                        ? UNNAMED_ENTITY
                        : String.join(" ", StringUtils.splitByCharacterTypeCamelCase(definition.getName()))));
    }

    // the entity the application published under the id, when the user reads it, or null: an id of another
    // application's entity, or of one the user does not read, answers as an id of none
    private Future<EntityDefinition> findPublished(String entityDefinitionId, ApplicationParticipant participant) {
        Future<EntityDefinition> ret;
        if (StringUtils.isBlank(entityDefinitionId)) {
            ret = Future.succeededFuture();
        } else {
            ret = entityDefinitionRepository.findById(entityDefinitionId, participant.getOrganizationId())
                    .map(definition -> definition != null && definition.isPublished()
                            && participant.getApplicationId().equals(definition.getApplicationId()) ? definition : null)
                    .compose(definition -> definition == null
                            ? Future.succeededFuture(definition)
                            : reads(definition, participant).map(read -> read ? definition : null));
        }
        return ret;
    }

    // whether the user reads the entity's records, by the check a read of one gets
    private Future<Boolean> reads(EntityDefinition definition, ApplicationParticipant participant) {
        return requestAuthorizer.authorize(READ_FUNCTION, participant,
                                           jsonMapper.createObjectNode().put("entityDefinitionId", definition.getId()))
                                .map(true)
                                .recover(error -> error instanceof AuthorizationException
                                        ? Future.succeededFuture(false)
                                        : Future.failedFuture(error));
    }

    private Future<String> findEntities(ApplicationParticipant participant) {
        return entityDefinitionRepository.findAllPublishedForApplication(participant.getApplicationId(), participant.getOrganizationId(),
                                                                         Pageable.ofSize(PAGE_SIZE))
                .compose(page -> {
                    List<EntityDefinition> published = page.getContent();
                    List<Future<Boolean>> read = new ArrayList<>();
                    for (EntityDefinition definition : published) {
                        read.add(reads(definition, participant));
                    }
                    return Future.all(read).map(checked -> {
                        ArrayNode entities = jsonMapper.createArrayNode();
                        for (int i = 0; i < published.size(); i++) {
                            if (checked.<Boolean>resultAt(i)) {
                                EntityDefinition definition = published.get(i);
                                entities.addObject()
                                        .put("entityDefinitionId", definition.getId())
                                        .put("name", definition.getName())
                                        .put("description", definition.getDescription());
                            }
                        }
                        return entities.toString();
                    });
                });
    }

    private Future<String> readEntityDefinition(String entityDefinitionId, ApplicationParticipant participant) {
        return findPublished(entityDefinitionId, participant)
                .compose(definition -> {
                    Future<String> ret;
                    if (definition == null) {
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
