package org.kinotic.system.internal.api.services.workload;

import io.vertx.core.Future;
import org.kinotic.core.api.exceptions.RpcServiceUnavailableException;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.system.api.exceptions.PlacementRefusedException;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.kinotic.system.api.services.workload.VmManagerProxy;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.system.api.model.workload.VmNode;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultWorkloadOrchestrationService implements WorkloadOrchestrationService {

    // Placements a deploy may make before it gives up on the room concurrent deploys keep taking
    private static final int PLACEMENT_ATTEMPTS = 3;

    private final VmNodeOrchestrationService nodeOrchestrationService;
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final VmManagerProxy vmManagerProxy;
    private final VmNodeRepository vmNodeRepository;
    private final WorkloadRepository workloadRepository;
    private final WorkloadRemovalService workloadRemovalService;
    private final PlacementAlertRecorder placementAlertRecorder;

    // A call the bus could not deliver, or whose serving node left, is the earliest sign a node is gone;
    // the orchestrator checks the node at once instead of waiting for the heartbeat timeout
    private <T> Future<T> verifyingNodeOnFailure(String nodeId, Future<T> call) {
        return call.onFailure(error -> {
            if (KinoticUtil.isServiceUnreachable(error)) {
                nodeOrchestrationService.verifyNode(nodeId)
                                        .onFailure(verifyError -> log.warn("Could not verify node {} after an unreachable vm-manager", nodeId, verifyError));
            }
        });
    }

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
                    log.info("Selected node {} for workload {}", node.getId(), workload.getName());
                    placementAlertRecorder.roomChanged(node.getId());

                    // Assign the workload to the selected node
                    workload.setNodeId(node.getId());
                    workload.setStatus(WorkloadStatus.STARTING);

                    return persistRedacted(workload)
                            // the reservation is the workload's; a record that cannot be written hands it back
                            .recover(error -> vmNodeRepository.releaseSync(node.getId(), workload)
                                                           .onSuccess(_ -> placementAlertRecorder.roomChanged(node.getId()))
                                                           .transform(_ -> Future.failedFuture(error)))
                            .compose(savedWorkload ->
                                // Dispatch to the VmManager on the selected node. For a
                                // non-detached workload the reply arrives once the run ends.
                                verifyingNodeOnFailure(node.getId(), vmManagerProxy.startWorkload(node.getId(), savedWorkload))
                                        .recover(error -> {
                                            Future<Void> recorded;
                                            if (error instanceof RpcServiceUnavailableException) {
                                                // The node may have started it: the record keeps STARTING and
                                                // its room, and the node's next report settles it
                                                log.warn("Start of workload {} on node {} went unanswered",
                                                         savedWorkload.getId(), node.getId(), error);
                                                recorded = markUnreachable(savedWorkload,
                                                                           "Node " + node.getId() + " did not answer the start");
                                            } else {
                                                log.error("Failed to start workload {} on node {}",
                                                          savedWorkload.getId(), node.getId(), error);
                                                recorded = recordStartFailed(savedWorkload, error);
                                            }
                                            return recorded.<Workload>transform(_ -> Future.failedFuture(error));
                                        })
                                        // the node has started the run, so when its reply cannot be recorded
                                        // the node's next report settles the record
                                        .compose(this::applyStartReply)
                            );
                });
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
                        // a run that has ended, or never started, holds nothing on any node
                        ret = Future.succeededFuture();
                    } else {
                        ret = stopRun(workload);
                    }
                    return ret;
                });
    }

    private Future<Void> stopRun(Workload workload) {
        String nodeId = workload.getNodeId();
        workload.setStatus(WorkloadStatus.STOPPING);
        return workloadRepository.updateRunSync(workload.getId(), WorkloadStatus.STOPPING, null, "stopWorkload")
                .compose(stopping -> {
                    Future<Void> ret;
                    if (stopping) {
                        ret = verifyingNodeOnFailure(nodeId, vmManagerProxy.stopWorkload(nodeId, workload.getId()))
                                .compose(v -> recordRunEnded(workload, WorkloadStatus.STOPPED, "stopWorkload"))
                                .recover(error -> {
                                    Future<Void> recorded;
                                    if (error instanceof RpcServiceUnavailableException) {
                                        // The node may have stopped it: the record keeps STOPPING and the node's next
                                        // report settles it
                                        recorded = markUnreachable(workload, "Node " + nodeId + " did not answer the stop");
                                    } else {
                                        recorded = Future.succeededFuture();
                                    }
                                    return recorded.transform(_ -> Future.failedFuture(error));
                                })
                                .mapEmpty();
                    } else {
                        // the run ended between the read and the write, and its room went with it
                        ret = Future.succeededFuture();
                    }
                    return ret;
                });
    }

    @Override
    public Future<Void> destroyWorkload(String workloadId) {
        Validate.notNull(workloadId, "Workload id cannot be null");

        return workloadRepository.findById(workloadId)
                .compose(workload -> {
                    Future<Void> ret;
                    if (workload == null) {
                        ret = Future.failedFuture(new IllegalArgumentException("Workload not found: " + workloadId));
                    } else if (workload.getNodeId() == null) {
                        // never placed: there is nothing on any node
                        ret = Future.succeededFuture();
                    } else {
                        String nodeId = workload.getNodeId();
                        ret = verifyingNodeOnFailure(nodeId, vmManagerProxy.destroyWorkload(nodeId, workloadId))
                                // the destroy ends a run the node will not report the end of; one that
                                // had ended keeps its outcome
                                .compose(v -> recordRunEnded(workload, WorkloadStatus.STOPPED, "destroyWorkload").mapEmpty());
                    }
                    return ret;
                });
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
     * Persists the node's reply to a start or restart dispatch and returns the workload's
     * resulting state.
     */
    private Future<Workload> applyStartReply(Workload startedWorkload) {
        return workloadRepository.findById(startedWorkload.getId())
                .compose(current -> {
                    Future<Workload> ret;
                    if (current == null) {
                        // Destroyed while the dispatch was in flight — a save here would
                        // resurrect the record
                        ret = Future.succeededFuture(startedWorkload);
                    } else if (startedWorkload.getStatus().isComplete()) {
                        // A terminal reply — a non-detached run that already ended — is the
                        // node's final word
                        ret = recordRunEnded(startedWorkload, startedWorkload.getStatus(), "node " + startedWorkload.getNodeId());
                    } else if (current.getStatus() == WorkloadStatus.STARTING) {
                        // A RUNNING reply only promotes from STARTING: a short-lived detached
                        // workload's terminal status report can be applied before the reply
                        // gets here, and must not be clobbered; the write declines one applied
                        // since this read, and the record then answers for the run
                        ret = workloadRepository.updateRunSync(startedWorkload.getId(), startedWorkload.getStatus(), startedWorkload.getExitCode(),
                                                            "node " + startedWorkload.getNodeId())
                                             .compose(applied -> applied
                                                     ? Future.succeededFuture(startedWorkload)
                                                     : workloadRepository.findById(startedWorkload.getId()));
                    } else {
                        ret = Future.succeededFuture(current);
                    }
                    return ret;
                });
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

    /**
     * Records that the node's answer for the workload is unknown: its status and its room stay as they
     * are, marked NODE_UNREACHABLE until the node's next report.
     */
    private Future<Void> markUnreachable(Workload workload, String message) {
        return workloadRepository.setCondition(workload.getId(),
                                            new StatusCondition(StatusConditionType.NODE_UNREACHABLE, message, new Date()),
                                            "unanswered call")
                              .mapEmpty();
    }

    /**
     * Records that the workload's run failed because its node could not start it, and why.
     */
    private Future<Void> recordStartFailed(Workload workload, Throwable error) {
        // written before the outcome, which the node's own report of the failure may record first
        return workloadRepository.recordFailureReason(workload.getId(), error.getMessage())
                                 .recover(unrecorded -> {
                                     log.error("Could not record why workload {} failed to start", workload.getId(), unrecorded);
                                     return Future.succeededFuture();
                                 })
                                 .compose(v -> recordRunEnded(workload, WorkloadStatus.FAILED, "start failed"))
                                 .mapEmpty();
    }

    /**
     * Records the terminal status of a run and gives its room back to the node, once: a run that had
     * ended keeps its outcome and its room stays returned. The record stays as the run's outcome; the
     * node removes the VM on its own once the run has ended.
     */
    private Future<Workload> recordRunEnded(Workload workload, WorkloadStatus status, String source) {
        return workloadRepository.endRunSync(workload.getId(), status, workload.getExitCode(), source)
                .compose(ended -> {
                    Future<Void> released;
                    if (ended) {
                        workload.setStatus(status);
                        released = vmNodeRepository.releaseSync(workload.getNodeId(), workload)
                                                   .onSuccess(v -> placementAlertRecorder.roomChanged(workload.getNodeId()));
                    } else {
                        released = Future.succeededFuture();
                    }
                    return released;
                })
                .map(workload);
    }

    /**
     * Creates the workload's record with every secret value replaced by
     * {@value Workload#REDACTED_SECRET_VALUE}, then restores the real values on the object — the
     * record never holds a secret value, while dispatch to the node still carries them.
     */
    private Future<Workload> persistRedacted(Workload workload) {
        Future<Workload> ret;
        Map<String, String> secrets = workload.getSecrets();
        if (secrets == null || secrets.isEmpty()) {
            ret = workloadRepository.saveSync(workload);
        } else {
            Map<String, String> redacted = new LinkedHashMap<>();
            secrets.keySet().forEach(key -> redacted.put(key, Workload.REDACTED_SECRET_VALUE));
            workload.setSecrets(redacted);
            ret = workloadRepository.saveSync(workload)
                    .andThen(result -> workload.setSecrets(secrets));
        }
        return ret;
    }
}
