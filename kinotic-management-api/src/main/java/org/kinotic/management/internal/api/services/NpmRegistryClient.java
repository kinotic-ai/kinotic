package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.http.PoolOptions;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * The calls the system makes to the public npm registry.
 */
@Component
@RequiredArgsConstructor
public class NpmRegistryClient {

    private static final String REGISTRY_HOST = "registry.npmjs.org";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    // a call's timeout runs while it waits for a connection, so a project's hundreds of packages need more than the
    // default 5 of them
    private static final int MAX_CONNECTIONS = 20;

    private final Vertx vertx;
    private WebClient webClient;

    @PostConstruct
    public void start() {
        webClient = WebClient.create(vertx, new WebClientOptions().setDefaultHost(REGISTRY_HOST)
                                                                  .setDefaultPort(443)
                                                                  .setSsl(true),
                                     new PoolOptions().setHttp1MaxSize(MAX_CONNECTIONS));
    }

    @PreDestroy
    public void stop() {
        if (webClient != null) {
            webClient.close();
        }
    }

    /**
     * @param packageName the package's full name, its scope included
     * @return the version the package's {@code latest} tag names, or null when the registry has no such package
     */
    public Future<String> findLatestVersion(String packageName) {
        // encoded whole, so a name read from a repository stays one segment of the path
        String uri = "/" + URLEncoder.encode(packageName, StandardCharsets.UTF_8) + "/latest";
        return webClient.get(uri).timeout(TIMEOUT.toMillis()).send().map(response -> {
            String ret;
            if (response.statusCode() == 200) {
                ret = response.bodyAsJsonObject().getString("version");
            } else if (response.statusCode() == 404) {
                ret = null;
            } else {
                throw new IllegalStateException("npm answered " + response.statusCode() + " for the package " + packageName);
            }
            return ret;
        });
    }

}
