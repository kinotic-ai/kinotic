package org.kinotic.system.internal.api.services.workload;

import io.vertx.core.Future;
import org.kinotic.core.api.exceptions.RpcServiceUnavailableException;
import org.kinotic.core.api.exceptions.RpcMissingServiceException;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.kinotic.system.api.services.workload.VmManagerProxy;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.system.api.model.workload.VmNode;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadFailure;
import org.kinotic.management.api.model.workload.WorkloadFailureType;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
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

    // How long a run stays marked unreachable before settleUnreachable reads what its node holds
    private static final Duration SETTLE_GRACE = Duration.ofSeconds(10);

    private final VmNodeOrchestrationService nodeOrchestrationService;
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    private final VmManagerProxy vmManagerProxy;
    private final VmNodeRepository vmNodeRepository;
    private final WorkloadRepository workloadRepository;
    private final WorkloadRemovalService workloadRemovalService;

    // A call the bus could not deliver, or whose serving node left, is the earliest sign a node is gone;
    // the orchestrator checks the node at once instead of waiting for the heartbeat timeout
    private <T> Future<T> verifyingNodeOnFailure(String nodeId, Future<T> call) {
        return call.onFailure(error -> {
            if (error instanceof RpcMissingServiceException || error instanceof RpcServiceUnavailableException) {
                nodeOrchestrationService.verifyNode(nodeId)
                                        .onFailure(verifyError -> log.warn("Could not verify node {} after an unreachable vm-manager", nodeId, verifyError));
            }
        });
    }

    @Override
    public Future<Workload> deployWorkload(Workload workload) {
        Validate.notNull(workload, "Workload cannot be null");
        Validate.notNull(workload.getName(), "Workload name cannot be null");
        Validate.notNull(workload.getImage(), "Workload image cannot be null");
        // the node records the reservation under the workload's id, so the id exists before placement
        if (workload.getId() == null) {
            workload.setId(UUID.randomUUID().toString());
        }

        Future<VmNode> nodeFuture = workload.getNodeId() == null
                ? placeWorkload(workload, 1)
                : reserveOnPinnedNode(workload);
        return nodeFuture
                .compose(node -> {
                    log.info("Selected node {} for workload {}", node.getId(), workload.getName());

                    // Assign the workload to the selected node
                    workload.setNodeId(node.getId());
                    workload.setStatus(WorkloadStatus.STARTING);

                    return persistRedacted(workload)
                            // the reservation is the workload's; a record that cannot be written hands it back
                            .recover(error -> vmNodeRepository.releaseSync(node.getId(), workload)
                                                           .transform(_ -> Future.failedFuture(error)))
                            .compose(savedWorkload ->
                                // Dispatch to the VmManager on the selected node. For a
                                // non-detached workload the reply arrives once the run ends.
                                verifyingNodeOnFailure(node.getId(), vmManagerProxy.startWorkload(node.getId(), savedWorkload))
                                        .compose(this::applyStartReply)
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
                                                // the node's report of the run says more precisely what failed, an image pull among them
                                                savedWorkload.setFailure(new WorkloadFailure(WorkloadFailureType.START_REFUSED, error.getMessage()));
                                                recorded = recordRunEnded(savedWorkload, WorkloadStatus.FAILED, "start failed").mapEmpty();
                                            }
                                            return recorded.transform(_ -> Future.failedFuture(error));
                                        })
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
        return workloadRepository.updateRunSync(workload.getId(), WorkloadStatus.STOPPING, null, null, "stopWorkload")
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
    public Future<Void> settleUnreachable(String workloadId) {
        Validate.notNull(workloadId, "Workload id cannot be null");

        return workloadRepository.findById(workloadId)
                .compose(workload -> {
                    StatusCondition unreachable = workload == null || !workload.getStatus().isOpen() ? null
                            : StatusConditions.find(workload.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE).orElse(null);
                    Future<Void> ret;
                    if (unreachable == null
                            // a call that went unanswered moments ago may still be on its way to the node, and
                            // the node's list must not be read before it could have arrived
                            || (unreachable.since() != null && System.currentTimeMillis() - unreachable.since().getTime() < SETTLE_GRACE.toMillis())) {
                        ret = Future.succeededFuture();
                    } else {
                        ret = vmManagerProxy.listWorkloads(workload.getNodeId())
                                .compose(held -> held.stream().anyMatch(onNode -> workload.getId().equals(onNode.getId()))
                                        ? Future.<Void>succeededFuture()
                                        : settleAbsent(workload))
                                .recover(error -> {
                                    Future<Void> recovered;
                                    if (error instanceof RpcMissingServiceException || error instanceof RpcServiceUnavailableException) {
                                        // the node is still silent; its report, or its deregistration, settles the run later
                                        recovered = Future.succeededFuture();
                                    } else {
                                        recovered = Future.failedFuture(error);
                                    }
                                    return recovered;
                                });
                    }
                    return ret;
                });
    }

    // A vm-manager holds a workload from the moment its start arrives until the run's end has been
    // reported, so a run it does not hold either never reached it or has ended there
    private Future<Void> settleAbsent(Workload workload) {
        WorkloadStatus ended = workload.getStatus() == WorkloadStatus.STOPPING ? WorkloadStatus.STOPPED : WorkloadStatus.FAILED;
        log.warn("Recording workload {} {}: node {} does not hold it after an unanswered call",
                 workload.getId(), ended, workload.getNodeId());
        workload.setExitCode(null);
        workload.setFailure(ended == WorkloadStatus.FAILED
                                    ? new WorkloadFailure(WorkloadFailureType.UNANSWERED, "Node " + workload.getNodeId() + " does not hold the VM")
                                    : null);
        return recordRunEnded(workload, ended, "node " + workload.getNodeId() + " does not hold it").mapEmpty();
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
                        ret = workloadRepository.updateRunSync(startedWorkload.getId(), startedWorkload.getStatus(), startedWorkload.getExitCode(), startedWorkload.getFailure(),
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
    private Future<VmNode> placeWorkload(Workload workload, int attempt) {
        return nodeOrchestrationService.findAvailableNode(workload.getCpus(), workload.getMemoryMb(), workload.getDiskSizeMb())
                .compose(node -> {
                    Future<VmNode> ret;
                    if (node == null) {
                        ret = Future.failedFuture(
                                new IllegalStateException("No available node with sufficient resources to deploy workload"));
                    } else {
                        ret = vmNodeRepository.reserveSync(node.getId(), workload)
                                .compose(reserved -> {
                                    Future<VmNode> placed;
                                    if (reserved) {
                                        placed = Future.succeededFuture(node);
                                    } else if (attempt < PLACEMENT_ATTEMPTS) {
                                        log.info("Node {} declined workload {} since it was picked: its room was taken or it stopped taking workloads; picking again",
                                                 node.getId(), workload.getName());
                                        placed = placeWorkload(workload, attempt + 1);
                                    } else {
                                        placed = Future.failedFuture(new IllegalStateException(
                                                "No available node with sufficient resources to deploy workload after "
                                                        + PLACEMENT_ATTEMPTS + " placements"));
                                    }
                                    return placed;
                                });
                    }
                    return ret;
                });
    }

    /**
     * Reserves the workload's room on its pre-assigned node, failing unless the node is registered, in its
     * desired state, and has that room, the same gates placement applies when it picks a node.
     */
    private Future<VmNode> reserveOnPinnedNode(Workload workload) {
        String nodeId = workload.getNodeId();
        return vmNodeRepository.findById(nodeId)
                .compose(node -> {
                    Future<VmNode> ret;
                    if (node == null) {
                        ret = Future.failedFuture(
                                new IllegalArgumentException("Node not registered: " + nodeId));
                    } else if (!node.getState().isReconciled()) {
                        ret = Future.failedFuture(new IllegalStateException(
                                "Node " + nodeId + " is not taking workloads (reported "
                                        + (node.getState().getObserved() == null ? null : node.getState().getObserved().phase())
                                        + ", conditions " + node.getState().getConditions() + ")"));
                    } else {
                        ret = vmNodeRepository.reserveSync(node.getId(), workload)
                                .compose(reserved -> reserved
                                        ? Future.succeededFuture(node)
                                        : Future.failedFuture(new IllegalStateException(
                                                "Node " + nodeId + " lacks capacity for workload " + workload.getName()
                                                        + ", or stopped taking workloads since it was read")));
                    }
                    return ret;
                });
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
     * Records the terminal status of a run and gives its room back to the node, once: a run that had
     * ended keeps its outcome and its room stays returned. The record stays as the run's outcome; the
     * node removes the VM on its own once the run has ended.
     */
    private Future<Workload> recordRunEnded(Workload workload, WorkloadStatus status, String source) {
        return workloadRepository.endRunSync(workload.getId(), status, workload.getExitCode(), workload.getFailure(), source)
                .compose(ended -> {
                    Future<Void> released;
                    if (ended) {
                        workload.setStatus(status);
                        released = vmNodeRepository.releaseSync(workload.getNodeId(), workload);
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
