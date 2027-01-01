package org.kinotic.test.support.system;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadFailure;
import org.kinotic.management.api.model.workload.WorkloadFailureType;
import org.kinotic.management.api.model.workload.WorkloadProcess;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.system.api.model.workload.WorkloadStatusReport;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.test.support.kinotic.KinoticTestBase;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Stand-in for the vm-manager of one node, as the server's contract with a node agent has it: asked to
 * reconcile, it reads the workloads assigned to its node and makes its own view match, calling the
 * server as the node's machine. A workload it does not hold is started with the secrets the server
 * handed it for the workload and reported RUNNING, a detached one with its process up from
 * {@link #commitSha}, one being stopped is reported STOPPED, and one no longer assigned is removed.
 * A workload whose secrets it does not hold is reported ended, lost with its node. A foreground
 * run stays RUNNING until the test ends it with {@link #completeRun}. The node's own restarts are
 * not modelled: a test reports them as the node would.
 */
@Slf4j
public class StubVmManager implements VmManager {

    /** The node's view of each workload it holds, keyed by workload id. */
    public final Map<String, Workload> held = Collections.synchronizedMap(new LinkedHashMap<>());

    /**
     * The secrets the node holds, keyed by workload id, as the server handed them over. A test clears
     * it to restart the node's host, which is where a real node loses them.
     */
    public final Map<String, Map<String, String>> heldSecrets = Collections.synchronizedMap(new LinkedHashMap<>());

    /** The secrets each workload was last started with, keyed by workload id. */
    public final Map<String, Map<String, String>> startedWith = Collections.synchronizedMap(new LinkedHashMap<>());

    /** While set, the node refuses the secrets it is handed. */
    public volatile boolean refuseSecrets;

    /** The node's view of the most recently started workload. */
    public volatile Workload lastStarted;

    /** The ids of the workloads the node started, in order, once per start. */
    public final List<String> started = new CopyOnWriteArrayList<>();

    /** The ids of the workloads the node stopped, in order. */
    public final List<String> stopped = new CopyOnWriteArrayList<>();

    /** The ids of the workloads the node removed once they were no longer assigned to it, in order. */
    public final List<String> removed = new CopyOnWriteArrayList<>();

    /** When set, every start fails the way the node reports it, with this failure, instead of starting. */
    public volatile WorkloadFailure failStartWith;

    /** Runs once the node has reported a start RUNNING; the pass that made the start waits for it. */
    public volatile Function<Workload, Future<Void>> onStart;

    /** The commit the checkout is at, which the process of every microservice is started from. */
    public volatile String commitSha;

    /** While set, the node leaves the workloads it is asked to stop running. */
    public volatile boolean holdStops;

    /** How many times the server asked the node to reconcile. */
    public final AtomicInteger nudges = new AtomicInteger();

    /** Counts down once the first start or stop has been made. */
    public final CountDownLatch reached = new CountDownLatch(1);

    private final String nodeId;
    private final VmNodeOrchestrationService nodeOrchestration;
    private final Vertx vertx;
    private final SecurityContext securityContext;

    // Passes run one at a time, as the node's do
    private Future<Void> lastPass = Future.succeededFuture();

    public StubVmManager(String nodeId, VmNodeOrchestrationService nodeOrchestration, Vertx vertx, SecurityContext securityContext) {
        this.nodeId = nodeId;
        this.nodeOrchestration = nodeOrchestration;
        this.vertx = vertx;
        this.securityContext = securityContext;
    }

    @Override
    public Future<Void> reconcile() {
        nudges.incrementAndGet();
        pass();
        return Future.succeededFuture();
    }

    @Override
    public Future<Void> holdSecrets(String workloadId, Map<String, String> secrets) {
        Future<Void> ret;
        if (refuseSecrets) {
            ret = Future.failedFuture(new IllegalStateException("The node has nowhere in memory to keep secrets"));
        } else {
            heldSecrets.put(workloadId, Map.copyOf(secrets));
            ret = Future.succeededFuture();
        }
        return ret;
    }

    /**
     * Runs one pass after any already running, as the node's heartbeat does.
     *
     * @return a future completing once the pass and its reports are done
     */
    public synchronized Future<Void> pass() {
        Future<Void> previous = lastPass;
        lastPass = previous.transform(_ -> asNode(nodeOrchestration::findAssignedWorkloads))
                           .compose(this::matchAssigned)
                           .recover(error -> {
                               log.warn("Pass of stub node {} failed", nodeId, error);
                               return Future.succeededFuture();
                           });
        return lastPass;
    }

    /**
     * Ends the most recently started run with the given status and exit code, as the node reports a
     * guest that exited.
     */
    public Future<Void> completeRun(WorkloadStatus status, Integer exitCode) {
        Workload run = lastStarted;
        run.setStatus(status).setExitCode(exitCode);
        return report(run.getId(), status, exitCode, null, run.getRestartCount());
    }

    /**
     * Ends the most recently started run as the node reports one that ended with it: a host that
     * restarted, or a VM that vanished.
     */
    public Future<Void> loseRun(String message) {
        Workload run = lastStarted;
        WorkloadFailure lost = new WorkloadFailure(WorkloadFailureType.NODE_LOST, message);
        run.setStatus(WorkloadStatus.FAILED).setFailure(lost);
        return report(run.getId(), WorkloadStatus.FAILED, null, lost, run.getRestartCount());
    }

    /**
     * Brings the checkout to the given commit, which the running microservices load: each is reported up
     * from it.
     */
    public Future<Void> load(String commitSha) {
        this.commitSha = commitSha;
        Future<Void> ret = Future.succeededFuture();
        for (Workload run : List.copyOf(held.values())) {
            if (run.isDetached() && run.getStatus() == WorkloadStatus.RUNNING) {
                ret = ret.compose(v -> reportProcess(run.getId(), new WorkloadProcess(commitSha, true, null, 0)));
            }
        }
        return ret;
    }

    /** Reports what the process of the running workload does, as the runner in its VM says. */
    public Future<Void> reportProcess(String workloadId, WorkloadProcess process) {
        Workload run = held.get(workloadId);
        run.setProcess(process);
        return report(workloadId, run.getStatus(), null, null, run.getRestartCount());
    }

    private Future<Void> matchAssigned(List<Workload> assigned) {
        Set<String> assignedIds = new HashSet<>();
        assigned.forEach(workload -> assignedIds.add(workload.getId()));
        for (String id : List.copyOf(held.keySet())) {
            if (!assignedIds.contains(id)) {
                held.remove(id);
                heldSecrets.remove(id);
                removed.add(id);
            }
        }
        Future<Void> ret = Future.succeededFuture();
        for (Workload workload : assigned) {
            ret = ret.compose(v -> workload.getStatus() == WorkloadStatus.STOPPING ? stop(workload) : ensureRunning(workload));
        }
        return ret;
    }

    private Future<Void> stop(Workload assigned) {
        Workload run = held.get(assigned.getId());
        Future<Void> ret;
        if (holdStops) {
            ret = Future.succeededFuture();
        } else if (run != null && run.getStatus().isOpen()) {
            stopped.add(assigned.getId());
            reached.countDown();
            run.setStatus(WorkloadStatus.STOPPED).setExitCode(0);
            ret = report(assigned.getId(), WorkloadStatus.STOPPED, 0, null, run.getRestartCount());
        } else if (run != null) {
            ret = report(assigned.getId(), run.getStatus(), run.getExitCode(), run.getFailure(), run.getRestartCount());
        } else {
            ret = report(assigned.getId(), WorkloadStatus.STOPPED, null, null, assigned.getRestartCount());
        }
        return ret;
    }

    private Future<Void> ensureRunning(Workload assigned) {
        boolean running = held.containsKey(assigned.getId());
        // a detached workload is started again whenever its run ends, so it needs its secrets all along
        boolean lacksSecrets = (assigned.isDetached() || !running)
                && assigned.getSecrets() != null && !assigned.getSecrets().isEmpty()
                && !heldSecrets.containsKey(assigned.getId());
        Future<Void> ret;
        if (lacksSecrets) {
            WorkloadFailure lost = new WorkloadFailure(WorkloadFailureType.NODE_LOST, "The node no longer holds the secrets the workload starts with");
            ret = report(assigned.getId(), WorkloadStatus.FAILED, null, lost, assigned.getRestartCount())
                    .onSuccess(_ -> held.remove(assigned.getId()));
        } else if (running) {
            ret = Future.succeededFuture();
        } else {
            held.put(assigned.getId(), assigned);
            lastStarted = assigned;
            started.add(assigned.getId());
            // read once, since a test may clear it as soon as the start counts as reached
            WorkloadFailure failure = failStartWith;
            Future<Void> attempt;
            if (failure != null) {
                assigned.setStatus(WorkloadStatus.FAILED).setFailure(failure);
                attempt = report(assigned.getId(), WorkloadStatus.FAILED, null, failure, assigned.getRestartCount());
            } else {
                Map<String, String> secrets = heldSecrets.getOrDefault(assigned.getId(), Map.of());
                startedWith.put(assigned.getId(), secrets);
                assigned.setStatus(WorkloadStatus.RUNNING);
                if (assigned.isDetached()) {
                    assigned.setProcess(new WorkloadProcess(commitSha, true, null, 0));
                } else {
                    // a foreground run happens once, so the node keeps its secrets no longer
                    heldSecrets.remove(assigned.getId());
                }
                attempt = report(assigned.getId(), WorkloadStatus.RUNNING, null, null, assigned.getRestartCount())
                        .compose(v -> onStart == null ? Future.succeededFuture() : onStart.apply(assigned));
            }
            ret = attempt.onComplete(_ -> reached.countDown());
        }
        return ret;
    }

    private Future<Void> report(String workloadId, WorkloadStatus status, Integer exitCode, WorkloadFailure failure, int restartCount) {
        Workload run = held.get(workloadId);
        WorkloadStatusReport report = new WorkloadStatusReport().setWorkloadId(workloadId)
                                                                .setStatus(status)
                                                                .setExitCode(exitCode)
                                                                .setFailure(failure)
                                                                .setProcess(run == null ? null : run.getProcess())
                                                                .setRestartCount(restartCount)
                                                                .setUpdated(System.currentTimeMillis());
        return asNode(() -> nodeOrchestration.reportWorkloadStatus(List.of(report)));
    }

    private <T> Future<T> asNode(Supplier<Future<T>> call) {
        return KinoticTestBase.runAs(vertx, securityContext, NodeFixtures.machine(nodeId), call);
    }
}
