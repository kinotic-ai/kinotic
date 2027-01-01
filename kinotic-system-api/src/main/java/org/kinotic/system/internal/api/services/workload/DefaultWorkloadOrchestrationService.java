package org.kinotic.system.internal.api.services.workload;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import org.kinotic.core.api.utils.KinoticUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.kinotic.management.api.model.workload.NetworkMode;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadRun;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.system.api.exceptions.PlacementRefusedException;
import org.kinotic.system.api.exceptions.WorkloadInterruptedException;
import org.kinotic.system.api.model.workload.VmNode;
import org.kinotic.system.api.services.workload.VmManagerProxy;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultWorkloadOrchestrationService implements WorkloadOrchestrationService {

    // Placements a deploy may make before it gives up on the room concurrent deploys keep taking
    private static final int PLACEMENT_ATTEMPTS = 3;

    // How often a foreground deploy reads its workload's record while the node runs it
    private static final Duration FOREGROUND_POLL_INTERVAL = Duration.ofSeconds(1);

    // How long a foreground workload may wait for its node to start it, image pull included
    private static final Duration FOREGROUND_START_DEADLINE = Duration.ofMinutes(15);

    private final VmNodeOrchestrationService nodeOrchestrationService;
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final VmManagerProxy vmManagerProxy;
    private final VmNodeRepository vmNodeRepository;
    private final WorkloadRepository workloadRepository;
    private final WorkloadRemovalService workloadRemovalService;
    private final Vertx vertx;
    private final PlacementAlertRecorder placementAlertRecorder;

    @Override
    public Future<Workload> deployWorkload(Workload workload) {
        return deployWorkloadKeepingRoom(workload, new PlacementRequest());
    }

    @Override
    public Future<Workload> deployWorkloadKeepingRoom(Workload workload, PlacementRequest kept) {
        Validate.notNull(kept, "kept cannot be null");
        Validate.notNull(workload, "Workload cannot be null");
        Validate.notNull(workload.getName(), "Workload name cannot be null");
        Validate.notNull(workload.getImage(), "Workload image cannot be null");
        NetworkMode networkMode = workload.getNetwork() == null ? NetworkMode.ENABLED : workload.getNetwork().getMode();
        Validate.isTrue(networkMode != NetworkMode.DISABLED || workload.getPortMappings().isEmpty(),
                        "Workload %s has its network disabled and publishes ports: a workload with no network has no interface to publish a port on",
                        workload.getName());
        Validate.isTrue(networkMode != NetworkMode.DISABLED || !workload.isTelemetry(),
                        "Workload %s has its network disabled and elects telemetry: a workload with no network cannot reach the node's OTLP endpoint",
                        workload.getName());
        // the node records the reservation under the workload's id, so the id exists before placement
        if (workload.getId() == null) {
            workload.setId(UUID.randomUUID().toString());
        }

        boolean pinned = workload.getNodeId() != null;
        Future<VmNode> nodeFuture = pinned
                ? reserveOnPinnedNode(workload, kept)
                : placeWorkload(workload, kept, 1);
        return nodeFuture
                .compose(node -> {
                    log.info("Assigned workload {} ({}) to node {}", workload.getName(), workload.getId(), node.getId());
                    placementAlertRecorder.roomChanged(node.getId());
                    workload.setNodeId(node.getId())
                            .setStatus(WorkloadStatus.STARTING)
                            .setRestartCount(0)
                            .setRestartAt(null);
                    return handSecrets(node.getId(), workload)
                            .compose(held -> {
                                DefaultWorkloadService.redactSecrets(workload);
                                return workloadRepository.saveSync(workload);
                            })
                            // the reservation is the workload's; a deploy that went no further hands it back
                            .recover(error -> vmNodeRepository.releaseSync(node.getId(), workload)
                                                              .onSuccess(_ -> placementAlertRecorder.roomChanged(node.getId()))
                                                              .transform(_ -> Future.failedFuture(error)));
                })
                .compose(saved -> {
                    askToReconcile(saved.getNodeId());
                    return saved.isDetached() ? Future.succeededFuture(saved) : awaitEnd(saved.getId());
                });
    }

    /**
     * The record of a foreground workload once it has ended, read again every
     * {@link #FOREGROUND_POLL_INTERVAL} until then. A workload whose node is marked unreachable first, or
     * that its node has not started within {@link #FOREGROUND_START_DEADLINE} of its deploy, is asked to
     * stop, since nothing waits for its outcome any more, and the deploy fails.
     */
    private Future<Workload> awaitEnd(String workloadId) {
        return workloadRepository.findById(workloadId)
                .transform(read -> {
                    Workload workload = read.result();
                    Future<Workload> ret;
                    if (read.failed()) {
                        // the workload runs on whether or not its record can be read
                        log.warn("Could not read workload {} while waiting for its end, reading it again", workloadId, read.cause());
                        ret = awaitEndLater(workloadId);
                    } else if (workload == null) {
                        ret = Future.failedFuture(new IllegalStateException("Workload " + workloadId + " was deleted while it ran"));
                    } else if (workload.getStatus().isComplete()) {
                        ret = Future.succeededFuture(workload);
                    } else if (StatusConditions.has(workload.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE)) {
                        ret = stopWorkload(workloadId)
                                .transform(_ -> Future.failedFuture(new WorkloadInterruptedException(
                                        "Node " + workload.getNodeId() + " stopped answering while workload " + workloadId
                                                + " ran; the workload is asked to stop")));
                    } else if (workload.getStatus() == WorkloadStatus.STARTING && workload.getCreated() != null
                            && System.currentTimeMillis() - workload.getCreated().getTime() > FOREGROUND_START_DEADLINE.toMillis()) {
                        ret = stopWorkload(workloadId)
                                .transform(_ -> Future.failedFuture(new IllegalStateException(
                                        "Node " + workload.getNodeId() + " did not start workload " + workloadId + " within "
                                                + FOREGROUND_START_DEADLINE.toMinutes() + " minutes; the workload is asked to stop")));
                    } else {
                        ret = awaitEndLater(workloadId);
                    }
                    return ret;
                });
    }

    private Future<Workload> awaitEndLater(String workloadId) {
        return vertx.timer(FOREGROUND_POLL_INTERVAL.toMillis()).compose(_ -> awaitEnd(workloadId));
    }

    @Override
    public Future<Void> stopWorkload(String workloadId) {
        Validate.notNull(workloadId, "Workload id cannot be null");

        return workloadRepository.findById(workloadId)
                .compose(workload -> {
                    Future<Void> ret;
                    if (workload == null) {
                        ret = Future.failedFuture(new IllegalArgumentException("Workload not found: " + workloadId));
                    } else if (!workload.getStatus().isOpen()) {
                        ret = Future.succeededFuture();
                    } else {
                        // a stop asked for again is asked of the node again, which lost nothing if it saw the first
                        ret = workloadRepository.updateRunSync(workloadId, WorkloadRun.of(WorkloadStatus.STOPPING), "stopWorkload")
                                .onSuccess(stopping -> askToReconcile(workload.getNodeId()))
                                .mapEmpty();
                    }
                    return ret;
                });
    }

    @Override
    public Future<Boolean> stopWorkloads(List<String> workloadIds) {
        Validate.notNull(workloadIds, "Workload ids cannot be null");
        return Future.all(workloadIds.stream()
                                     .map(workloadId -> stopWorkload(workloadId)
                                             .recover(error -> error instanceof IllegalArgumentException
                                                     ? Future.succeededFuture()
                                                     : Future.failedFuture(error))
                                             .compose(v -> workloadRepository.findById(workloadId))
                                             .map(workload -> workload != null && workload.getStatus().isOpen()
                                                     && !StatusConditions.has(workload.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE)))
                                     .toList())
                     .map(all -> all.<Boolean>list().contains(true));
    }

    // The node is handed the values before the record assigns it the workload, so a workload a node
    // reads as assigned is one whose secrets it was given
    private Future<Void> handSecrets(String nodeId, Workload workload) {
        Future<Void> ret;
        if (workload.getSecrets() == null || workload.getSecrets().isEmpty()) {
            ret = Future.succeededFuture();
        } else {
            ret = vmManagerProxy.holdSecrets(nodeId, workload.getId(), workload.getSecrets())
                                .onFailure(error -> verifyIfUnreachable(nodeId, error));
        }
        return ret;
    }

    // The node reads what is assigned to it on every heartbeat, so a request that is lost only delays
    // the change until then
    private void askToReconcile(String nodeId) {
        vmManagerProxy.reconcile(nodeId)
                      .onFailure(error -> {
                          log.debug("Node {} was not asked to reconcile, its next heartbeat does: {}", nodeId, error.getMessage());
                          verifyIfUnreachable(nodeId, error);
                      });
    }

    // A call the bus could not deliver is the earliest sign a node is gone, so the orchestrator checks
    // the node at once instead of waiting for the heartbeat timeout
    private void verifyIfUnreachable(String nodeId, Throwable error) {
        if (KinoticUtil.isServiceUnreachable(error)) {
            nodeOrchestrationService.verifyNode(nodeId)
                                    .onFailure(verifyError -> log.warn("Could not verify node {} after an unreachable vm-manager",
                                                                       nodeId, verifyError));
        }
    }

    @Override
    public Future<Void> deleteWorkload(String workloadId) {
        Validate.notNull(workloadId, "Workload id cannot be null");
        return deleteWorkloads(List.of(workloadId));
    }

    @Override
    public Future<Void> deleteWorkloads(List<String> workloadIds) {
        return workloadRemovalService.deleteAll(workloadIds);
    }

    /**
     * Picks a node with room for the workload and reserves that room on it. The pick reads the index and the
     * reservation is atomic on the node, so a concurrent deploy that took the same room in between, or a node
     * that stopped taking workloads in between, is answered by a declined reservation, and the pick runs again
     * on the nodes and capacity that are left.
     */
    private Future<VmNode> placeWorkload(Workload workload, PlacementRequest kept, int attempt) {
        PlacementRequest needed = roomNeeded(workload, kept);
        return nodeOrchestrationService.findAvailableNode(needed.getCpus(), needed.getMemoryMb(), needed.getDiskMb())
                .compose(node -> {
                    Future<VmNode> ret;
                    if (node == null) {
                        ret = placementRefused(null, new PlacementRefusedException(
                                "No available node with sufficient resources to deploy workload"), workload, kept);
                    } else {
                        ret = vmNodeRepository.reserveSync(node.getId(), workload, kept)
                                .compose(reserved -> {
                                    Future<VmNode> placed;
                                    if (reserved) {
                                        placed = Future.succeededFuture(node);
                                    } else if (attempt < PLACEMENT_ATTEMPTS) {
                                        log.info("Node {} declined workload {} since it was picked: its room was taken or it stopped taking workloads; picking again",
                                                 node.getId(), workload.getName());
                                        placed = placeWorkload(workload, kept, attempt + 1);
                                    } else {
                                        placed = placementRefused(null, new PlacementRefusedException(
                                                "No available node with sufficient resources to deploy workload after "
                                                        + PLACEMENT_ATTEMPTS + " placements"), workload, kept);
                                    }
                                    return placed;
                                });
                    }
                    return ret;
                });
    }

    /**
     * Reserves the workload's room on its pre-assigned node, failing unless the node is registered, in its
     * desired state, and has that room beside the room to keep, the same gates placement applies when it
     * picks a node.
     */
    private Future<VmNode> reserveOnPinnedNode(Workload workload, PlacementRequest kept) {
        String nodeId = workload.getNodeId();
        return vmNodeRepository.findById(nodeId)
                .compose(node -> {
                    Future<VmNode> ret;
                    if (node == null) {
                        ret = Future.failedFuture(
                                new IllegalArgumentException("Node not registered: " + nodeId));
                    } else if (!node.getState().isReconciled()) {
                        ret = Future.failedFuture(new PlacementRefusedException(
                                "Node " + nodeId + " is not taking workloads (reported "
                                        + (node.getState().getObserved() == null ? null : node.getState().getObserved().phase())
                                        + ", conditions " + node.getState().getConditions() + ")"));
                    } else {
                        ret = vmNodeRepository.reserveSync(node.getId(), workload, kept)
                                .compose(reserved -> reserved
                                        ? Future.succeededFuture(node)
                                        : placementRefused(nodeId, new PlacementRefusedException(
                                                "Node " + nodeId + " lacks capacity for workload " + workload.getName()
                                                        + (kept.equals(new PlacementRequest()) ? "" : " beside the room it is to keep free")
                                                        + ", or stopped taking workloads since it was read"), workload, kept));
                    }
                    return ret;
                });
    }

    /**
     * Fails the placement with the error, raising the system's {@link AlertType#PLACEMENT_REFUSED} alert
     * about the node that refused the workload, or about no one node when none had the room.
     */
    private Future<VmNode> placementRefused(String nodeId, PlacementRefusedException error, Workload workload, PlacementRequest kept) {
        String reason = "Workload " + workload.getName() + " (" + workload.getCpus() + " CPU, " + workload.getMemoryMb()
                + " MB memory, " + workload.getDiskSizeMb() + " MB disk) was refused: " + error.getMessage();
        return placementAlertRecorder.refused(nodeId, roomNeeded(workload, kept), reason)
                                     .onFailure(raiseError -> log.warn("Could not raise the placement alert for workload {}",
                                                                       workload.getName(), raiseError))
                                     .transform(_ -> Future.failedFuture(error));
    }

    // The room a node must have free to be given the workload
    private static PlacementRequest roomNeeded(Workload workload, PlacementRequest kept) {
        return new PlacementRequest().setCpus(workload.getCpus() + kept.getCpus())
                                     .setMemoryMb(workload.getMemoryMb() + kept.getMemoryMb())
                                     .setDiskMb(workload.getDiskSizeMb() + kept.getDiskMb());
    }
}
