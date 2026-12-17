package org.kinotic.test.support.kinotic;

import org.kinotic.test.support.system.NodeFixtures;
import io.vertx.core.Context;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.test.support.sample.TestDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Test base for tests that need the Kinotic stack (Elasticsearch + kinotic-migration + Loki)
 * via Docker Compose (compose.kinotic-test.yml).
 * Uses Testcontainers Docker Compose support.
 */
@ContextConfiguration(initializers = KinoticTestContextInitializer.class)
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class KinoticTestBase {

    /**
     * The organization the test fixtures belong to: the one the test stack's migrations seed, so a service that
     * requires the organization to exist finds it. Scoped CRUD services derive Elasticsearch routing keys and id
     * prefixes from this value, so all test entities are co-located under one organization.
     */
    public static final String TEST_ORG_ID = "test-org";

    /**
     * Default application id used by test fixtures. Matches the Application that the sample
     * {@link TestDataService} creates its EntityDefinitions under.
     */
    public static final String TEST_APP_ID = TestDataService.SAMPLE_APP_ID;

    /**
     * The {@link OrganizationParticipant} that {@link #runAsOrganization(Supplier)} binds to
     * the current Vert.x context. Carries {@link #TEST_ORG_ID} so that org-scoped services
     * accept and filter test fixtures under a single organization.
     */
    public static final OrganizationParticipant TEST_ORGANIZATION_PARTICIPANT =
            new DefaultOrganizationParticipant("test-user",
                                               TEST_ORG_ID,
                                               Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                      ParticipantConstants.PARTICIPANT_TYPE_USER),
                                               List.of("ADMIN"));

    @Autowired
    protected Vertx vertx;

    @Autowired
    protected SecurityContext securityContext;

    /**
     * Builds an {@link ApplicationParticipant} for use as an {@code EntityContext} participant,
     * scoped to {@link #TEST_ORG_ID}/{@link #TEST_APP_ID}. The {@code tenantId} selects which
     * slice of the Application's end-user data the participant's entity operations read and write.
     *
     * @param tenantId the tenant slice the participant belongs to
     * @param id       the participant identity
     */
    public static ApplicationParticipant applicationParticipant(String tenantId, String id) {
        return new DefaultApplicationParticipant(id,
                                                 TEST_ORG_ID,
                                                 TEST_APP_ID,
                                                 tenantId,
                                                 Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                        ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                 List.of("USER"));
    }

    /**
     * Builds an {@link ApplicationParticipant} with tenant {@code "kinotic"} and id
     * {@code "dummy"}, for single-tenant tests that don't exercise tenant isolation.
     */
    public static ApplicationParticipant applicationParticipant() {
        return applicationParticipant("kinotic", "dummy");
    }

    /**
     * Runs the supplied async operation on a Vert.x context with
     * {@link #TEST_ORGANIZATION_PARTICIPANT} bound, so that org-scoped services resolve
     * {@link #TEST_ORG_ID} from the current participant. This lets tests exercise scoped
     * services without authenticating through the gateway.
     */
    protected <T> Future<T> runAsOrganization(Supplier<Future<T>> supplier) {
        return runAs(TEST_ORGANIZATION_PARTICIPANT, supplier);
    }

    /**
     * Runs the supplied async operation on a Vert.x context with the given participant bound, as
     * {@link #runAsOrganization(Supplier)} does with {@link #TEST_ORGANIZATION_PARTICIPANT}.
     */
    protected <T> Future<T> runAs(ScopedParticipant participant, Supplier<Future<T>> supplier) {
        return runAs(vertx, securityContext, participant, supplier);
    }

    /**
     * Runs the supplied async operation on a Vert.x context of {@code vertx} with the given participant
     * bound, for a test fixture that calls the server as a participant of its own.
     */
    public static <T> Future<T> runAs(Vertx vertx, SecurityContext securityContext, ScopedParticipant participant,
                                      Supplier<Future<T>> supplier) {
        Promise<T> promise = Promise.promise();
        Context context = vertx.getOrCreateContext();
        context.runOnContext(v -> {
            securityContext.setParticipant(context, participant);
            try {
                supplier.get().onComplete(promise);
            } catch (Throwable t) {
                // a service that throws synchronously would otherwise leave the promise uncompleted, hanging the test
                promise.fail(t);
            }
        });
        return promise.future();
    }

    /** Runs the supplied operation as the machine of node {@code nodeId}, the way its vm-manager calls the server. */
    protected <T> Future<T> runAsNode(String nodeId, Supplier<Future<T>> supplier) {
        return runAs(NodeFixtures.machine(nodeId), supplier);
    }

    /** The result of {@code future}, waited for as long as a test's call to a service may take. */
    protected static <T> T await(Future<T> future) throws Exception {
        return future.toCompletionStage().toCompletableFuture().get(30, TimeUnit.SECONDS);
    }

    /** Eight random hex characters, which make a fixture's name or id a test's own. */
    protected static String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
