package org.kinotic.system.internal.api.services.workload;

import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.api.utils.FutureUtil;
import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.exceptions.AuthorizationException;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.EventBusService;
import org.kinotic.core.api.event.ListenerStatus;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.services.Reconciler;
import org.kinotic.domain.api.model.Requeue;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.core.api.service.ServiceIdentifier;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadFailure;
import org.kinotic.management.api.model.workload.WorkloadFailureType;
import org.kinotic.management.api.model.workload.WorkloadRun;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.model.workload.WorkloadType;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.system.api.config.KinoticSystemApiProperties;
import org.kinotic.system.api.model.workload.VmNode;
import org.kinotic.system.api.model.workload.VmNodeState;
import org.kinotic.system.api.model.workload.VmNodeStatusType;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.system.api.services.workload.VmManagerProxy;
import org.kinotic.system.api.model.workload.VmNodeRegistration;
import org.kinotic.system.api.model.workload.WorkloadStatusReport;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Keeps the record of each node true to what the node says and to what the system can infer, serves
 * each node the workloads assigned to it and the secrets of their starts, and is the node's worker: the
 * reconcile master calls {@link #reconcile(VmNode)} for a node whose record changed, for one not in its
 * desired state, and whenever the node's heartbeat would next be overdue, so a node that falls silent is
 * marked unreachable with every workload still open on it, the work of one that stays silent is moved to
 * other nodes, and a node whose deregistration was asked for is finalized.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultVmNodeOrchestrationService implements VmNodeOrchestrationService, Reconciler<VmNode> {

    // Rebuilds a registration may make before it gives up on room that deploys keep taking and returning
    private static final int INVENTORY_ATTEMPTS = 5;

    private static final int PROJECT_PAGE_SIZE = 100;

    // Longer than a machine takes to restart: moving a node's work starts all of it again
    private static final Duration LOST_AFTER = Duration.ofMinutes(3);

    private static final VmNodeState ONLINE = new VmNodeState(VmNodeStatusType.ONLINE);
    private static final VmNodeState DRAINING = new VmNodeState(VmNodeStatusType.DRAINING);

    private final KinoticSystemApiProperties orchestratorProperties;
    private final VmNodeRepository vmNodeRepository;
    private final PlacementAlertRecorder placementAlertRecorder;
    private final WorkloadRepository workloadRepository;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    // the issuers build workloads through the orchestration, which places them through this service
    private final ObjectProvider<WorkloadSecretIssuer> secretIssuers;
    private final EventBusService eventBusService;
    private final SecurityContext securityContext;
    private final Vertx vertx;

    // No node could be heard before this
    private final Instant startedAt = Instant.now();

    @Override
    public Future<VmNode> registerNode(VmNodeRegistration registration) {
        Validate.notNull(registration, "Registration cannot be null");
        return asNodeMachine(machine -> register(machine, registration));
    }

    private Future<VmNode> register(Participant machine, VmNodeRegistration registration) {
        String nodeId = machine.getId();
        String name = Objects.requireNonNullElse(DomainUtil.displayNameOf(machine), nodeId);
        log.info("Registering VmNode: {} ({})", name, nodeId);

        return recordInventory(nodeId, name, registration, 1)
                // a registered node should be taking workloads; a node registering again holds that intent already
                .compose(v -> vmNodeRepository.updateDesired(nodeId, ONLINE, null, "registration"))
                // the registration is the node's own word that it is up, ahead of its first heartbeat
                .compose(node -> vmNodeRepository.reportObserved(nodeId, ONLINE, node.getState().getGeneration(), "registration"))
                .compose(v -> clearSilence(nodeId, "registration"))
                // looked at once the node is taking workloads, which the room it reported waits on
                .onSuccess(v -> placementAlertRecorder.roomChanged(nodeId))
                .compose(v -> vmNodeRepository.findById(nodeId));
    }

    /**
     * Writes what the node reports and its free capacity rebuilt from the workload records, which are
     * what runs on it: a node that re-registers with different hardware, or after a release it never
     * saw, still accounts for exactly what it hosts. The write is conditional on the counters it
     * overwrites, so a reservation or a release landing between the reads and the write is answered by
     * a declined write, and the rebuild runs again on what is there.
     */
    private Future<Void> recordInventory(String nodeId, String name, VmNodeRegistration registration, int attempt) {
        return vmNodeRepository.findById(nodeId)
                .compose(asRead -> workloadRepository.findOpenForNode(nodeId)
                        .compose(open -> {
                            VmNode inventory = new VmNode(nodeId, name, registration.getHostname())
                                    .setProviderType(registration.getProviderType())
                                    .setTotalCpus(registration.getTotalCpus())
                                    .setTotalMemoryMb(registration.getTotalMemoryMb())
                                    .setTotalDiskMb(registration.getTotalDiskMb())
                                    .setWorkloadDataDir(registration.getWorkloadDataDir())
                                    .setFreeCpus(registration.getTotalCpus() - open.stream().mapToDouble(Workload::getCpus).sum())
                                    .setFreeMemoryMb(registration.getTotalMemoryMb() - open.stream().mapToInt(Workload::getMemoryMb).sum())
                                    .setFreeDiskMb(registration.getTotalDiskMb() - open.stream().mapToInt(Workload::getDiskSizeMb).sum());
                            return vmNodeRepository.recordInventorySync(inventory, asRead);
                        }))
                .compose(recorded -> {
                    Future<Void> ret;
                    if (recorded) {
                        ret = Future.succeededFuture();
                    } else if (attempt < INVENTORY_ATTEMPTS) {
                        log.info("Room on node {} was taken or returned while it registered, rebuilding its free capacity again", nodeId);
                        ret = recordInventory(nodeId, name, registration, attempt + 1);
                    } else {
                        ret = Future.failedFuture(new IllegalStateException("Node " + nodeId + " kept taking and returning room through "
                                + INVENTORY_ATTEMPTS + " rebuilds of its free capacity"));
                    }
                    return ret;
                });
    }

    @Override
    public Future<VmNode> heartbeat(List<String> problems) {
        return asNodeMachine(machine -> heartbeat(machine.getId(), problems));
    }

    private Future<VmNode> heartbeat(String nodeId, List<String> problems) {
        List<String> found = problems == null ? List.of() : problems;
        String message = found.isEmpty() ? null : String.join("; ", found);
        VmNodeState reported = found.isEmpty() ? ONLINE : DRAINING;

        return vmNodeRepository.findById(nodeId)
                .compose(node -> {
                    Future<VmNode> ret;
                    if (node == null) {
                        ret = Future.failedFuture(
                                new IllegalArgumentException("Node not registered: " + nodeId));
                    } else {
                        ReconcileState<VmNodeState> state = node.getState();
                        boolean reportChanged = !reported.equals(state.getObserved())
                                || state.getObservedGeneration() != state.getGeneration();
                        boolean marked = StatusConditions.has(state.getConditions(), StatusConditionType.NODE_UNREACHABLE);
                        if (reportChanged || !Objects.equals(node.getHealthMessage(), message)) {
                            if (message != null) {
                                log.warn("VmNode {} is not fit for workloads: {}", nodeId, message);
                            } else {
                                log.info("VmNode {} is fit for workloads again", nodeId);
                            }
                        }
                        // a heartbeat is the only evidence the node is alive; no other write stamps lastSeen
                        Future<Void> written = vmNodeRepository.recordHeartbeat(nodeId, message);
                        // the state is written only when the heartbeat changes it, which the read just made
                        // tells: the common heartbeat is one read and one write
                        if (reportChanged) {
                            written = written.compose(v -> vmNodeRepository.reportObserved(nodeId, reported, state.getGeneration(), "heartbeat"));
                        }
                        if (marked) {
                            // the heartbeat ends whatever silence or undelivered call the condition was inferred from
                            written = written.compose(v -> clearSilence(nodeId, "heartbeat"));
                        }
                        if (reportChanged || marked) {
                            // the node may be taking workloads again, with room a refused one waits on
                            written = written.onSuccess(v -> placementAlertRecorder.roomChanged(nodeId));
                        }
                        ret = written.compose(v -> reportChanged || marked
                                ? vmNodeRepository.findById(nodeId)
                                : Future.succeededFuture(node.setLastSeen(new Date()).setHealthMessage(message)));
                    }
                    return ret;
                });
    }

    @Override
    public Future<List<Workload>> findAssignedWorkloads() {
        return asNodeMachine(machine -> workloadRepository.findOpenForNode(machine.getId()));
    }

    @Override
    public Future<Map<String, String>> issueWorkloadSecrets(String workloadId) {
        Validate.notNull(workloadId, "Workload id cannot be null");
        return asNodeMachine(machine -> workloadRepository.findById(workloadId)
                .compose(workload -> {
                    Future<Map<String, String>> ret;
                    if (workload == null || !machine.getId().equals(workload.getNodeId())
                            || !workload.getStatus().isOpen() || workload.getStatus() == WorkloadStatus.STOPPING) {
                        ret = Future.failedFuture(new AuthorizationException("Workload " + workloadId + " is not assigned to run on node "
                                + machine.getId()));
                    } else if (workload.getType() == null) {
                        ret = Future.succeededFuture(Map.of());
                    } else {
                        ret = issuerOf(workload.getType()).issueSecrets(workload);
                    }
                    return ret;
                }));
    }

    private WorkloadSecretIssuer issuerOf(WorkloadType type) {
        return secretIssuers.orderedStream()
                            .filter(issuer -> issuer.issuedTypes().contains(type))
                            .findFirst()
                            .orElseThrow(() -> new IllegalStateException("No secret issuer for workload type " + type));
    }

    @Override
    public Future<Void> reportWorkloadStatus(List<WorkloadStatusReport> reports) {
        Validate.notNull(reports, "Reports cannot be null");
        return asNodeMachine(machine -> Future.all(reports.stream()
                                                          .map(report -> applyStatusReport(machine.getId(), report))
                                                          .toList())
                                              .mapEmpty());
    }

    // an operator removes any node; a node's machine asks for no other node's removal. null when the caller may remove it
    private Future<Void> refusalToRemove(String nodeId) {
        Future<Void> ret = null;
        try {
            Participant caller = securityContext.requireParticipant(SystemParticipant.class);
            if (DomainUtil.isMachineParticipant(caller) && !caller.getId().equals(nodeId)) {
                ret = Future.failedFuture(new AuthorizationException("A worker node's machine removes no other node"));
            }
        } catch (RuntimeException e) {
            ret = Future.failedFuture(e);
        }
        return ret;
    }

    // runs action as the system machine the caller authenticated as, which is the node it speaks for; any other
    // caller is refused as a failed future
    private <T> Future<T> asNodeMachine(Function<Participant, Future<T>> action) {
        Future<T> ret;
        try {
            Participant caller = securityContext.requireParticipant(SystemParticipant.class);
            if (!DomainUtil.isMachineParticipant(caller)) {
                throw new AuthorizationException("Only a worker node's own machine speaks for it");
            }
            ret = action.apply(caller);
        } catch (RuntimeException e) {
            ret = Future.failedFuture(e);
        }
        return ret;
    }

    // The unreachable mark goes last: while it stands, the next heartbeat finds what this one could not clear
    private Future<Void> clearSilence(String nodeId, String source) {
        return vmNodeRepository.clearCondition(nodeId, StatusConditionType.NODE_LOST, source)
                               .compose(v -> vmNodeRepository.clearCondition(nodeId, StatusConditionType.NODE_UNREACHABLE, source))
                               .mapEmpty();
    }

    private Future<Void> applyStatusReport(String nodeId, WorkloadStatusReport report) {
        return workloadRepository.findById(report.getWorkloadId())
                .compose(workload -> {
                    Future<Void> ret;
                    if (workload == null || workload.getStatus().isComplete()) {
                        // deleted or ended since the node recorded the status; a VM it still holds is not
                        // among its assigned workloads, so the node stops it on its own
                        ret = Future.succeededFuture();
                    } else if (!nodeId.equals(workload.getNodeId())) {
                        log.warn("Ignoring status report from node {} for workload {} deployed on node {}",
                                 nodeId, report.getWorkloadId(), workload.getNodeId());
                        ret = Future.succeededFuture();
                    } else if (StatusConditions.has(workload.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE)) {
                        log.info("Workload {} reported {} by node {}, reachable again", report.getWorkloadId(), report.getStatus(), nodeId);
                        ret = workloadRepository.clearCondition(workload.getId(), StatusConditionType.NODE_UNREACHABLE, "node " + nodeId)
                                             .compose(cleared -> applyReport(nodeId, workload, report));
                    } else {
                        ret = applyReport(nodeId, workload, report);
                    }
                    return ret;
                });
    }

    // Records the report, which the repository declines when the record is past it, and returns the
    // workload's room when the report is what ended it
    private Future<Void> applyReport(String nodeId, Workload workload, WorkloadStatusReport report) {
        WorkloadRun run = new WorkloadRun(report.getStatus(), report.getExitCode(), report.getFailure(), report.getProcess(),
                                          report.getRestartCount(),
                                          report.getRestartAt() == null ? null : new Date(report.getRestartAt()));
        Future<Void> ret;
        if (report.getStatus().isComplete()) {
            ret = workloadRepository.endRunSync(workload.getId(), run, "node " + nodeId)
                                 .compose(ended -> ended
                                         ? vmNodeRepository.releaseSync(nodeId, workload).onSuccess(v -> placementAlertRecorder.roomChanged(nodeId))
                                         : Future.succeededFuture());
        } else {
            ret = workloadRepository.updateRunSync(workload.getId(), run, "node " + nodeId)
                                 .onSuccess(applied -> {
                                     if (applied && report.getStatus() != workload.getStatus()) {
                                         log.info("Workload {} status {} -> {} (run {}) per report from node {}", workload.getId(),
                                                  workload.getStatus(), report.getStatus(), report.getRestartCount(), nodeId);
                                     }
                                 })
                                 .mapEmpty();
        }
        return ret;
    }

    @Override
    public Future<Void> deregisterNode(String nodeId) {
        Validate.notNull(nodeId, "Node id cannot be null");
        Future<Void> refused = refusalToRemove(nodeId);
        if (refused != null) {
            return refused;
        }

        return vmNodeRepository.findById(nodeId)
                .compose(node -> {
                    Future<Void> ret;
                    if (node == null) {
                        ret = Future.failedFuture(new IllegalArgumentException("Node not registered: " + nodeId));
                    } else if (StatusConditions.has(node.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE)) {
                        // A system user's word that a silent node is not coming back settles what its
                        // silence left open: the finalizer records its open runs FAILED
                        ret = vmNodeRepository.requestDeletion(nodeId, "deregisterNode");
                    } else {
                        ret = workloadRepository.countOpenForNode(nodeId)
                                .compose(count -> count > 0
                                        ? Future.failedFuture(new IllegalStateException("Cannot deregister node with running workloads. "
                                                + "Stop the workloads running on node " + nodeId + " first."))
                                        : vmNodeRepository.requestDeletion(nodeId, "deregisterNode"));
                    }
                    return ret;
                });
    }

    @Override
    public Future<VmNode> findAvailableNode(double requiredCpus, int requiredMemoryMb, int requiredDiskMb) {
        return vmNodeRepository.findAvailableNode(requiredCpus, requiredMemoryMb, requiredDiskMb);
    }

    @Override
    public Future<Void> verifyNode(String nodeId) {
        Validate.notNull(nodeId, "Node id cannot be null");
        ServiceIdentifier vmManager = KinoticUtil.serviceIdentifierOf(VmManagerProxy.class);
        CRI address = new ServiceIdentifier(vmManager.zone(), vmManager.namespace(), vmManager.name(), nodeId, vmManager.version()).cri();
        // the first emission is the current registration state; it arrives on the monitor's delivery
        // context, and the caller's context is restored before anything else runs
        return Future.fromCompletionStage(eventBusService.monitorListenerStatus(address).next().toFuture(),
                                          vertx.getOrCreateContext())
                           .compose(status -> status == ListenerStatus.ACTIVE
                                   ? Future.succeededFuture()
                                   : vmNodeRepository.findById(nodeId).compose(node -> {
                                       // a call may name a node that was deregistered since, which is nothing to mark
                                       Future<Void> marked;
                                       if (node == null) {
                                           marked = Future.succeededFuture();
                                       } else {
                                           marked = markUnreachable(node, "Node " + nodeId + " holds no vm-manager registration",
                                                                    "unanswered call");
                                       }
                                       return marked;
                                   }));
    }

    @Override
    public WatchedType type() {
        return WatchedType.VM_NODE;
    }

    @Override
    public Future<Requeue> reconcile(VmNode node) {
        Future<Requeue> ret;
        if (node.getState().getDeletionRequested() != null) {
            ret = finalizeDeregistration(node);
        } else {
            ret = watchHeartbeat(node);
        }
        return ret;
    }

    /**
     * Marks a node silent past the heartbeat timeout unreachable, whatever it reported last, with every
     * run still open on it, and asks to be called again once the next heartbeat would be overdue. One that
     * stays unreachable is lost, and its work is moved to other nodes.
     */
    private Future<Requeue> watchHeartbeat(VmNode node) {
        long timeoutMs = orchestratorProperties.getSystemApi().getVmNode().getHeartbeatTimeoutSeconds() * 1000;
        long silentMs = node.getLastSeen() == null ? 0 : System.currentTimeMillis() - node.getLastSeen().getTime();
        Future<Void> marked;
        long wait;
        if (node.getLastSeen() != null && silentMs >= timeoutMs) {
            StatusCondition lost = StatusConditions.find(node.getState().getConditions(), StatusConditionType.NODE_LOST).orElse(null);
            Duration untilLost = untilLost(node);
            wait = timeoutMs;
            if (lost != null) {
                // looked at every time, so what a failed pass left on the node is moved by the next
                marked = moveWork(node.getId(), lost.since(), "loss of node " + node.getId());
            } else if (!untilLost.isPositive()) {
                marked = markLost(node);
            } else {
                wait = Math.min(timeoutMs, untilLost.toMillis());
                // the open runs are marked again on every look, so a run placed between the node's mark
                // and the ledger read is not missed; a mark already in place is left as it is
                marked = markUnreachable(node, "Node " + node.getId() + " missed its heartbeat", "heartbeat timeout")
                        .compose(v -> markNodeWorkloadsUnreachable(node.getId()));
            }
        } else {
            marked = Future.succeededFuture();
            wait = timeoutMs - silentMs;
        }
        return marked.map(Requeue.after(Duration.ofMillis(wait)));
    }

    // Counted from when the silence was noticed, or from this server's start if that is later: after the
    // servers were down every node has been silent, and each is given the time to be heard again
    private Duration untilLost(VmNode node) {
        Instant now = Instant.now();
        Instant noticed = StatusConditions.find(node.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE)
                                          .map(unreachable -> unreachable.since().toInstant())
                                          .orElse(now);
        Instant countedFrom = noticed.isAfter(startedAt) ? noticed : startedAt;
        return LOST_AFTER.minus(Duration.between(countedFrom, now));
    }

    // The write of the mark has the master call this worker again, which moves the node's work
    private Future<Void> markLost(VmNode node) {
        String message = "Node " + node.getId() + " has been unreachable for " + LOST_AFTER.toMinutes()
                + " minutes, so its work is moved to other nodes";
        return vmNodeRepository.setCondition(node, new StatusCondition(StatusConditionType.NODE_LOST, message, new Date()), "heartbeat timeout")
                               .onSuccess(set -> {
                                   if (set) {
                                       log.error("VmNode {} ({}) is lost: {}", node.getName(), node.getId(), message);
                                   }
                               })
                               .mapEmpty();
    }

    // The mark is conditional on the node as read: a heartbeat since is the node's word that it is here
    private Future<Void> markUnreachable(VmNode node, String message, String source) {
        return vmNodeRepository.setCondition(node,
                                          new StatusCondition(StatusConditionType.NODE_UNREACHABLE, message, new Date()),
                                          source)
                            .onSuccess(set -> {
                                if (set) {
                                    log.warn("VmNode {} ({}) is unreachable, taking no workloads: {}", node.getName(), node.getId(), message);
                                }
                            })
                            .mapEmpty();
    }

    // A run the node last reported open may still be running on the other side of a partition, so
    // the record keeps its status and its room; the node's next report settles both, and they are
    // settled without it once the node is lost or deregistered
    private Future<Void> markNodeWorkloadsUnreachable(String nodeId) {
        StatusCondition unreachable = new StatusCondition(StatusConditionType.NODE_UNREACHABLE,
                                                          "Node " + nodeId + " missed its heartbeat",
                                                          new Date());
        return forEachOpenRun(nodeId, workload -> workloadRepository.setCondition(workload.getId(), unreachable, "heartbeat timeout")
                .onSuccess(set -> {
                    if (set) {
                        log.warn("Marked workload {} unreachable: node {} missed its heartbeat", workload.getId(), nodeId);
                    }
                })
                .mapEmpty());
    }

    /**
     * Moves the node's work to other nodes and deletes the node.
     */
    private Future<Requeue> finalizeDeregistration(VmNode node) {
        String nodeId = node.getId();
        log.info("Deregistering VmNode {}", nodeId);
        return moveWork(nodeId, node.getState().getDeletionRequested(), "deregistration of node " + nodeId)
                .compose(v -> placementAlertRecorder.clearForRemovedNode(nodeId))
                .compose(v -> vmNodeRepository.deleteByIdSync(nodeId))
                .map(Requeue.NONE);
    }

    /**
     * Records every workload still open on the node FAILED, which routes each to the deployment it belongs
     * to, and asks for every project on the node to be deployed again, which gives it another node. Each
     * project is asked for once, so the call may be repeated.
     *
     * @param nodeId the node, already marked lost or its removal asked for, so a deployment that starts now leaves it
     * @param since  when it was
     * @param source what caused it, for the ledger
     */
    private Future<Void> moveWork(String nodeId, Date since, String source) {
        return forEachOpenRun(nodeId, workload -> endRun(nodeId, workload, source))
                .compose(v -> CursorPaging.forEachPage(pageable -> projectDeploymentRepository.findAllOnNode(nodeId, pageable),
                                                       PROJECT_PAGE_SIZE,
                                                       // a project id is unique only within its organization
                                                       Sort.by("organizationId", "id"),
                                                       projects -> FutureUtil.forEachSequentially(
                                                               // one asked for since then was given another node, or waits for room on one
                                                               projects.stream().filter(project -> project.getState().getDesiredAt() < since.getTime()).toList(),
                                                               project -> projectDeploymentRepository.renewDesired(project.getId(), project.getOrganizationId(), source))));
    }

    // A node that comes back finds the workload no longer assigned to it, and stops the VM it still runs
    private Future<Void> endRun(String nodeId, Workload workload, String source) {
        log.warn("Recording workload {} FAILED after the {}: it was {}", workload.getId(), source, workload.getStatus());
        WorkloadFailure lost = new WorkloadFailure(WorkloadFailureType.NODE_LOST, "ended by the " + source);
        // a run marked unreachable is left alone by the deployment it belongs to, and this one has ended
        return workloadRepository.clearCondition(workload.getId(), StatusConditionType.NODE_UNREACHABLE, source)
                                 .compose(v -> workloadRepository.endRunSync(workload.getId(), WorkloadRun.failed(WorkloadStatus.FAILED, lost), source))
                                 .compose(ended -> ended ? vmNodeRepository.releaseSync(nodeId, workload) : Future.succeededFuture());
    }

    // Applies the change to every open workload on the node, one at a time
    private Future<Void> forEachOpenRun(String nodeId, Function<Workload, Future<Void>> change) {
        return workloadRepository.findOpenForNode(nodeId)
                .compose(open -> FutureUtil.forEachSequentially(open, change));
    }
}
