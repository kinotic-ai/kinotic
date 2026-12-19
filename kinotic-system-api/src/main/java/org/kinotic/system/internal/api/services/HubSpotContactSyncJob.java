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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * The hourly sync of every organization's members to HubSpot as a system job, leaving out every organization whose
 * name has the word "test", "tests" or "testing" in any case, a word being a run of letters. A run makes each enabled member who
 * has signed in a HubSpot contact in the lifecycle stage {@code lead}, found by its email, with the organization as
 * its company. It sends each member's email address and display name and the organization's name. A run sends nothing while the system's {@link FeatureFlag#KINOTIC_CLOUD} flag is off or
 * {@code kinotic.systemApi.hubSpot.accessToken} is unset, and stops sending once the flag is turned off. A run that
 * could not send an organization's members goes on with the other organizations and fails once they are sent, naming
 * each organization it could not send. An operator can run it ahead of the schedule.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HubSpotContactSyncJob {

    private static final String API_HOST = "api.hubapi.com";
    private static final String CONTACTS_UPSERT_PATH = "/crm/objects/2026-09/contacts/batch/upsert";
    // the most records HubSpot takes in one batch request
    private static final int BATCH_SIZE = 100;
    // a private app may make about a hundred requests in ten seconds, so the organizations of a page are synced
    // one after another
    private static final int ORGANIZATION_PAGE_SIZE = 20;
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

    /** Completes with the number of members sent to HubSpot. */
    private Future<Long> sync() {
        String accessToken = properties.getSystemApi().getHubSpot().getAccessToken();
        if (accessToken == null || accessToken.isBlank()) {
            return Future.succeededFuture(0L);
        }
        AtomicLong sent = new AtomicLong();
        List<String> failed = new ArrayList<>();
        return CursorPaging.forEachPage(organizationService::findAll, ORGANIZATION_PAGE_SIZE, Sort.by(Order.asc("id")),
                                        organizations -> syncPage(organizations, accessToken, sent, failed))
                           .compose(v -> {
                               Future<Long> ret;
                               if (failed.isEmpty()) {
                                   ret = Future.succeededFuture(sent.get());
                               } else {
                                   ret = Future.failedFuture("Sent " + sent.get() + " members, but could not send the members of "
                                                             + failed.size() + " organizations: " + String.join("; ", failed));
                               }
                               return ret;
                           });
    }

    // The flag is read again for every page, so turning kinotic.cloud off stops a run before its next page is sent
    private Future<Void> syncPage(List<Organization> organizations, String accessToken, AtomicLong sent, List<String> failed) {
        return featureFlagService.isEnabled(ParticipantScope.SYSTEM, FeatureFlag.KINOTIC_CLOUD)
                                 .compose(enabled -> {
                                     Future<Void> page = Future.succeededFuture();
                                     if (enabled) {
                                         for (Organization organization : organizations) {
                                             if (isTestOrganization(organization)) {
                                                 continue;
                                             }
                                             // one organization HubSpot refuses does not stop the organizations after it
                                             page = page.compose(v -> syncOrganization(organization, accessToken)
                                                                          .onSuccess(sent::addAndGet)
                                                                          .<Void>mapEmpty()
                                                                          .recover(err -> {
                                                                              log.warn("Could not send the members of organization {} to HubSpot: {}",
                                                                                       organization.getId(), err.getMessage());
                                                                              failed.add(organization.getId() + ": " + err.getMessage());
                                                                              return Future.succeededFuture();
                                                                          }));
                                         }
                                     }
                                     return page;
                                 });
    }

    private static boolean isTestOrganization(Organization organization) {
        return organization.getName() != null
               && NON_LETTERS.splitAsStream(organization.getName().toLowerCase(Locale.ROOT))
                             .anyMatch(TEST_ORGANIZATION_WORDS::contains);
    }

    /** Completes with the number of the organization's members sent. */
    private Future<Long> syncOrganization(Organization organization, String accessToken) {
        AtomicLong sent = new AtomicLong();
        return CursorPaging.forEachPage(pageable -> participantIdentityService.findOrganizationUsers(organization.getId(), pageable),
                                        BATCH_SIZE, Sort.by(Order.asc("id")),
                                        members -> {
                                            List<OrganizationParticipantIdentity> admins = members.stream()
                                                                                                  .filter(member -> member.isEnabled() && !member.isPending())
                                                                                                  .toList();
                                            Future<Void> ret;
                                            if (admins.isEmpty()) {
                                                ret = Future.succeededFuture();
                                            } else {
                                                sent.addAndGet(admins.size());
                                                ret = upsertContacts(organization, admins, accessToken);
                                            }
                                            return ret;
                                        })
                           .map(v -> sent.get());
    }

    private Future<Void> upsertContacts(Organization organization,
                                        List<OrganizationParticipantIdentity> members,
                                        String accessToken) {
        JsonArray inputs = new JsonArray();
        for (OrganizationParticipantIdentity member : members) {
            JsonObject contactProperties = new JsonObject().put("email", member.getEmail())
                                                           .put("company", organization.getName())
                                                           // HubSpot only moves a lifecycle stage forward, so a
                                                           // contact already past lead keeps its stage
                                                           .put("lifecyclestage", "lead");
            if (member.getDisplayName() != null && !member.getDisplayName().isBlank()) {
                // a display name is one field; its first word is sent as the first name and the rest as the last,
                // and an empty last name clears one a longer display name set before
                String[] names = member.getDisplayName().trim().split("\\s+", 2);
                contactProperties.put("firstname", names[0])
                                 .put("lastname", names.length == 2 ? names[1] : "");
            }
            inputs.add(new JsonObject().put("idProperty", "email")
                                       .put("id", member.getEmail())
                                       .put("properties", contactProperties));
        }
        return webClient.post(CONTACTS_UPSERT_PATH)
                        .timeout(REQUEST_TIMEOUT_MS)
                        .bearerTokenAuthentication(accessToken)
                        .sendJsonObject(new JsonObject().put("inputs", inputs))
                        .compose(response -> {
                            Future<Void> ret;
                            if (response.statusCode() == 200) {
                                ret = Future.succeededFuture();
                            } else {
                                ret = Future.failedFuture("HubSpot refused the members of organization " + organization.getId()
                                                          + " with HTTP " + response.statusCode() + ": " + response.bodyAsString());
                            }
                            return ret;
                        });
    }
}
