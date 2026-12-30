package org.kinotic.management.internal.api.services.telemetry;

import io.vertx.core.Future;
import io.vertx.core.buffer.Buffer;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.management.api.model.telemetry.LogQuery;
import org.kinotic.management.api.model.telemetry.ServerLogQuery;
import org.kinotic.management.api.model.telemetry.TelemetryTenant;
import org.kinotic.management.api.services.telemetry.LokiClient;
import reactor.core.publisher.Flux;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Covers {@link DefaultLogService} authorization and tenant resolution: organization
 * participants may only read their own organization's logs, system participants may read any
 * organization's, and the system's own (no organization) resolve to the system tenant. No
 * workload record takes part, so a destroyed workload's logs read the same way. A server's logs,
 * every node's or one node's, are read from the system tenant by a system participant alone.
 */
class DefaultLogServiceTest extends ParticipantCallTest {

    private final RecordingLokiClient lokiClient = new RecordingLokiClient();
    // findWorkloadLog reads the workload's record, so WorkloadLogTests covers it against a real repository
    private final DefaultLogService service = new DefaultLogService(lokiClient, tenantAccess, null, JsonMapper.builder().build());

    @Test
    void organizationParticipantReadsItsOwnWorkload() throws Throwable {
        callAs(ACME_USER, () -> service.history(query("acme", "wl-acme")));

        assertEquals("acme", lokiClient.tenant);
        assertEquals("{workload_id=\"wl-acme\"}", lokiClient.query);
        assertEquals(1_000L, lokiClient.start);
        assertEquals(2_000L, lokiClient.end);
        assertEquals(50, lokiClient.limit);
    }

    @Test
    void organizationParticipantMayNotReadAnotherOrganizationsWorkload() {
        assertInstanceOf(AuthorizationException.class,
                         failureOf(ACME_USER, () -> service.history(query("globex", "wl-globex"))));
    }

    @Test
    void organizationParticipantMayNotReadSystemWorkloads() {
        assertInstanceOf(AuthorizationException.class,
                         failureOf(ACME_USER, () -> service.history(query(null, "wl-system"))));
    }

    @Test
    void systemParticipantReadsAnyOrganizationsWorkload() throws Throwable {
        callAs(SYSTEM_PARTICIPANT, () -> service.history(query("acme", "wl-acme")));

        assertEquals("acme", lokiClient.tenant);
    }

    @Test
    void systemWorkloadsResolveToTheSystemTenant() throws Throwable {
        callAs(SYSTEM_PARTICIPANT, () -> service.history(query(null, "wl-system")));

        assertEquals(TelemetryTenant.SYSTEM, lokiClient.tenant);
    }

    @Test
    void workloadIdIsQuotedIntoTheSelector() throws Throwable {
        callAs(ACME_USER, () -> service.history(query("acme", "wl\"} or {tenant=\"globex")));

        assertEquals("{workload_id=\"wl\\\"} or {tenant=\\\"globex\"}", lokiClient.query);
    }

    @Test
    void tailResolvesTheTenantAndQuery() throws Throwable {
        callAs(ACME_USER, () -> Future.fromCompletionStage(service.tail("acme", "wl-acme", 1_000L).collectList().toFuture(),
                                                           vertx.getOrCreateContext()));

        assertEquals("acme", lokiClient.tenant);
        assertEquals("{workload_id=\"wl-acme\"}", lokiClient.query);
        assertEquals(1_000L, lokiClient.start);
    }

    @Test
    void tailOfAnotherOrganizationIsRefused() {
        assertInstanceOf(AuthorizationException.class,
                         failureOf(ACME_USER, () -> Future.fromCompletionStage(service.tail("globex", "wl-globex", 1_000L).collectList().toFuture(),
                                                                               vertx.getOrCreateContext())));
    }

    @Test
    void systemParticipantReadsServerLogsFromTheSystemTenant() throws Throwable {
        callAs(SYSTEM_PARTICIPANT, () -> service.serverHistory(serverQuery("kinotic-server-system", null)));

        assertEquals(TelemetryTenant.SYSTEM, lokiClient.tenant);
        assertEquals("{service_name=\"kinotic-server-system\"}", lokiClient.query);
        assertEquals(1_000L, lokiClient.start);
        assertEquals(2_000L, lokiClient.end);
        assertEquals(50, lokiClient.limit);
    }

    @Test
    void organizationParticipantMayNotReadServerLogs() {
        assertInstanceOf(AuthorizationException.class,
                         failureOf(ACME_USER, () -> service.serverHistory(serverQuery("kinotic-server-system", null))));
    }

    @Test
    void serverInstanceNarrowsTheSelectorToOneNode() throws Throwable {
        callAs(SYSTEM_PARTICIPANT, () -> service.serverHistory(serverQuery("kinotic-server-app", "kinotic-server-app-7d9f8-x2k4q")));

        assertEquals(TelemetryTenant.SYSTEM, lokiClient.tenant);
        assertEquals("{service_name=\"kinotic-server-app\", service_instance_id=\"kinotic-server-app-7d9f8-x2k4q\"}",
                     lokiClient.query);
    }

    @Test
    void serverInstanceIsQuotedIntoTheSelector() throws Throwable {
        callAs(SYSTEM_PARTICIPANT, () -> service.serverHistory(serverQuery("svc", "node\"} or {workload_id=~\".+")));

        assertEquals("{service_name=\"svc\", service_instance_id=\"node\\\"} or {workload_id=~\\\".+\"}", lokiClient.query);
    }

    @Test
    void serverTailResolvesTheSystemTenantAndQuery() throws Throwable {
        callAs(SYSTEM_PARTICIPANT, () -> Future.fromCompletionStage(service.tailServer("kinotic-server-app", "kinotic-server-app-7d9f8-x2k4q", 1_000L)
                                                                          .collectList()
                                                                          .toFuture(),
                                                                   vertx.getOrCreateContext()));

        assertEquals(TelemetryTenant.SYSTEM, lokiClient.tenant);
        assertEquals("{service_name=\"kinotic-server-app\", service_instance_id=\"kinotic-server-app-7d9f8-x2k4q\"}",
                     lokiClient.query);
        assertEquals(1_000L, lokiClient.start);
    }

    @Test
    void serverTailByAnOrganizationParticipantIsRefused() {
        assertInstanceOf(AuthorizationException.class,
                         failureOf(ACME_USER, () -> Future.fromCompletionStage(service.tailServer("kinotic-server-app", null, 1_000L).collectList().toFuture(),
                                                                               vertx.getOrCreateContext())));
    }

    private static ServerLogQuery serverQuery(String telemetryServiceName, String telemetryServiceInstanceId) {
        return new ServerLogQuery().setTelemetryServiceName(telemetryServiceName)
                                   .setTelemetryServiceInstanceId(telemetryServiceInstanceId)
                                   .setStart(1_000L)
                                   .setEnd(2_000L)
                                   .setLimit(50);
    }

    private static LogQuery query(String organizationId, String workloadId) {
        return new LogQuery().setOrganizationId(organizationId).setWorkloadId(workloadId).setStart(1_000L).setEnd(2_000L).setLimit(50);
    }

    private static class RecordingLokiClient implements LokiClient {

        String tenant;
        String query;
        long start;
        long end;
        int limit;

        @Override
        public Future<Buffer> queryRange(String tenant, String query, Instant start, Instant end, int limit) {
            this.tenant = tenant;
            this.query = query;
            this.start = start.toEpochMilli();
            this.end = end.toEpochMilli();
            this.limit = limit;
            return Future.succeededFuture(Buffer.buffer("history"));
        }

        @Override
        public Flux<Buffer> tail(String tenant, String query, long start) {
            this.tenant = tenant;
            this.query = query;
            this.start = start;
            return Flux.empty();
        }

        @Override
        public Future<Void> delete(String tenant, String query, long start, long end) {
            throw new UnsupportedOperationException();
        }
    }
}
