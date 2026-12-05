package org.kinotic.app.internal.api.ee.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The tools that tell the assistant which services of the application a view may call: one lists the services
 * the application advertises or publishes MCP tools on, and one returns the functions of a service with their
 * parameters. Both read the service directory and call no service, so the assistant learns what a view's code
 * can invoke as its user, and a service that is neither advertised nor an MCP tool stays unknown to it.
 */
@Component
@RequiredArgsConstructor
public class UseServiceTools {

    private static final int PAGE_SIZE = 100;

    private static final Duration LOOKUP_TIMEOUT = Duration.ofSeconds(30);

    private final ServiceDirectory serviceDirectory;
    private final JsonMapper jsonMapper;

    /**
     * @return the service tools, which hold no user: each call takes its user from its chat turn
     */
    public List<UseTool> tools() {
        return List.of(
                new UseFunctionTool("findServices", "Find services",
                       "Lists the application's own services a view can call: the id, name and description of each, "
                               + "and whether it is online. Call this when a view needs more than the records of an entity.",
                       "{\"type\": \"object\", \"properties\": {}}", LOOKUP_TIMEOUT,
                       (input, turn) -> findServices(turn.getParticipant())),
                new UseFunctionTool("readService", "Read service functions",
                       "Returns the functions of one service, each with its parameters in order and the type it returns. "
                               + "Call this before writing a view that calls the service.",
                       "{\"type\": \"object\", \"properties\": {\"serviceId\": {\"type\": \"string\", \"description\": "
                               + "\"The id of the service, as findServices lists it\"}}, \"required\": [\"serviceId\"]}",
                       LOOKUP_TIMEOUT,
                       (input, turn) -> readService((String) input.get("serviceId"), turn.getParticipant())));
    }

    // the entries of the participant's application that a view may be written against
    private Future<List<ServiceDirectoryEntry>> findCallable(ApplicationParticipant participant) {
        return findCallable(participant, 0, new ArrayList<>());
    }

    // reads the pages from pageNumber on into found, until a page is not full
    private Future<List<ServiceDirectoryEntry>> findCallable(ApplicationParticipant participant, int pageNumber,
                                                             List<ServiceDirectoryEntry> found) {
        return serviceDirectory.findEntriesScopedTo(participant.getOrganizationId(), participant.getApplicationId(),
                                                    Pageable.create(pageNumber, PAGE_SIZE, Sort.by("id")))
                               .compose(page -> {
                                   page.getContent().stream()
                                       .filter(entry -> entry.isAdvertised() || entry.isMcpExposed())
                                       .forEach(found::add);
                                   Future<List<ServiceDirectoryEntry>> ret;
                                   if (page.getContent().size() < PAGE_SIZE) {
                                       ret = Future.succeededFuture(found);
                                   } else {
                                       ret = findCallable(participant, pageNumber + 1, found);
                                   }
                                   return ret;
                               });
    }

    private Future<String> findServices(ApplicationParticipant participant) {
        return findCallable(participant).map(entries -> {
            ArrayNode services = jsonMapper.createArrayNode();
            for (ServiceDirectoryEntry entry : entries) {
                services.addObject()
                        .put("serviceId", entry.getId())
                        .put("name", entry.getName())
                        .put("description", entry.getDescription())
                        .put("online", entry.isOnline());
            }
            return services.toString();
        });
    }

    private Future<String> readService(String serviceId, ApplicationParticipant participant) {
        return findCallable(participant).map(entries -> entries.stream()
                .filter(entry -> entry.getId().equals(serviceId))
                .findFirst()
                .map(this::describe)
                // an id of another application's service answers as an id of none
                .orElse("No service has the id " + serviceId));
    }

    private String describe(ServiceDirectoryEntry entry) {
        ObjectNode described = jsonMapper.createObjectNode()
                                         .put("serviceId", entry.getId())
                                         .put("name", entry.getName())
                                         .put("description", entry.getDescription())
                                         .put("online", entry.isOnline());
        described.set("functions", jsonMapper.valueToTree(entry.getServiceDefinition().getFunctions()));
        return described.toString();
    }
}
