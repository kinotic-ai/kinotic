package org.kinotic.test.tests.log;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.management.api.model.telemetry.LogStream;
import org.kinotic.management.api.model.telemetry.WorkloadLogLine;
import org.kinotic.management.api.model.telemetry.WorkloadLogPage;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.telemetry.LogService;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.kinotic.KinoticTestComposeBoostrap;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Reads a workload's log through {@link LogService#findWorkloadLog} against the test stack's Loki: the
 * lines of the workload's run, oldest first and without terminal styling, paged backward from the
 * run's end, and only for a participant of the workload's organization.
 */
public class WorkloadLogTests extends KinoticTestBase {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @Autowired
    private LogService logService;

    @Autowired
    private WorkloadRepository workloadRepository;

    private Workload workload;

    // the run's lines are written a little before the record's last write, which is where its run ends
    private long base;

    @BeforeEach
    public void seedWorkload() throws Exception {
        base = System.currentTimeMillis() - 20_000;
        workload = await(workloadRepository.createSync(new Workload("log-test-" + suffix(), "image")
                                                               .setOrganizationId(TEST_ORG_ID)
                                                               .setStatus(WorkloadStatus.STOPPED)));
    }

    @AfterEach
    public void removeWorkload() throws Exception {
        await(workloadRepository.deleteById(workload.getId()));
    }

    @Test
    public void readsTheRunsLinesOldestFirstAsATerminalShowsThem() throws Exception {
        // the line endings a Docker json-file line is stored with when Alloy ships it untrimmed
        push("stderr", base + 2, 0, "\u001b[31merror\u001b[39m src/Order.ts(3,1): TS2322\r\n");
        push("stdout", base + 1, 0, "Installing 10%\rInstalling 100%");
        push("stdout", base + 3, 0, "done\n");

        WorkloadLogPage page = awaitLines(3);

        assertEquals(List.of(new WorkloadLogLine(new Date(base + 1), LogStream.STDOUT, "Installing 100%"),
                             new WorkloadLogLine(new Date(base + 2), LogStream.STDERR, "error src/Order.ts(3,1): TS2322"),
                             new WorkloadLogLine(new Date(base + 3), LogStream.STDOUT, "done")),
                     page.getLines());
        assertNull(page.getBefore());
    }

    @Test
    public void pagesBackwardReadingEveryLineOnceWhenTwoShareAMillisecond() throws Exception {
        push("stdout", base + 1, 0, "one");
        push("stdout", base + 2, 0, "two");
        push("stdout", base + 3, 100, "three-a");
        push("stdout", base + 3, 200, "three-b");
        push("stdout", base + 4, 0, "four");
        awaitLines(5);

        assertEquals(List.of("one", "two", "three-a", "three-b", "four"), readAllPages(3));
    }

    @Test
    public void pagesBackwardThroughAMillisecondHoldingMoreLinesThanAPage() throws Exception {
        push("stdout", base + 1, 0, "before");
        for (int i = 1; i <= 4; i++) {
            push("stdout", base + 2, i * 100, "trace-" + i);
        }
        awaitLines(5);

        assertEquals(List.of("before", "trace-1", "trace-2", "trace-3", "trace-4"), readAllPages(3));
    }

    @Test
    public void anotherOrganizationsParticipantReadsNothing() throws Exception {
        OrganizationParticipant other = new DefaultOrganizationParticipant("other-user",
                                                                           "other-org",
                                                                           Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY,
                                                                                  ParticipantConstants.PARTICIPANT_TYPE_USER),
                                                                           List.of("ADMIN"));

        ExecutionException denied = assertThrows(ExecutionException.class,
                () -> await(runAs(other, () -> logService.findWorkloadLog(workload.getId(), null, 10))));
        assertInstanceOf(AuthorizationException.class, denied.getCause());
    }

    @Test
    public void aWorkloadThatDoesNotExistIsDeniedAsAnotherOrganizationsIs() {
        ExecutionException denied = assertThrows(ExecutionException.class,
                () -> await(runAsOrganization(() -> logService.findWorkloadLog("no-such-workload-" + suffix(), null, 10))));
        assertInstanceOf(AuthorizationException.class, denied.getCause());
    }

    // Follows the before cursor from the run's last page to its first, oldest line first
    private List<String> readAllPages(int limit) throws Exception {
        List<String> ret = new ArrayList<>();
        String before = null;
        int pages = 0;
        do {
            String cursor = before;
            WorkloadLogPage page = await(runAsOrganization(() -> logService.findWorkloadLog(workload.getId(), cursor, limit)));
            ret.addAll(0, page.getLines().stream().map(WorkloadLogLine::text).toList());
            before = page.getBefore();
            pages++;
        } while (before != null && pages < 10);
        return ret;
    }

    // Lines become queryable asynchronously once pushed
    private WorkloadLogPage awaitLines(int count) throws Exception {
        WorkloadLogPage ret = null;
        for (int i = 0; i < 30 && (ret == null || ret.getLines().size() < count); i++) {
            if (ret != null) {
                Thread.sleep(500);
            }
            ret = await(runAsOrganization(() -> logService.findWorkloadLog(workload.getId(), null, 100)));
        }
        if (ret.getLines().size() < count) {
            fail("Only " + ret.getLines().size() + " of " + count + " lines became readable");
        }
        return ret;
    }

    // Pushes a line the way a node's shipper does: labelled with its workload and the stream it was written to
    private void push(String stream, long epochMs, int nanos, String line) throws Exception {
        JsonObject body = new JsonObject().put("streams", new JsonArray().add(
                new JsonObject().put("stream", new JsonObject().put("workload_id", workload.getId()).put("stream", stream))
                                .put("values", new JsonArray().add(new JsonArray().add(Long.toString(epochMs * 1_000_000L + nanos))
                                                                                  .add(line)))));
        HttpRequest request = HttpRequest.newBuilder(URI.create(KinoticTestComposeBoostrap.getLokiUrl() + "/loki/api/v1/push"))
                                         .header("Content-Type", "application/json")
                                         .header("X-Scope-OrgID", TEST_ORG_ID)
                                         .POST(HttpRequest.BodyPublishers.ofString(body.encode()))
                                         .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(204, response.statusCode(), response.body());
    }
}
