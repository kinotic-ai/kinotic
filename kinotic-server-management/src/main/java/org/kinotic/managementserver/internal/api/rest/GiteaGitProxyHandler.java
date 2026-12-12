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
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;

/**
 * {@code /git/<owner>/<repo>.git/...}: forwards Git's smart HTTP requests (ref discovery, fetch and push) to the
 * system's Gitea, so a repository hosted there is cloned and pushed through the management server's API host with a
 * token {@code ProjectRepoCredentialService.issueWriteToken} issued, and Gitea itself is reachable from the servers
 * alone. Gitea authorizes each request by its token, presented as the password of
 * {@link GiteaProperties#GIT_TOKEN_USERNAME}; a credential of any other user answers 401 and any other path 404.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty("kinotic.managementApi.gitea.apiUrl")
public class GiteaGitProxyHandler implements SuppliesGatewayRoutes {

    // Git's smart HTTP endpoints of one repository, and nothing else Gitea serves
    private static final Pattern GIT_PATH = Pattern.compile(
            "^" + GiteaProperties.GIT_PROXY_PATH + "/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+\\.git/(info/refs|git-upload-pack|git-receive-pack)$");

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
        if (!GIT_PATH.matcher(request.path()).matches()) {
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
