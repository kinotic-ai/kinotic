package org.kinotic.management.internal.api.services.telemetry;

import io.vertx.core.Future;
import io.vertx.core.buffer.Buffer;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.Participant;
import org.kinotic.management.api.model.telemetry.LogQuery;
import org.kinotic.management.api.model.telemetry.LogStream;
import org.kinotic.management.api.model.telemetry.ServerLogQuery;
import org.kinotic.management.api.model.telemetry.TelemetryTenant;
import org.kinotic.management.api.model.telemetry.WorkloadLogLine;
import org.kinotic.management.api.model.telemetry.WorkloadLogPage;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.telemetry.LogService;
import org.kinotic.management.api.services.telemetry.LokiClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Default {@link LogService} that reads a workload's logs from the Loki tenant of the organization named
 * by each call, and a server's from the system's tenant, provided {@link TenantAccess} admits the caller.
 */
@Component
@RequiredArgsConstructor
public class DefaultLogService implements LogService {

    private static final int MAX_WORKLOAD_LOG_LINES = 500;
    private static final int MAX_LINE_LENGTH = 2_000;
    // Log lines carry the VM's clock and ship after the fact, so a run's window reaches a little past both ends
    private static final long RUN_MARGIN_MS = 60_000;
    // CSI sequences, then OSC, DCS, APC and PM strings, then every other escape, as the console's LogView parses them
    private static final Pattern ANSI_ESCAPE = Pattern.compile(
            "\\x1b\\[[0-?]*[ -/]*[@-~]|\\x1b[\\]P_^X][^\\x07\\x1b]*(?:\\x07|\\x1b\\\\)?|\\x1b[ -/]*[0-~]?");
    // The C0 controls a log line can carry besides tab and carriage return, which draw nothing
    private static final Pattern INVISIBLE_CONTROLS = Pattern.compile("[\\x00-\\x08\\x0b\\x0c\\x0e-\\x1f\\x7f]");

    private final LokiClient lokiClient;
    private final TenantAccess tenantAccess;
    private final WorkloadRepository workloadRepository;
    private final JsonMapper jsonMapper;

    @Override
    public Flux<Buffer> tail(String organizationId, String workloadId, long start) {
        Flux<Buffer> ret;
        try {
            Validate.notBlank(workloadId, "workloadId cannot be blank");
            // Authorization runs before subscription: the participant is read from the calling Vert.x context
            String tenant = tenantAccess.readableTenant(tenantAccess.currentParticipant(), organizationId);
            ret = lokiClient.tail(tenant, TelemetryTenant.workloadLogSelector(workloadId), start);
        } catch (Exception e) {
            ret = Flux.error(e);
        }
        return ret;
    }

    @Override
    public Future<Buffer> history(LogQuery query) {
        Future<Buffer> ret;
        try {
            Validate.notNull(query, "LogQuery cannot be null");
            Validate.notBlank(query.getWorkloadId(), "workloadId cannot be blank");
            String tenant = tenantAccess.readableTenant(tenantAccess.currentParticipant(), query.getOrganizationId());
            ret = lokiClient.queryRange(tenant,
                                        TelemetryTenant.workloadLogSelector(query.getWorkloadId()),
                                        Instant.ofEpochMilli(query.getStart()),
                                        Instant.ofEpochMilli(query.getEnd()),
                                        query.getLimit());
        } catch (Exception e) {
            ret = Future.failedFuture(e);
        }
        return ret;
    }

    @Override
    public Future<WorkloadLogPage> findWorkloadLog(String workloadId, String before, int limit) {
        Future<WorkloadLogPage> ret;
        try {
            Validate.notBlank(workloadId, "workloadId cannot be blank");
            Validate.inclusiveBetween(1, MAX_WORKLOAD_LOG_LINES, limit, "limit must be between 1 and " + MAX_WORKLOAD_LOG_LINES);
            Instant beforeAt = before != null ? epochNanos(Long.parseLong(before)) : null;
            // the participant is read from the calling Vert.x context, before the lookup leaves it
            Participant participant = tenantAccess.currentParticipant();
            ret = workloadRepository.findById(workloadId)
                                    .compose(workload -> {
                                        if (workload == null) {
                                            throw workloadNotFound(workloadId);
                                        }
                                        String tenant;
                                        try {
                                            tenant = tenantAccess.readableTenant(participant, workload.getOrganizationId());
                                        } catch (AuthorizationException e) {
                                            // answered as a workload that does not exist is, so an id says nothing of what exists
                                            throw workloadNotFound(workloadId);
                                        }
                                        Instant start = Instant.ofEpochMilli(workload.getCreated().getTime() - RUN_MARGIN_MS);
                                        Instant end = beforeAt != null ? beforeAt : runEnd(workload);
                                        return lokiClient.queryRange(tenant, TelemetryTenant.workloadLogSelector(workloadId), start, end, limit)
                                                         .map(response -> toPage(response, limit));
                                    });
        } catch (Exception e) {
            ret = Future.failedFuture(e);
        }
        return ret;
    }

    private static IllegalArgumentException workloadNotFound(String workloadId) {
        return new IllegalArgumentException("Workload not found: " + workloadId);
    }

    // The exclusive end of a run's window: a minute past the end of a run that has ended, now while it runs
    private static Instant runEnd(Workload workload) {
        Instant ret;
        if (workload.getStatus().isComplete()) {
            ret = Instant.ofEpochMilli(workload.getUpdated().getTime() + RUN_MARGIN_MS);
        } else {
            ret = Instant.now();
        }
        return ret;
    }

    private static Instant epochNanos(long nanos) {
        return Instant.ofEpochSecond(0, nanos);
    }

    /**
     * Turns a Loki {@code query_range} response into a page, oldest line first. Loki answers the newest
     * entries of the range up to the limit, so a full page means older lines remain.
     */
    private WorkloadLogPage toPage(Buffer response, int limit) {
        // keyed by Loki's nanosecond timestamp, which orders the lines written within one millisecond
        List<Map.Entry<Long, WorkloadLogLine>> timed = new ArrayList<>();
        for (JsonNode stream : jsonMapper.readTree(response.getBytes()).path("data").path("result")) {
            LogStream logStream = switch (stream.path("stream").path("stream").asString("")) {
                case "stdout" -> LogStream.STDOUT;
                case "stderr" -> LogStream.STDERR;
                default -> null;
            };
            for (JsonNode value : stream.path("values")) {
                long nanos = Long.parseLong(value.get(0).asString());
                timed.add(Map.entry(nanos, new WorkloadLogLine(new Date(nanos / 1_000_000),
                                                               logStream,
                                                               plainText(value.get(1).asString()))));
            }
        }
        timed.sort(Map.Entry.comparingByKey());

        String before = null;
        if (timed.size() >= limit) {
            long oldest = timed.getFirst().getKey();
            // the range's end is exclusive, so the next page ends past the oldest nanosecond and reads every
            // line Loki stamped with it; this page leaves them out, unless they are all it holds
            if (timed.getLast().getKey() > oldest) {
                timed.removeIf(entry -> entry.getKey() == oldest);
                before = Long.toString(oldest + 1);
            } else {
                before = Long.toString(oldest);
            }
        }
        return new WorkloadLogPage().setLines(new ArrayList<>(timed.stream().map(Map.Entry::getValue).toList()))
                                    .setBefore(before);
    }

    // The line as a terminal shows it: escapes and invisible controls removed, and only what the last
    // carriage return redraws, as a progress bar leaves it
    private static String plainText(String line) {
        // a Docker line Alloy shipped untrimmed is stored with its line ending, which no terminal shows as text
        String text = StringUtils.chomp(INVISIBLE_CONTROLS.matcher(ANSI_ESCAPE.matcher(line).replaceAll("")).replaceAll(""));
        String[] redraws = text.split("\r");
        String ret = "";
        for (int i = redraws.length - 1; i >= 0 && ret.isEmpty(); i--) {
            ret = redraws[i];
        }
        if (ret.length() > MAX_LINE_LENGTH) {
            ret = ret.substring(0, MAX_LINE_LENGTH);
        }
        return ret;
    }

    @Override
    public Flux<Buffer> tailServer(String telemetryServiceName, String telemetryServiceInstanceId, long start) {
        Flux<Buffer> ret;
        try {
            String selector = TelemetryTenant.serverLogSelector(telemetryServiceName, telemetryServiceInstanceId);
            // the system's tenant, which admits a system participant alone
            String tenant = tenantAccess.readableTenant(tenantAccess.currentParticipant(), null);
            ret = lokiClient.tail(tenant, selector, start);
        } catch (Exception e) {
            ret = Flux.error(e);
        }
        return ret;
    }

    @Override
    public Future<Buffer> serverHistory(ServerLogQuery query) {
        Future<Buffer> ret;
        try {
            Validate.notNull(query, "ServerLogQuery cannot be null");
            String selector = TelemetryTenant.serverLogSelector(query.getTelemetryServiceName(),
                                                                query.getTelemetryServiceInstanceId());
            String tenant = tenantAccess.readableTenant(tenantAccess.currentParticipant(), null);
            ret = lokiClient.queryRange(tenant, selector, Instant.ofEpochMilli(query.getStart()),
                                        Instant.ofEpochMilli(query.getEnd()), query.getLimit());
        } catch (Exception e) {
            ret = Future.failedFuture(e);
        }
        return ret;
    }
}
