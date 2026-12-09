package org.kinotic.domain.internal.api.services;

import io.vertx.core.Future;
import io.vertx.core.Promise;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.event.*;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.exceptions.RpcMissingServiceException;
import org.kinotic.core.api.exceptions.RpcServiceUnavailableException;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.RequestAuthorizer;
import org.kinotic.core.api.service.RequestLivenessWatcher;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.model.McpCallToolResult;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultMcpToolDispatcher implements McpToolDispatcher {

    private final EventBusService eventBusService;
    private final JsonMapper jsonMapper;
    private final ConcurrentHashMap<String, Promise<McpCallToolResult>> pendingCalls = new ConcurrentHashMap<>();
    private final CRI replyCri = CRI.create(EventConstants.REPLY_DESTINATION_SCHEME,
                                            UUID.randomUUID().toString(),
                                            "org.kinotic.domain.McpToolDispatcher");
    private final ServiceDirectory serviceDirectory;
    private final RequestAuthorizer requestAuthorizer;
    private final RequestLivenessWatcher requestLivenessWatcher;
    private final ZonePartitioningService zonePartitioningService;
    private final ZoneRulesResolver zoneRulesResolver;
    private volatile boolean ready = false;
    private EventConsumer replyConsumer;

    @PostConstruct
    void init() {
        replyConsumer = eventBusService.listen(replyCri);
        replyConsumer.handler(replyEvent -> {
            String correlationId = replyEvent.metadata().get(EventConstants.CORRELATION_ID_HEADER);
            Promise<McpCallToolResult> pending = correlationId != null ? pendingCalls.remove(correlationId) : null;
            if (correlationId != null) {
                requestLivenessWatcher.unwatch(correlationId);
            }
            if (pending == null) {
                // a reply whose pending entry is gone (its send already failed) has no caller to complete
                log.debug("Discarding MCP reply with correlation id {}", correlationId);
            } else if (replyEvent.metadata().contains(EventConstants.ERROR_HEADER)) {
                pending.complete(McpCallToolResult.error(replyEvent.metadata().get(EventConstants.ERROR_HEADER)));
            } else {
                byte[] data = replyEvent.data();
                pending.complete(McpCallToolResult.text(data != null ? new String(data, StandardCharsets.UTF_8) : "null"));
            }
        });
        replyConsumer.completion()
                     .onSuccess(v -> ready = true)
                     .onFailure(throwable -> log.error("MCP reply consumer registration failed, tool calls are disabled", throwable));
    }

    @PreDestroy
    void shutdown() {
        replyConsumer.unregister();
    }

    @Override
    public Future<McpCallToolResult> dispatch(McpToolDefinition tool, ObjectNode arguments, Participant participant) {
        if (!ready) {
            return Future.succeededFuture(McpCallToolResult.error("Tool calls are not ready yet"));
        }
        CRI requestCri = CRI.create(tool.getCri());
        // defense in depth over the zone visibility filter of the directory's tool queries: the CRI must pass
        // the same zone send rules StompAuthorizer enforces, so a directory or query defect can never
        // dispatch across zones — logged as a server fault, answered as an unknown tool
        Future<McpCallToolResult> ret;
        if (zoneRulesResolver.resolve(participant).restrictedTo(zonePartitioningService).sendAllowed(requestCri)) {
            // the zone admitted the tool; the function's own check decides the caller may invoke it, and a refusal
            // is the tool's answer rather than a failed call
            ret = requestAuthorizer.authorize(requestCri, participant, arguments)
                                   .compose(v -> send(tool, requestCri, jsonMapper.writeValueAsBytes(arguments), participant),
                                            error -> error instanceof AuthorizationException
                                                    ? Future.succeededFuture(McpCallToolResult.error(error.getMessage()))
                                                    : Future.failedFuture(error));
        } else {
            log.error("MCP tool '{}' resolved to CRI {} which participant {} may not address",
                      tool.getName(), tool.getCri(), participant.getId());
            ret = Future.failedFuture(new IllegalArgumentException("Unknown tool: " + tool.getName()));
        }
        return ret;
    }

    private Future<McpCallToolResult> send(McpToolDefinition tool, CRI requestCri, byte[] body, Participant participant) {
        String correlationId = UUID.randomUUID().toString();
        Promise<McpCallToolResult> ret = Promise.promise();
        pendingCalls.put(correlationId, ret);

        Metadata metadata = Metadata.create();
        metadata.put(EventConstants.REPLY_TO_HEADER, replyCri.raw());
        metadata.put(EventConstants.CORRELATION_ID_HEADER, correlationId);
        metadata.put(EventConstants.CONTENT_TYPE_HEADER, EventConstants.CONTENT_TYPE_NAMED_JSON);
        Event<byte[]> event = Event.create(requestCri,
                                           metadata,
                                           body,
                                           participant);
        eventBusService.sendWithAck(event)
                       .onComplete(ar -> {
                           if (ar.failed()) {
                               // only the party that removes the entry completes it: a reply can land before an
                               // acknowledgement times out
                               Promise<McpCallToolResult> unsent = pendingCalls.remove(correlationId);
                               if (unsent != null) {
                                   // mapSendFailure also reports unreachability to the directory on NO_HANDLERS
                                   Throwable mapped = KinoticUtil.mapSendFailure(ar.cause(), requestCri, serviceDirectory);
                                   if (mapped instanceof RpcMissingServiceException) {
                                       unsent.complete(McpCallToolResult.error("Service is offline: " + tool.getCri()));
                                   } else if (mapped instanceof RpcServiceUnavailableException) {
                                       unsent.complete(McpCallToolResult.error("Service became unavailable: " + tool.getCri()));
                                   } else {
                                       log.warn("MCP tool '{}' dispatch to {} failed", tool.getName(), tool.getCri(), ar.cause());
                                       unsent.complete(McpCallToolResult.error(ar.cause().getMessage()));
                                   }
                               }
                           } else {
                               // computeIfPresent serializes with the reply handler's remove, so a reply that
                               // lands before the acknowledgement is processed leaves nothing watched
                               pendingCalls.computeIfPresent(correlationId, (_, pending) -> {
                                   requestLivenessWatcher.watch(correlationId, ar.result(), () -> {
                                       // only the party that removes the entry completes it
                                       Promise<McpCallToolResult> lost = pendingCalls.remove(correlationId);
                                       if (lost != null) {
                                           lost.complete(McpCallToolResult.error("Service became unavailable: " + tool.getCri()));
                                       }
                                   });
                                   return pending;
                               });
                           }
                       });

        return ret.future();
    }


}
