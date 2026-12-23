package org.kinotic.management.api.services.telemetry;

import io.vertx.core.Future;
import io.vertx.core.buffer.Buffer;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.idl.api.annotations.AuthzCheck;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.management.api.model.telemetry.LogQuery;
import org.kinotic.management.api.model.telemetry.ServerLogQuery;
import org.kinotic.management.api.model.telemetry.WorkloadLogPage;
import reactor.core.publisher.Flux;

/**
 * Streams and queries the logs of workloads by the organization they ran for, and of the system's
 * own servers. For workloads, an organization participant reads its own organization's, a system
 * participant reads any organization's, or the system's own when it names no organization. A
 * workload's logs outlive the workload, so a destroyed one's are read the same way. Only a system
 * participant reads a server's logs. {@link #findWorkloadLog} returns a workload's lines ready to
 * read; every other method returns the raw Loki response bytes, and the caller parses Loki's wire
 * format.
 */
@Publish
@AuthzResource(resourceType = AuthzConstants.ORGANIZATION_TYPE, resourceId = "{@organizationId}")
public interface LogService {

    /**
     * Opens a live tail of the given workload's logs from start: the entries since start, then each
     * new one as it arrives. A {@link #history} whose range ends at start reads what came before, with
     * no entry read twice. Each emitted element is a raw Loki tail frame, and the stream stays open
     * until the caller unsubscribes.
     *
     * @param organizationId the organization the workload runs for; null for the system's own,
     *        which only a system participant may read
     * @param workloadId the id of the workload to follow
     * @param start the moment to follow from, epoch milliseconds (inclusive)
     * @return a {@link Flux} emitting raw Loki tail frames
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_TELEMETRY)
    Flux<Buffer> tail(String organizationId, String workloadId, long start);

    /**
     * Returns a workload's historical logs for the given time range.
     *
     * @param query the {@link LogQuery} naming the organization, workload, time range, and limit
     * @return a {@link Future} emitting the raw Loki {@code query_range} response
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_TELEMETRY)
    Future<Buffer> history(LogQuery query);

    /**
     * Reads a page of a workload's log over its own run, from a minute before the workload was
     * created to a minute after its run ended, or to now while it runs: lines oldest first, without
     * terminal styling. The first page holds the run's last lines; pass its {@code before} to read the
     * lines written ahead of them. A workload's log stays readable after its VM is gone, for as long as
     * its record is kept. An organization participant reads its own organization's workloads, a system
     * participant any.
     *
     * @param workloadId the workload, as a deployment record, the view of a job run's task, or a
     *                   deployment's history names it
     * @param before     the {@code before} of the page read last, or null for the run's last lines
     * @param limit      the most lines to return, 1 to 500
     * @return a {@link Future} emitting the page, failing when the participant may read no workload of
     *         that id
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_TELEMETRY)
    @McpTool
    Future<WorkloadLogPage> findWorkloadLog(String workloadId, String before, int limit);

    /**
     * Opens a live tail of a Kinotic server's logs, one node's or every node's together, from start:
     * the entries since start, then each new one as it arrives. A {@link #serverHistory} whose range
     * ends at start reads what came before, with no entry read twice. Each emitted element is a raw
     * Loki tail frame, and the stream stays open until the caller unsubscribes.
     *
     * @param telemetryServiceName the service name that labels the server's logs, as its cluster
     *        nodes report it
     * @param telemetryServiceInstanceId the service instance id that labels one node's logs, as
     *        that cluster node reports it; null for every node of the server
     * @param start the moment to follow from, epoch milliseconds (inclusive)
     * @return a {@link Flux} emitting raw Loki tail frames
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_TELEMETRY)
    Flux<Buffer> tailServer(String telemetryServiceName, String telemetryServiceInstanceId, long start);

    /**
     * Returns a Kinotic server's historical logs, one node's or every node's together, for the
     * given time range.
     *
     * @param query the {@link ServerLogQuery} naming the server, the node, the time range, and the limit
     * @return a {@link Future} emitting the raw Loki {@code query_range} response
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_TELEMETRY)
    Future<Buffer> serverHistory(ServerLogQuery query);
}
