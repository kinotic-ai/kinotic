package org.kinotic.app.internal.api.ee.services;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The tools the assistant may call in each application: one for every function the service directory lists as an
 * MCP tool callable by the application's users, and the {@link UseEntityTools}, {@link UseServiceTools},
 * {@link UseViewTools} and {@link UsePreferenceTools} every application has. An
 * application's tools are built once and kept until a service of the application registers a change.
 */
@Component
@RequiredArgsConstructor
public class UseToolCatalog {

    private static final int PAGE_SIZE = 100;
    // a registration on another node of the cluster is not seen here, so this bounds how long this node offers
    // that application's earlier tools
    private static final Duration MAX_AGE = Duration.ofMinutes(5);

    private final ServiceDirectory serviceDirectory;
    private final McpToolDispatcher toolDispatcher;
    private final JsonMapper jsonMapper;
    private final UseEntityTools entityTools;
    private final UseServiceTools serviceTools;
    private final UseViewTools viewTools;
    private final UsePreferenceTools preferenceTools;

    private final Cache<ApplicationKey, Future<List<UseTool>>> tools = Caffeine.newBuilder()
                                                                                    .expireAfterWrite(MAX_AGE)
                                                                                    .build();

    /**
     * @return the application's tools, which hold no user: each call takes its user from its chat turn
     */
    public Future<List<UseTool>> findTools(ApplicationKey application) {
        Future<List<UseTool>> ret = tools.get(application, key -> loadTools(key, null, new ArrayList<>()));
        // a failed load is not kept, so the next turn loads the tools again
        ret.onFailure(e -> tools.asMap().remove(application, ret));
        return ret;
    }

    /**
     * Forgets the application's tools, so its next chat turn builds them from the directory as it is then.
     */
    public void invalidate(ApplicationKey application) {
        tools.invalidate(application);
    }

    // reads the pages from cursor on into found, until a page names no next cursor
    private Future<List<UseTool>> loadTools(ApplicationKey application, String cursor, List<UseTool> found) {
        if (found.isEmpty()) {
            found.addAll(entityTools.tools());
            found.addAll(serviceTools.tools());
            found.addAll(viewTools.tools());
            found.addAll(preferenceTools.tools());
        }
        return serviceDirectory.findMcpToolsCallableBy(application.organizationId(), application.applicationId(),
                                                       Pageable.create(cursor, PAGE_SIZE, Sort.by("id")))
                               .compose(page -> {
                                   // a listed tool carries no CRI, and the lookup in the user's scope decides again
                                   // that they may call it
                                   page.getTools().forEach(tool -> found.add(new UseServiceTool(
                                           tool,
                                           (participant, toolInput) -> serviceDirectory.findMcpToolByName(tool.getName(),
                                                                                            participant.getOrganizationId(),
                                                                                            participant.getApplicationId()),
                                           toolDispatcher, jsonMapper)));
                                   Future<List<UseTool>> ret;
                                   if (page.getNextCursor() == null) {
                                       ret = Future.succeededFuture(List.copyOf(found));
                                   } else {
                                       ret = loadTools(application, page.getNextCursor(), found);
                                   }
                                   return ret;
                               });
    }
}
