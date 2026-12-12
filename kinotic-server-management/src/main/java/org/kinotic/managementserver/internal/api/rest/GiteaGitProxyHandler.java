package org.kinotic.managementserver.internal.api.rest;

import io.vertx.core.Vertx;
import io.vertx.core.http.HttpClient;
import io.vertx.core.http.HttpClientResponse;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.core.http.PoolOptions;
import io.vertx.core.http.RequestOptions;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.service.SuppliesGatewayRoutes;
import org.kinotic.management.api.config.GiteaProperties;
import org.kinotic.management.api.services.GiteaStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code /git/<owner>/<repo>.git/...}: forwards Git's smart HTTP requests (ref discovery, fetch and push) to the
 * system's Gitea, so a repository hosted there is cloned and pushed through the management server's API host with a
 * token {@code ProjectRepoCredentialService.issueWriteToken} issued, and Gitea itself is reachable from the servers
 * alone. Gitea authorizes each request by its token, presented as the password of
 * {@link GiteaProperties#GIT_TOKEN_USERNAME}; a credential of any other user answers 401 and any other path 404.
 * A push to a repository of an organization that {@link GiteaStorageService#hasRoom has no room} is refused with the
 * reason, and fetches go on.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty("kinotic.managementApi.gitea.apiUrl")
public class GiteaGitProxyHandler implements SuppliesGatewayRoutes {

    // Git's smart HTTP endpoints of one repository, and nothing else Gitea serves
    private static final Pattern GIT_PATH = Pattern.compile(
            "^" + GiteaProperties.GIT_PROXY_PATH
            + "/(?<owner>[A-Za-z0-9_.-]+)/[A-Za-z0-9_.-]+\\.git/(?<endpoint>info/refs|git-upload-pack|git-receive-pack)$");
    private static final String REF_DISCOVERY = "info/refs";
    // Git's service that takes a push, which ref discovery names when a push follows it
    private static final String RECEIVE_PACK = "git-receive-pack";

    // The headers Git's smart HTTP protocol depends on, in each direction
    private static final List<String> REQUEST_HEADERS = List.of(
            "Authorization", "Content-Type", "Content-Encoding", "Content-Length", "Accept", "Accept-Encoding",
            "Git-Protocol", "User-Agent");
    private static final List<String> RESPONSE_HEADERS = List.of(
            "Content-Type", "Content-Encoding", "Content-Length", "Cache-Control", "Expires", "Pragma",
            "WWW-Authenticate");

    // A clone or push holds its connection to Gitea for the whole transfer, and one more than this waits for one to end
    private static final int MAX_GITEA_CONNECTIONS = 50;

    private final Vertx vertx;
    private final GiteaProperties giteaProperties;
    private final GiteaStorageService giteaStorageService;
    private HttpClient httpClient;

    @PostConstruct
    public void start() {
        httpClient = vertx.createHttpClient(new PoolOptions().setHttp1MaxSize(MAX_GITEA_CONNECTIONS));
    }

    @PreDestroy
    public void stop() {
        if (httpClient != null) {
            httpClient.close();
        }
    }

    @Override
    public void mountRoutes(Router router) {
        router.route(GiteaProperties.GIT_PROXY_PATH + "/*").handler(this::handleGit);
    }

    private void handleGit(RoutingContext ctx) {
        HttpServerRequest request = ctx.request();
        Matcher path = GIT_PATH.matcher(request.path());
        if (!path.matches()) {
            ctx.response().setStatusCode(404).end();
            return;
        }
        // Gitea takes any account's password for Git, its administrator's included, so only a credential presented
        // the way a repository's token is reaches it
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && !presentsToken(authorization)) {
            ctx.response().setStatusCode(401).putHeader("WWW-Authenticate", "Basic realm=\"Kinotic\"").end();
            return;
        }
        // Held until Gitea's request is open, so no byte of a push is read before it can be forwarded
        request.pause();
        String endpoint = path.group("endpoint");
        boolean push = RECEIVE_PACK.equals(endpoint) || RECEIVE_PACK.equals(request.getParam("service"));
        // A request with no credential costs Gitea a 401 and nothing else, so only one that presents a token is
        // worth a look at the organization's storage
        if (push && authorization != null) {
            giteaStorageService.hasRoom(path.group("owner"))
                               .onSuccess(hasRoom -> {
                                   if (hasRoom) {
                                       forward(ctx);
                                   } else {
                                       refusePush(ctx, endpoint);
                                   }
                               })
                               .onFailure(err -> {
                                   log.warn("Finding the storage {} uses on Gitea failed", path.group("owner"), err);
                                   endUnread(ctx, 502, null);
                               });
        } else {
            forward(ctx);
        }
    }

    private void forward(RoutingContext ctx) {
        HttpServerRequest request = ctx.request();
        String giteaUri = request.uri().substring(GiteaProperties.GIT_PROXY_PATH.length());
        RequestOptions options = new RequestOptions().setMethod(request.method())
                                                     .setAbsoluteURI(giteaProperties.getApiUrl() + giteaUri);
        REQUEST_HEADERS.forEach(name -> {
            String value = request.getHeader(name);
            if (value != null) {
                options.putHeader(name, value);
            }
        });
        httpClient.request(options)
                  .compose(giteaRequest -> giteaRequest.send(request))
                  .onSuccess(giteaResponse -> relay(giteaResponse, ctx.response()))
                  .onFailure(err -> {
                      log.warn("Forwarding {} {} to Gitea failed", request.method(), request.path(), err);
                      if (!ctx.response().headWritten()) {
                          ctx.response().setStatusCode(502).end();
                      } else {
                          ctx.response().reset();
                      }
                  });
    }

    // Refuses a push of an organization that is at its storage limit
    private void refusePush(RoutingContext ctx, String endpoint) {
        String reason = "Kinotic hosts " + giteaProperties.getOrganizationStorageLimit().toMegabytes()
                        + " MB of repositories for an organization, and yours hold that much."
                        + " Move a project to GitHub or delete one to push again.";
        if (REF_DISCOVERY.equals(endpoint)) {
            // A push starts with ref discovery, and Git shows its user the ERR packet of an advertisement
            ctx.response()
               .putHeader(HttpHeaders.CONTENT_TYPE, "application/x-" + RECEIVE_PACK + "-advertisement")
               .putHeader(HttpHeaders.CACHE_CONTROL, "no-cache")
               .end(packet("# service=" + RECEIVE_PACK + "\n") + "0000" + packet("ERR " + reason + "\n"));
        } else {
            endUnread(ctx, 403, reason);
        }
    }

    // Answers a request whose body is left unread, which the connection cannot be reused after
    private static void endUnread(RoutingContext ctx, int status, String body) {
        ctx.response()
           .setStatusCode(status)
           .end(body == null ? "" : body)
           .eventually(() -> ctx.request().connection().close());
    }

    // A line of Git's packet format: its length in four hex digits, counting them, then the line
    private static String packet(String line) {
        return String.format("%04x", line.getBytes(StandardCharsets.UTF_8).length + 4) + line;
    }

    // Whether the header is HTTP Basic for GIT_TOKEN_USERNAME, whose password Gitea reads as a token
    private static boolean presentsToken(String authorization) {
        boolean ret = false;
        if (authorization.regionMatches(true, 0, "Basic ", 0, 6)) {
            try {
                String credentials = new String(Base64.getDecoder().decode(authorization.substring(6).trim()),
                                                StandardCharsets.UTF_8);
                ret = credentials.startsWith(GiteaProperties.GIT_TOKEN_USERNAME + ":");
            } catch (IllegalArgumentException e) {
                // not Base64: no credential
            }
        }
        return ret;
    }

    private static void relay(HttpClientResponse giteaResponse, HttpServerResponse response) {
        response.setStatusCode(giteaResponse.statusCode());
        RESPONSE_HEADERS.forEach(name -> {
            String value = giteaResponse.getHeader(name);
            if (value != null) {
                response.putHeader(name, value);
            }
        });
        if (giteaResponse.getHeader("Content-Length") == null) {
            response.setChunked(true);
        }
        // Reset rather than end on failure, so a transfer Gitea cut short never reads as complete
        giteaResponse.pipe()
                     .endOnFailure(false)
                     .to(response)
                     .onFailure(err -> {
                         log.warn("Relaying Gitea's response failed", err);
                         response.reset();
                     });
    }

}
