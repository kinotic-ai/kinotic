package org.kinotic.domain.internal.api.services;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.HttpRequest;
import io.vertx.ext.web.client.HttpResponse;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.config.CloudflareDnsProperties;
import org.kinotic.domain.api.config.KinoticDomainProperties;
import org.kinotic.domain.api.services.OrganizationDnsRecordProvisioner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Creates each organization's records, and removes them with it, as proxied DNS records under the published sites domain, in the Cloudflare
 * zone {@code kinotic.domain.publishedSites.cloudflare.zoneId}: the wildcard {@code *.<org>} for its sites and
 * {@code <org>} for its own host. Each points at a placeholder address because the zone's sites Worker answers
 * every request to it; their existence is what the zone's Total TLS issues the organization's certificates from.
 * A name is looked up before its record is created, and a create the zone refuses as a duplicate finds the record
 * it refused for, so ensuring an organization any number of times, at once or in turn, leaves one record per name,
 * and a record of any type already held under a name, as an operator may make, is left as it is.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(value = "kinotic.domain.publishedSites.cloudflare.enabled", havingValue = "true")
public class CloudflareOrganizationDnsRecordProvisioner implements OrganizationDnsRecordProvisioner {

    private static final String API_BASE_URL = "https://api.cloudflare.com/client/v4";
    /**
     * TEST-NET-1 (RFC 5737): never routed, which is what a host the Worker answers in full points at.
     */
    private static final String PLACEHOLDER_ADDRESS = "192.0.2.1";
    private static final int AUTOMATIC_TTL = 1;

    private final KinoticDomainProperties properties;
    private final Vertx vertx;
    private WebClient webClient;
    // the zone's name, read once: the record names the API lists are the name with the zone appended
    private volatile Future<String> zoneName;

    @PostConstruct
    public void start() {
        CloudflareDnsProperties cloudflare = cloudflare();
        Validate.notBlank(cloudflare.getApiToken(), "kinotic.domain.publishedSites.cloudflare.apiToken is required");
        Validate.notBlank(cloudflare.getZoneId(), "kinotic.domain.publishedSites.cloudflare.zoneId is required");
        Validate.notBlank(sitesDomain(), "kinotic.domain.publishedSites.domain is required");
        webClient = WebClient.create(vertx, new WebClientOptions().setFollowRedirects(false));
    }

    @PreDestroy
    public void stop() {
        if (webClient != null) {
            webClient.close();
        }
    }

    @Override
    public Future<Void> ensure(String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return recordNames(organizationId)
                .compose(names -> Future.all(names.stream().map(name -> ensureRecord(name, organizationId)).toList()))
                .mapEmpty();
    }

    @Override
    public Future<Void> remove(String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return recordNames(organizationId)
                .compose(names -> Future.all(names.stream().map(name -> removeRecord(name, organizationId)).toList()))
                .mapEmpty();
    }

    // only the record createRecord made, which its comment names, so a record an operator made under the name stays
    private Future<Void> removeRecord(String name, String organizationId) {
        return findRecord(name).compose(existing -> existing != null && commentOf(organizationId).equals(existing.getString("comment"))
                ? request(webClient.deleteAbs(zoneUrl("/dns_records/" + existing.getString("id"))))
                        .onSuccess(v -> log.info("Removed the sites record {} of organization {}", name, organizationId))
                        .<Void>mapEmpty()
                : Future.succeededFuture());
    }

    private static String commentOf(String organizationId) {
        return "Sites of organization " + organizationId;
    }

    private Future<Void> ensureRecord(String name, String organizationId) {
        return findRecord(name).compose(existing -> existing != null ? Future.succeededFuture() : createRecord(name, organizationId));
    }

    // the records' full names, *.<org> for the organization's sites and <org> for its own host, each followed by the
    // sites domain's labels within the zone; a wildcard never matches its own label, so the host needs a record of its own
    private Future<List<String>> recordNames(String organizationId) {
        return zoneName().map(zone -> {
            String domain = sitesDomain().toLowerCase(Locale.ROOT);
            Validate.isTrue(domain.equals(zone) || domain.endsWith("." + zone),
                            "The sites domain %s is not in the Cloudflare zone %s", domain, zone);
            return List.of("*." + organizationId + "." + domain, organizationId + "." + domain);
        });
    }

    // of any type: a record an operator made under the name is the name's record, and the one a create conflicts with
    private Future<JsonObject> findRecord(String name) {
        return request(webClient.getAbs(zoneUrl("/dns_records")).addQueryParam("name", name))
                .map(result -> {
                    JsonArray records = result.getJsonArray("result", new JsonArray());
                    return records.isEmpty() ? null : records.getJsonObject(0);
                });
    }

    private Future<Void> createRecord(String name, String organizationId) {
        JsonObject record = new JsonObject()
                .put("type", "A")
                .put("name", name)
                .put("content", PLACEHOLDER_ADDRESS)
                .put("proxied", true)
                .put("ttl", AUTOMATIC_TTL)
                .put("comment", commentOf(organizationId));
        return request(webClient.postAbs(zoneUrl("/dns_records")), record)
                .onSuccess(v -> log.info("Created the sites record {} for organization {}", name, organizationId))
                .<Void>mapEmpty()
                // a concurrent ensure may have created the record between the lookup and this create, which
                // Cloudflare refuses as a duplicate; the record it refused for is the one wanted
                .recover(err -> findRecord(name).compose(existing -> existing != null
                        ? Future.succeededFuture()
                        : Future.failedFuture(err)));
    }

    private Future<String> zoneName() {
        Future<String> ret = zoneName;
        if (ret == null) {
            ret = request(webClient.getAbs(zoneUrl("")))
                    .map(result -> result.getJsonObject("result").getString("name").toLowerCase(Locale.ROOT));
            zoneName = ret;
            // a failed read is not kept, so the next call reads again
            ret.onFailure(err -> zoneName = null);
        }
        return ret;
    }

    private Future<JsonObject> request(HttpRequest<io.vertx.core.buffer.Buffer> request) {
        return authorized(request).send().compose(CloudflareOrganizationDnsRecordProvisioner::result);
    }

    private Future<JsonObject> request(HttpRequest<io.vertx.core.buffer.Buffer> request, JsonObject body) {
        return authorized(request).sendJsonObject(body).compose(CloudflareOrganizationDnsRecordProvisioner::result);
    }

    private HttpRequest<io.vertx.core.buffer.Buffer> authorized(HttpRequest<io.vertx.core.buffer.Buffer> request) {
        return request.bearerTokenAuthentication(cloudflare().getApiToken());
    }

    // Cloudflare answers every call with {success, errors, result}; a refusal names its reasons in errors
    private static Future<JsonObject> result(HttpResponse<io.vertx.core.buffer.Buffer> response) {
        JsonObject body;
        try {
            body = response.bodyAsJsonObject();
        } catch (RuntimeException e) {
            body = null;
        }
        Future<JsonObject> ret;
        if (body != null && Boolean.TRUE.equals(body.getBoolean("success"))) {
            ret = Future.succeededFuture(body);
        } else {
            String errors = body != null ? String.valueOf(body.getJsonArray("errors")) : response.bodyAsString();
            ret = Future.failedFuture(new IllegalStateException("Cloudflare answered " + response.statusCode() + ": " + errors));
        }
        return ret;
    }

    private String zoneUrl(String path) {
        return API_BASE_URL + "/zones/" + cloudflare().getZoneId() + path;
    }

    private String sitesDomain() {
        return properties.getDomain().getPublishedSites().getDomain();
    }

    private CloudflareDnsProperties cloudflare() {
        return properties.getDomain().getPublishedSites().getCloudflare();
    }
}
