package org.kinotic.management.internal.api.rest.mcp;

import io.vertx.core.Future;
import io.vertx.core.json.DecodeException;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RequestBody;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.crud.CursorPageable;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.security.AuthenticationContext;
import org.kinotic.core.api.security.AuthenticationHandler;
import org.kinotic.domain.api.model.security.KinoticAudience;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.core.api.security.SecurityService;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.rest.OAuthServerHandler;
import org.kinotic.domain.api.services.McpToolDispatcher;
import org.kinotic.core.api.service.SuppliesGatewayRoutes;
import org.kinotic.management.internal.api.rest.mcp.model.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The stateless MCP server: mounts {@code POST /mcp} on the gateway router, authenticates every request
 * independently from its headers, and dispatches the JSON-RPC 2.0 request to the MCP methods the gateway
 * supports. There are no sessions and no server-initiated messages, so all other verbs on {@code /mcp} are
 * rejected. The RFC 9728 protected-resource metadata it also serves names the authorization server an MCP
 * host obtains its bearer token from.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(value = "kinotic.managementApi.disableMcpServer", havingValue = "false", matchIfMissing = true)
public class McpJsonRpcHandler implements SuppliesGatewayRoutes {

    private static final String MCP_ROUTE = "/mcp";
    private static final String PROTECTED_RESOURCE_METADATA_ROUTE = "/.well-known/oauth-protected-resource";
    private static final int MAX_BODY_SIZE = 262144;

    private static final String LATEST_PROTOCOL_VERSION = "2025-11-25";
    private static final Set<String> SUPPORTED_PROTOCOL_VERSIONS = Set.of("2025-03-26", "2025-06-18", LATEST_PROTOCOL_VERSION);
    private static final String SERVER_TITLE = "Kinotic OS";
    private static final String WEBSITE_URL = "https://kinotic.ai";
    private static final List<McpIcon> SERVER_ICONS = List.of(
            new McpIcon().setSrc(WEBSITE_URL + "/favicon-96x96.png")
                         .setMimeType("image/png")
                         .setSizes(List.of("96x96")),
            new McpIcon().setSrc(WEBSITE_URL + "/favicon.svg")
                         .setMimeType("image/svg+xml")
                         .setSizes(List.of("any")));
    private static final int TOOL_LIST_PAGE_SIZE = 1000;

    private static final int PARSE_ERROR = -32700;
    private static final int INVALID_REQUEST = -32600;
    private static final int METHOD_NOT_FOUND = -32601;
    private static final int INVALID_PARAMS = -32602;
    private static final int INTERNAL_ERROR = -32603;

    private final SecurityService securityService;
    private final SecurityContext securityContext;
    private final ServiceDirectory serviceDirectory;
    private final McpToolDispatcher toolDispatcher;
    private final JsonMapper jsonMapper;
    private final OAuthServerHandler authorizationServer;

    @Override
    public void mountRoutes(Router router) {
        router.get(PROTECTED_RESOURCE_METADATA_ROUTE).handler(this::handleProtectedResourceMetadata);
        // RFC 9728 path-inserted form for the /mcp resource
        router.get(PROTECTED_RESOURCE_METADATA_ROUTE + MCP_ROUTE).handler(this::handleProtectedResourceMetadata);
        router.post(MCP_ROUTE).handler(this::armDiscoveryChallenge);
        // AuthenticationHandler pauses the request while authenticating, so it precedes the
        // BodyHandler. It also binds the Participant to the Vert.x context, which is where
        // handlePost and service invocation read it from.
        router.post(MCP_ROUTE).handler(new AuthenticationHandler(securityService, securityContext,
                                                                 new AuthenticationContext(KinoticAudience.MCP_TOOLS.getClaim())));
        router.post(MCP_ROUTE).handler(BodyHandler.create().setBodyLimit(MAX_BODY_SIZE));
        router.post(MCP_ROUTE).handler(this::handlePost);
        router.route(MCP_ROUTE).handler(ctx -> ctx.response().setStatusCode(405).end());
    }

    /** {@code GET /.well-known/oauth-protected-resource[/mcp]} — RFC 9728 metadata for {@code /mcp}. */
    private void handleProtectedResourceMetadata(RoutingContext ctx) {
        String issuer = authorizationServer.issuer(ctx);
        ctx.json(new JsonObject()
                .put("resource", issuer + MCP_ROUTE)
                .put("authorization_servers", new JsonArray().add(issuer))
                .put("bearer_methods_supported", new JsonArray().add("header"))
                .put("scopes_supported", new JsonArray().add("offline_access")));
    }

    /**
     * Arms the RFC 9728 challenge before authentication runs so it is attached however the 401 is
     * produced. The router's failure handler is registered ahead of any route-level one and would
     * otherwise write the response first.
     */
    private void armDiscoveryChallenge(RoutingContext ctx) {
        ctx.addHeadersEndHandler(_ -> {
            if (ctx.response().getStatusCode() == 401) {
                // points MCP hosts at the document that starts the OAuth discovery flow
                ctx.response().putHeader("WWW-Authenticate", "Bearer resource_metadata=\""
                        + authorizationServer.issuer(ctx) + PROTECTED_RESOURCE_METADATA_ROUTE + MCP_ROUTE + "\"");
            }
        });
        ctx.next();
    }

    private void handlePost(RoutingContext ctx) {
        ScopedParticipant participant = securityContext.requireParticipant(ScopedParticipant.class);
        handle(ctx.body(), participant)
                .onSuccess(response -> {
                    if (response == null) {
                        // a notification gets no response body
                        ctx.response().setStatusCode(202).end();
                    } else {
                        ctx.json(response);
                    }
                })
                .onFailure(throwable -> {
                    log.error("MCP request handling failed", throwable);
                    ctx.response().setStatusCode(500).end();
                });
    }

    // succeeds with null when the request was a notification and no response body must be sent
    private Future<JsonRpcResponse> handle(RequestBody body, ScopedParticipant participant) {
        JsonRpcRequest request;
        try {

            request = body.asPojo(JsonRpcRequest.class);

        } catch (DecodeException e) {
            // a StreamReadException cause is malformed JSON; anything else is valid JSON of the
            // wrong shape, including the batch form the MCP spec removed
            return Future.succeededFuture(e.getCause() instanceof StreamReadException
                                                  ? JsonRpcResponse.error(null, PARSE_ERROR, "Parse error")
                                                  : JsonRpcResponse.error(null, INVALID_REQUEST, "Invalid Request"));
        }

        Future<JsonRpcResponse> ret;

        if (request != null && request.getMethod() != null) {

            Object id = request.getId();
            ObjectNode params = request.getParams() != null ? request.getParams() : jsonMapper.createObjectNode();
            ret = switch (request.getMethod()) {
                case "initialize" -> Future.succeededFuture(JsonRpcResponse.result(id, initialize(params)));
                case "notifications/initialized" -> Future.succeededFuture(null);
                case "ping" -> Future.succeededFuture(JsonRpcResponse.result(id, Map.of()));
                case "tools/list" -> toolsList(id, params, participant);
                case "tools/call" -> toolsCall(id, params, participant);
                default -> Future.succeededFuture(
                        JsonRpcResponse.error(id, METHOD_NOT_FOUND, "Method not found: " + request.getMethod()));
            };

        } else {
            ret = Future.succeededFuture(JsonRpcResponse.error(request != null ? request.getId() : null, INVALID_REQUEST,
                                                               "Invalid Request"));
        }

        return ret;

    }

    private McpInitializeResult initialize(ObjectNode params) {
        String requested = params.path("protocolVersion").asString(null);
        String version = McpJsonRpcHandler.class.getPackage().getImplementationVersion();
        // a supported requested version is echoed; anything else negotiates down to our latest
        return new McpInitializeResult()
                .setProtocolVersion(SUPPORTED_PROTOCOL_VERSIONS.contains(requested) ? requested : LATEST_PROTOCOL_VERSION)
                .setCapabilities(Map.of("tools", Map.of("listChanged", false)))
                .setServerInfo(new McpServerInfo().setName("kinotic-api-gateway")
                                                  .setTitle(SERVER_TITLE)
                                                  .setVersion(version != null ? version : "unknown")
                                                  .setWebsiteUrl(WEBSITE_URL)
                                                  .setIcons(SERVER_ICONS));
    }

    private Future<JsonRpcResponse> toolsList(Object id, ObjectNode params, ScopedParticipant participant) {

        ParticipantScope callerScope = participant.getScope();
        String cursor = params.path("cursor").isString() ? params.get("cursor").asString() : null;
        CursorPageable pageable = Pageable.create(cursor, TOOL_LIST_PAGE_SIZE, Sort.by("id"));

        try {
            // the directory result IS the tools/list wire shape; the query already excluded the internal cri
            return serviceDirectory.findMcpToolsCallableBy(callerScope.organizationId(), callerScope.applicationId(), pageable)
                                   .map(tools -> JsonRpcResponse.result(id, tools));

        } catch (Exception e) {
            // an unreadable cursor fails before the search runs; the spec maps invalid cursors to -32602
            return Future.succeededFuture(JsonRpcResponse.error(id, INVALID_PARAMS, "Invalid cursor"));
        }
    }

    private Future<JsonRpcResponse> toolsCall(Object id, ObjectNode params, ScopedParticipant participant) {

        Future<JsonRpcResponse> ret;
        if (params.path("name").isString()) {

            ObjectNode arguments = params.get("arguments") instanceof ObjectNode argumentsNode
                    ? argumentsNode
                    : jsonMapper.createObjectNode();

            String toolName = params.get("name").asString();
            ParticipantScope callerScope = participant.getScope();
            // resolution uses the caller-visible query, so zone visibility is enforced by the lookup itself
            ret = serviceDirectory.findMcpToolByName(toolName, callerScope.organizationId(), callerScope.applicationId())
                                  .compose(tool -> tool == null
                                          ? Future.failedFuture(new IllegalArgumentException("Unknown tool: " + toolName))
                                          : toolDispatcher.dispatch(tool, arguments, participant))
                                  .map(toolResult -> JsonRpcResponse.result(id, toolResult))
                                  .otherwise(throwable -> {
                                      JsonRpcResponse response;
                                      if (throwable instanceof IllegalArgumentException) {
                                          response = JsonRpcResponse.error(id, INVALID_PARAMS, throwable.getMessage());
                                      } else {
                                          log.error("tools/call failed", throwable);
                                          response = JsonRpcResponse.error(id, INTERNAL_ERROR, "Internal error");
                                      }
                                      return response;
                                  });
        } else {
            ret = Future.succeededFuture(JsonRpcResponse.error(id, INVALID_PARAMS, "tools/call requires a tool name"));
        }
        return ret;
    }
}
