package org.kinotic.domain.api.ee.services.use;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The functions the service directory lists as MCP tools, as tools of the assistant: one for every function the
 * users of a scope may call. A scope's tools, once there are any, are kept until {@link #invalidate} forgets them.
 */
@Component
@RequiredArgsConstructor
public class UseDirectoryTools {

    private static final int PAGE_SIZE = 100;
    // a registration on another node of the cluster is not seen here, so this bounds how long this node offers
    // that scope's earlier tools
    private static final Duration MAX_AGE = Duration.ofMinutes(5);

    private final ServiceDirectory serviceDirectory;
    private final McpToolDispatcher toolDispatcher;
    private final JsonMapper jsonMapper;

    // keyed by organization and application alone, since every tenant of an application is offered the same functions
    private final Cache<ParticipantScope, Future<List<UseTool>>> tools = Caffeine.newBuilder()
                                                                                 .expireAfterWrite(MAX_AGE)
                                                                                 .build();

    /**
     * @param organizationId the organization of the users the tools are for
     * @param applicationId  their application, or null for the organization's own users
     * @return the scope's tools, which hold no user: each call takes its user from its chat turn
     */
    public Future<List<UseTool>> findTools(String organizationId, String applicationId) {
        ParticipantScope scope = new ParticipantScope(organizationId, applicationId, null);
        Future<List<UseTool>> ret = tools.get(scope, key -> loadTools(key, null, new ArrayList<>()));
        // a failed load is not kept, nor an empty one: a server that just started lists its services in the directory
        // only once it is ready, so the next turn loads the tools again
        ret.onComplete(loaded -> {
            if (loaded.failed() || loaded.result().isEmpty()) {
                tools.asMap().remove(scope, ret);
            }
        });
        return ret;
    }

    /**
     * Forgets the scope's tools, so its next chat turn builds them from the directory as it is then.
     */
    public void invalidate(String organizationId, String applicationId) {
        tools.invalidate(new ParticipantScope(organizationId, applicationId, null));
    }

    // reads the pages from cursor on into found, until a page names no next cursor
    private Future<List<UseTool>> loadTools(ParticipantScope scope, String cursor, List<UseTool> found) {
        return serviceDirectory.findMcpToolsCallableBy(scope.organizationId(), scope.applicationId(),
                                                       Pageable.create(cursor, PAGE_SIZE, Sort.by("id")))
                               .compose(page -> {
                                   // a listed tool carries no CRI, and the lookup in the user's scope decides again
                                   // that they may call it
                                   page.getTools().forEach(tool -> found.add(new UseServiceTool(
                                           tool,
                                           (turn, toolInput) -> serviceDirectory.findMcpToolByName(tool.getName(),
                                                                                     turn.getParticipant().getScope().organizationId(),
                                                                                     turn.getParticipant().getScope().applicationId()),
                                           toolDispatcher, jsonMapper)));
                                   Future<List<UseTool>> ret;
                                   if (page.getNextCursor() == null) {
                                       ret = Future.succeededFuture(List.copyOf(found));
                                   } else {
                                       ret = loadTools(scope, page.getNextCursor(), found);
                                   }
                                   return ret;
                               });
    }
}
