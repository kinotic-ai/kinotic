package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.crud.Order;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.system.api.config.KinoticSystemApiProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * The hourly sync of every organization's members to HubSpot as a system job, leaving out every organization whose
 * name has the word "test", "tests" or "testing" in any case, a word being a run of letters. A run makes each enabled
 * member who has signed in a HubSpot contact in the lifecycle stage {@code lead}, found by its email. A contact the run
 * creates gets the member's display name as its name and the organization's name as its company; a contact that
 * already exists keeps the name and company it has in HubSpot. A person who is a member of several organizations gets
 * the organization they joined first. It sends each member's email address and display name and the organization's
 * name. A run sends
 * nothing while the system's {@link FeatureFlag#KINOTIC_CLOUD} flag is off or
 * {@code kinotic.systemApi.hubSpot.accessToken} is unset. A batch HubSpot refuses does not stop the batches after it, and the run fails once they are sent, saying how many
 * contacts were refused. An operator can run it ahead of the schedule.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HubSpotContactSyncJob {

    private static final String API_HOST = "api.hubapi.com";
    private static final String CONTACTS_UPSERT_PATH = "/crm/objects/2026-09/contacts/batch/upsert";
    // the most records HubSpot takes in one batch request
    private static final int BATCH_SIZE = 100;
    private static final int ORGANIZATION_PAGE_SIZE = 100;
    private static final long REQUEST_TIMEOUT_MS = 30_000;
    // the words that mark a test organization; a name is split into words at every character that is not a letter,
    // so "navid-test2" holds "test" and "Contest Co" does not
    private static final Set<String> TEST_ORGANIZATION_WORDS = Set.of("test", "tests", "testing");
    private static final Pattern NON_LETTERS = Pattern.compile("\\P{L}+");

    private final KinoticSystemApiProperties properties;
    private final FeatureFlagService featureFlagService;
    private final OrganizationService organizationService;
    private final ParticipantIdentityService participantIdentityService;
    private final Vertx vertx;
    private WebClient webClient;

    @PostConstruct
    public void start() {
        webClient = WebClient.create(vertx, new WebClientOptions().setDefaultHost(API_HOST)
                                                                  .setDefaultPort(443)
                                                                  .setSsl(true)
                                                                  .setFollowRedirects(false));
    }

    @PreDestroy
    public void stop() {
        webClient.close();
    }

    @Bean
    public JobDefinition hubSpotContactSync() {
        return JobDefinition.create("Sends every organization's members to HubSpot as contacts in the lead stage, while the kinotic.cloud flag is on")
                            .name("hubspot-contact-sync")
                            .version("1")
                            .every(Duration.ofHours(1))
                            .task(Tasks.fromCallable("Send the members of every organization to HubSpot", this::sync));
    }

    /** Completes with the number of contacts sent to HubSpot. */
    private Future<Long> sync() {
        String accessToken = properties.getSystemApi().getHubSpot().getAccessToken();
        if (accessToken == null || accessToken.isBlank()) {
            return Future.succeededFuture(0L);
        }
        return featureFlagService.isEnabled(ParticipantScope.SYSTEM, FeatureFlag.KINOTIC_CLOUD).compose(enabled -> {
            Future<Long> ret;
            if (enabled) {
                Map<String, String> organizationNames = new HashMap<>();
                Map<String, OrganizationParticipantIdentity> earliestByEmail = new HashMap<>();
                ret = collectMembers(organizationNames, earliestByEmail)
                        .compose(v -> sendAll(List.copyOf(earliestByEmail.values()), organizationNames, accessToken));
            } else {
                ret = Future.succeededFuture(0L);
            }
            return ret;
        });
    }

    // Collects, by email, the earliest membership of each enabled member who has signed in, so a person in several
    // organizations is sent once, with the same organization on every run
    private Future<Void> collectMembers(Map<String, String> organizationNames,
                                        Map<String, OrganizationParticipantIdentity> earliestByEmail) {
        return CursorPaging.forEachPage(organizationService::findAll, ORGANIZATION_PAGE_SIZE, Sort.by(Order.asc("id")),
                                        organizations -> {
                                            Future<Void> page = Future.succeededFuture();
                                            for (Organization organization : organizations) {
                                                if (!isTestOrganization(organization)) {
                                                    organizationNames.put(organization.getId(), organization.getName());
                                                    page = page.compose(v -> collectMembers(organization.getId(), earliestByEmail));
                                                }
                                            }
                                            return page;
                                        });
    }

    private Future<Void> collectMembers(String organizationId, Map<String, OrganizationParticipantIdentity> earliestByEmail) {
        return CursorPaging.forEachPage(pageable -> participantIdentityService.findOrganizationUsers(organizationId, pageable),
                                        BATCH_SIZE, Sort.by(Order.asc("id")),
                                        members -> {
                                            for (OrganizationParticipantIdentity member : members) {
                                                if (member.isEnabled() && !member.isPending() && member.getEmail() != null) {
                                                    earliestByEmail.merge(member.getEmail().toLowerCase(Locale.ROOT), member,
                                                                          HubSpotContactSyncJob::earlier);
                                                }
                                            }
                                            return Future.succeededFuture();
                                        });
    }

    // A membership without a creation time sorts after every one that has one, and a tie keeps the first seen
    private static OrganizationParticipantIdentity earlier(OrganizationParticipantIdentity kept,
                                                           OrganizationParticipantIdentity candidate) {
        OrganizationParticipantIdentity ret = kept;
        if (candidate.getCreated() != null
            && (kept.getCreated() == null || candidate.getCreated().before(kept.getCreated()))) {
            ret = candidate;
        }
        return ret;
    }

    /** Completes with the number of contacts sent, or fails after the last batch when HubSpot refused any. */
    private Future<Long> sendAll(List<OrganizationParticipantIdentity> members,
                                 Map<String, String> organizationNames,
                                 String accessToken) {
        AtomicLong sent = new AtomicLong();
        AtomicLong refused = new AtomicLong();
        Future<Void> batches = Future.succeededFuture();
        for (int from = 0; from < members.size(); from += BATCH_SIZE) {
            List<OrganizationParticipantIdentity> batch = members.subList(from, Math.min(from + BATCH_SIZE, members.size()));
            batches = batches.compose(v -> sendBatch(batch, organizationNames, accessToken, sent, refused));
        }
        return batches.compose(v -> {
            Future<Long> ret;
            if (refused.get() == 0) {
                ret = Future.succeededFuture(sent.get());
            } else {
                ret = Future.failedFuture("Sent " + sent.get() + " contacts to HubSpot, but HubSpot refused "
                                          + refused.get() + "; the log names each refused batch's error");
            }
            return ret;
        });
    }

    // A batch HubSpot refuses does not stop the batches after it
    private Future<Void> sendBatch(List<OrganizationParticipantIdentity> batch,
                                   Map<String, String> organizationNames,
                                   String accessToken,
                                   AtomicLong sent,
                                   AtomicLong refused) {
        return upsertContacts(batch, organizationNames, accessToken)
                .onSuccess(v -> sent.addAndGet(batch.size()))
                .recover(err -> {
                    log.warn("HubSpot refused a batch of {} contacts: {}", batch.size(), err.getMessage());
                    refused.addAndGet(batch.size());
                    return Future.succeededFuture();
                });
    }

    private static boolean isTestOrganization(Organization organization) {
        return organization.getName() != null
               && NON_LETTERS.splitAsStream(organization.getName().toLowerCase(Locale.ROOT))
                             .anyMatch(TEST_ORGANIZATION_WORDS::contains);
    }

    // HubSpot's upsert sets every property it is sent on an existing contact as well, so a batch is upserted with only
    // the email and lifecycle stage, and only the contacts that upsert reports as new are sent their name and company
    private Future<Void> upsertContacts(List<OrganizationParticipantIdentity> members,
                                        Map<String, String> organizationNames,
                                        String accessToken) {
        Map<String, OrganizationParticipantIdentity> byEmail = new HashMap<>();
        JsonArray inputs = new JsonArray();
        for (OrganizationParticipantIdentity member : members) {
            byEmail.put(member.getEmail().toLowerCase(Locale.ROOT), member);
            // HubSpot only moves a lifecycle stage forward, so a contact already past lead keeps its stage
            inputs.add(contactInput(member.getEmail(), new JsonObject().put("lifecyclestage", "lead")));
        }
        return upsert(inputs, accessToken).compose(body -> {
            JsonArray created = new JsonArray();
            JsonArray results = body.getJsonArray("results", new JsonArray());
            for (int i = 0; i < results.size(); i++) {
                JsonObject result = results.getJsonObject(i);
                String email = result.getJsonObject("properties", new JsonObject()).getString("email");
                OrganizationParticipantIdentity member = email != null ? byEmail.get(email.toLowerCase(Locale.ROOT)) : null;
                if (result.getBoolean("new", false) && member != null) {
                    created.add(contactInput(member.getEmail(), nameAndCompany(member, organizationNames)));
                }
            }
            Future<Void> ret;
            if (created.isEmpty()) {
                ret = Future.succeededFuture();
            } else {
                ret = upsert(created, accessToken).mapEmpty();
            }
            return ret;
        });
    }

    private static JsonObject nameAndCompany(OrganizationParticipantIdentity member, Map<String, String> organizationNames) {
        JsonObject ret = new JsonObject().put("company", organizationNames.get(member.getOrganizationId()));
        if (member.getDisplayName() != null && !member.getDisplayName().isBlank()) {
            // a display name is one field; its first word is sent as the first name and the rest as the last
            String[] names = member.getDisplayName().trim().split("\\s+", 2);
            ret.put("firstname", names[0]);
            if (names.length == 2) {
                ret.put("lastname", names[1]);
            }
        }
        return ret;
    }

    private static JsonObject contactInput(String email, JsonObject properties) {
        return new JsonObject().put("idProperty", "email")
                               .put("id", email)
                               .put("properties", properties.put("email", email));
    }

    private Future<JsonObject> upsert(JsonArray inputs, String accessToken) {
        return webClient.post(CONTACTS_UPSERT_PATH)
                        .timeout(REQUEST_TIMEOUT_MS)
                        .bearerTokenAuthentication(accessToken)
                        .sendJsonObject(new JsonObject().put("inputs", inputs))
                        .compose(response -> {
                            Future<JsonObject> ret;
                            if (response.statusCode() == 200) {
                                ret = Future.succeededFuture(response.bodyAsJsonObject());
                            } else {
                                ret = Future.failedFuture("HTTP " + response.statusCode() + ": " + response.bodyAsString());
                            }
                            return ret;
                        });
    }
}
