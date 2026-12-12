package org.kinotic.system.internal.api.services.workload;

import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.exceptions.AuthorizationException;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Pageable;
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
import org.kinotic.management.api.model.workload.WorkloadStatus;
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
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Keeps the record of each node true to what the node says and to what the platform can infer, and is
 * the node's worker: the reconcile master calls {@link #reconcile(VmNode)} for a node whose record
 * changed, for one not in its desired state, and whenever the node's heartbeat would next be overdue,
 * so a node that falls silent is marked unreachable with every run still open on it, and a node whose
 * deregistration was asked for is finalized.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultVmNodeOrchestrationService implements VmNodeOrchestrationService, Reconciler<VmNode> {

    // Workloads read per node in one page: what a node can host is far below this
    private static final int WORKLOAD_PAGE_SIZE = 500;

    // Rebuilds a registration may make before it gives up on room that deploys keep taking and returning
    private static final int INVENTORY_ATTEMPTS = 5;

    private static final VmNodeState ONLINE = new VmNodeState(VmNodeStatusType.ONLINE);
    private static final VmNodeState DRAINING = new VmNodeState(VmNodeStatusType.DRAINING);

    private final KinoticSystemApiProperties orchestratorProperties;
    private final VmNodeRepository vmNodeRepository;
    private final WorkloadRepository workloadRepository;
    private final VmManagerProxy vmManagerProxy;
    private final EventBusService eventBusService;
    private final SecurityContext securityContext;
    private final Vertx vertx;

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
                .compose(v -> vmNodeRepository.clearCondition(nodeId, StatusConditionType.NODE_UNREACHABLE, "registration"))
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
                .compose(asRead -> workloadRepository.findAllForNode(nodeId, Pageable.create(0, WORKLOAD_PAGE_SIZE, null))
                        .compose(placed -> {
                            List<Workload> open = placed.getContent().stream().filter(workload -> workload.getStatus().isOpen()).toList();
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
                            written = written.compose(v -> vmNodeRepository.clearCondition(nodeId, StatusConditionType.NODE_UNREACHABLE, "heartbeat")
                                                                       .mapEmpty());
                        }
                        ret = written.compose(v -> reportChanged || marked
                                ? vmNodeRepository.findById(nodeId)
                                : Future.succeededFuture(node.setLastSeen(new Date()).setHealthMessage(message)));
                    }
                    return ret;
                });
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

    private Future<Void> applyStatusReport(String nodeId, WorkloadStatusReport report) {
        return workloadRepository.findById(report.getWorkloadId())
                .compose(workload -> {
                    Future<Void> ret;

                    if (workload == null) {
                        // Destroyed since the node recorded the status — stale report
                        ret = Future.succeededFuture();
                    } else if (!nodeId.equals(workload.getNodeId())) {
                        log.warn("Ignoring status report from node {} for workload {} deployed on node {}",
                                 nodeId, report.getWorkloadId(), workload.getNodeId());
                        ret = Future.succeededFuture();
                    } else if (workload.getStatus().isComplete() && report.getStatus().isOpen()) {
                        // The record ended the run without the node, as a deregistration or the settlement of
                        // an unanswered start does, so the VM is one nothing accounts for: a start that
                        // arrived late, or a node back from a deregistration. The node is told to stop it,
                        // without holding up its report, and its next report repeats this until it has.
                        log.warn("Stopping workload {} on node {}: the node reports it {} but its run was recorded {}",
                                 workload.getId(), nodeId, report.getStatus(), workload.getStatus());
                        vmManagerProxy.stopWorkload(nodeId, workload.getId())
                                      .onFailure(error -> log.warn("Could not stop workload {} on node {}", workload.getId(), nodeId, error));
                        ret = Future.succeededFuture();
                    } else if (StatusConditions.has(workload.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE)) {
                        // The condition was set from the node's silence, so the report that ends the
                        // silence is applied whatever it says and whether or not the status moved: the
                        // node is the authority on its run
                        log.info("Workload {} status {} -> {} per report from node {}, reachable again",
                                 report.getWorkloadId(), workload.getStatus(), report.getStatus(), nodeId);
                        ret = workloadRepository.clearCondition(workload.getId(), StatusConditionType.NODE_UNREACHABLE, "node " + nodeId)
                                             .compose(cleared -> applyReport(nodeId, workload, report));
                    } else if (workload.getStatus() == report.getStatus()) {
                        ret = adoptRunDetail(nodeId, workload, report);
                    } else if (!report.getStatus().isAfter(workload.getStatus())) {
                        // A run only moves forward, so a report of an earlier state is a snapshot the
                        // node took before the record's last transition, whichever clock stamped it
                        ret = Future.succeededFuture();
                    } else {
                        log.info("Workload {} status {} -> {} per report from node {}",
                                 report.getWorkloadId(), workload.getStatus(), report.getStatus(), nodeId);
                        ret = applyReport(nodeId, workload, report);
                    }

                    return ret;
                });
    }

    // Records the report's status and exit code, and returns the run's room when the report is what
    // ended it: a run the platform had recorded ended keeps its outcome, and its room stays returned
    private Future<Void> applyReport(String nodeId, Workload workload, WorkloadStatusReport report) {
        Future<Void> ret;
        if (report.getStatus().isComplete()) {
            ret = workloadRepository.endRunSync(workload.getId(), report.getStatus(), report.getExitCode(), report.getFailure(), "node " + nodeId)
                                 .compose(ended -> ended
                                         ? vmNodeRepository.releaseSync(nodeId, workload)
                                         // another writer ended the run since the read, as the server does
                                         // for a start the node refused, and the node's detail still applies
                                         : workloadRepository.findById(workload.getId())
                                                             .compose(current -> current != null && current.getStatus() == report.getStatus()
                                                                     ? adoptRunDetail(nodeId, current, report)
                                                                     : Future.succeededFuture()));
        } else {
            ret = workloadRepository.updateRunSync(workload.getId(), report.getStatus(), report.getExitCode(), report.getFailure(), "node " + nodeId)
                                 .mapEmpty();
        }
        return ret;
    }

    // For a report of the status the record holds: adopts an exit code the record lacks, as
    // stopWorkload records STOPPED before the node's exit-code-bearing report arrives, and the node's
    // account of a failure, which is more precise than the one the server recorded from a refused start
    private Future<Void> adoptRunDetail(String nodeId, Workload workload, WorkloadStatusReport report) {
        boolean exitCodeArrived = report.getExitCode() != null && workload.getExitCode() == null;
        boolean failureArrived = report.getFailure() != null && !report.getFailure().equals(workload.getFailure());
        Future<Void> ret;
        if (exitCodeArrived || failureArrived) {
            ret = workloadRepository.updateRunSync(workload.getId(), workload.getStatus(), report.getExitCode(),
                                                   report.getFailure(), "node " + nodeId)
                                 .mapEmpty();
        } else {
            ret = Future.succeededFuture();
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
                        ret = workloadRepository.countRunningForNode(nodeId)
                                .compose(count -> count > 0
                                        ? Future.failedFuture(new IllegalStateException("Cannot deregister node with running workloads. "
                                                + "Stop or destroy the workloads running on node " + nodeId + " first."))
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
     * run still open on it, and asks to be called again once the next heartbeat would be overdue.
     */
    private Future<Requeue> watchHeartbeat(VmNode node) {
        long timeoutMs = orchestratorProperties.getSystemApi().getVmNode().getHeartbeatTimeoutSeconds() * 1000;
        long silentMs = node.getLastSeen() == null ? 0 : System.currentTimeMillis() - node.getLastSeen().getTime();
        Future<Void> marked;
        long wait;
        if (node.getLastSeen() != null && silentMs >= timeoutMs) {
            // the open runs are marked again on every look, so a run placed between the node's mark
            // and the ledger read is not missed; a mark already in place is left as it is
            marked = markUnreachable(node, "Node " + node.getId() + " missed its heartbeat", "heartbeat timeout")
                    .compose(v -> markNodeWorkloadsUnreachable(node.getId()));
            wait = timeoutMs;
        } else {
            marked = Future.succeededFuture();
            wait = timeoutMs - silentMs;
        }
        return marked.map(Requeue.after(Duration.ofMillis(wait)));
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
    // the record keeps its status and its room; the node's next report settles both, and a
    // deregistration settles them when the node is not coming back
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
     * Records every run still open on the node FAILED, which routes each to the deployment it belongs
     * to, and deletes the node. The runs' room goes with the node's record, so none is returned.
     */
    private Future<Requeue> finalizeDeregistration(VmNode node) {
        String nodeId = node.getId();
        log.info("Deregistering VmNode {}: its open runs are recorded FAILED", nodeId);
        return forEachOpenRun(nodeId, workload -> {
                    log.warn("Recording workload {} FAILED: node {} was deregistered while it was {}",
                             workload.getId(), nodeId, workload.getStatus());
                    WorkloadFailure lost = new WorkloadFailure(WorkloadFailureType.NODE_LOST, "Node " + nodeId + " was deregistered");
                    return workloadRepository.endRunSync(workload.getId(), WorkloadStatus.FAILED, null, lost, "deregistration of node " + nodeId).mapEmpty();
                })
                .compose(v -> vmNodeRepository.deleteByIdSync(nodeId))
                .map(Requeue.NONE);
    }

    // Applies the change to every open run on the node, one at a time
    private Future<Void> forEachOpenRun(String nodeId, Function<Workload, Future<Void>> change) {
        return workloadRepository.findAllForNode(nodeId, Pageable.create(0, WORKLOAD_PAGE_SIZE, null))
                .compose(page -> {
                    Future<Void> chain = Future.succeededFuture();
                    for (Workload workload : page.getContent()) {
                        if (workload.getStatus().isOpen()) {
                            chain = chain.compose(v -> change.apply(workload));
                        }
                    }
                    return chain;
                });
    }
}
