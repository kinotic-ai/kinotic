package org.kinotic.system.internal.api.services.deployment;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.exceptions.RpcServiceUnavailableException;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.services.Reconciler;
import org.kinotic.domain.api.model.Requeue;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.management.api.model.deployment.DeploymentState;
import org.kinotic.management.api.model.deployment.DeploymentStatusType;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.management.api.model.deployment.MicroserviceArtifact;
import org.kinotic.management.api.model.deployment.MicroserviceDeployment;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadFailure;
import org.kinotic.management.api.model.workload.WorkloadFailureType;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.repositories.MicroserviceDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.system.api.model.workload.VmNode;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Keeps each microservice of a deployed project running as its deployment says it should: the worker
 * the reconcile master calls for a {@link MicroserviceDeployment} when its intent changes, when its
 * workload changes, and when it is found not in its desired state. A running VM that starts the
 * module the commit names is kept, and picks the commit up through the reload sentinel the sync
 * workload wrote; one whose module moved is stopped and replaced; one whose run ended is replaced.
 * A VM that failed on its own account, because its process exited, its image could not be pulled or
 * its node could not start it, is replaced after a wait that starts at ten seconds and doubles with
 * each failure in a row to five minutes, and the deployment says why it failed and when it starts
 * again; a run that stays up ten minutes starts the count afresh. One its node lost, or whose start
 * the node never answered, is replaced at once, and waits at most thirty seconds when that keeps
 * happening. A start waits for
 * the project's node to take workloads and is made within five seconds of it doing so again, so a
 * microservice is back within seconds of a failed node's return. A VM on a node the platform cannot
 * reach is left alone, since it may well be running, and the deployment says so beside what it
 * reports; once the node answers again, a VM it turns out not to hold is replaced at once. A deployment for which the commit dropped the microservice is left as it is, and one
 * whose removal was asked for is finalized: its VM stopped, the records and logs of its runs that
 * have ended deleted, its machine identity removed, its record deleted.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MicroserviceDeployOrchestrator implements Reconciler<MicroserviceDeployment> {

    // The failures of the workload itself, retried the way Kubernetes retries a crash loop or an
    // image pull: ten seconds doubling to five minutes, counted afresh once a run stays up ten minutes
    private static final Set<WorkloadFailureType> BACKED_OFF = EnumSet.of(WorkloadFailureType.EXITED,
                                                                          WorkloadFailureType.IMAGE_PULL,
                                                                          WorkloadFailureType.START_REFUSED);
    private static final Duration BACKOFF_DELAY = Duration.ofSeconds(10);
    private static final Duration MAX_BACKOFF_DELAY = Duration.ofMinutes(5);
    private static final Duration BACKOFF_RESET = Duration.ofMinutes(10);
    // ten seconds doubled five times passes the cap, so six backed-off failures are enough; the history
    // also holds the losses between them
    private static final int BACKOFF_HISTORY = 20;

    // How long a VM its node lost, or whose start went unanswered, waits once the prompt restart was lost too, and
    // the longest it waits; losses older than the window no longer count, so a node back from an
    // outage gets its VMs at once
    private static final Duration LOSS_RESTART_DELAY = Duration.ofSeconds(5);
    private static final Duration MAX_LOSS_RESTART_DELAY = Duration.ofSeconds(30);
    private static final Duration LOSS_WINDOW = Duration.ofMinutes(5);

    // How often a microservice whose node is not taking workloads looks again: the longest it stays
    // down once the node is back
    private static final Duration NODE_WAIT = Duration.ofSeconds(5);

    // How often a VM its node never answered for is checked against what the node holds
    private static final Duration UNREACHABLE_SETTLE_WAIT = Duration.ofSeconds(10);

    // The deploy job records the commit's artifacts before it writes the intents; an intent ahead of
    // its artifacts is looked at again once the job has caught up
    private static final Duration ARTIFACTS_WAIT = Duration.ofSeconds(10);

    private final MicroserviceDeploymentRepository microserviceDeploymentRepository;
    private final ProjectRepository projectRepository;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final VmNodeRepository vmNodeRepository;
    private final WorkloadRepository workloadRepository;
    private final WorkloadOrchestrationService workloadOrchestrationService;
    private final WorkloadRemovalService workloadRemovalService;
    private final ProjectDeployIdentityService projectDeployIdentityService;
    private final ProjectWorkloadFactory projectWorkloadFactory;
    private final ParticipantIdentityService participantIdentityService;

    @Override
    public WatchedType type() {
        return WatchedType.MICROSERVICE_DEPLOYMENT;
    }

    @Override
    public Future<Requeue> reconcile(MicroserviceDeployment current) {
        ReconcileState<DeploymentState> state = current.getState();
        DeploymentState desired = state.getDesired();
        Future<Requeue> ret;
        if (state.getDeletionRequested() != null) {
            ret = finalizeRemoval(current);
        } else if (desired == null) {
            ret = Future.succeededFuture(Requeue.NONE);
        } else if (desired.phase() == DeploymentStatusType.ORPHANED) {
            ret = stopOrphan(current, desired);
        } else {
            ret = Future.all(workloadOf(current),
                             projectDeploymentRepository.findById(current.getProjectId(), current.getOrganizationId()))
                        .compose(found -> ensureRunning(current, desired, found.resultAt(0), found.resultAt(1)));
        }
        return ret;
    }

    // The commit dropped the microservice, so its VM is stopped and nothing keeps the network policy
    // it was started with; the record stays, and a later commit that brings the microservice back
    // starts a fresh VM. A failed stop fails the pass, which the reconciler retries.
    private Future<Requeue> stopOrphan(MicroserviceDeployment current, DeploymentState desired) {
        return workloadOf(current)
                .compose(workload -> workload != null && workload.getStatus().isOpen()
                        ? workloadOrchestrationService.stopWorkload(workload.getId())
                        : Future.<Void>succeededFuture())
                .compose(v -> microserviceDeploymentRepository.reportObserved(current.getId(), desired, current.getState().getGeneration(),
                                                                              "orphaned by the commit"))
                .map(Requeue.NONE);
    }

    private Future<Workload> workloadOf(MicroserviceDeployment deployment) {
        return deployment.getWorkloadId() == null
                ? Future.succeededFuture()
                : workloadRepository.findById(deployment.getWorkloadId());
    }

    private Future<Requeue> ensureRunning(MicroserviceDeployment current, DeploymentState desired, Workload workload, ProjectDeployment target) {
        Future<Requeue> ret;
        // only an open run can still be on its node; an ended one keeps the mark it ended with
        StatusCondition unreachable = workload == null || !workload.getStatus().isOpen() ? null
                : StatusConditions.find(workload.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE).orElse(null);
        if (unreachable != null) {
            // the VM may well be running on the far side of a partition, so nothing is deployed beside
            // it; a node answering again settles a run it does not hold, which brings the record back
            // here, and the node's own report or its deregistration settles any other
            ret = workloadOrchestrationService.settleUnreachable(workload.getId())
                    .compose(settled -> microserviceDeploymentRepository.setCondition(current.getId(), unreachable, "workload " + workload.getId()))
                    .map(Requeue.after(UNREACHABLE_SETTLE_WAIT));
        } else if (StatusConditions.has(current.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE)) {
            ret = microserviceDeploymentRepository.clearCondition(current.getId(), StatusConditionType.NODE_UNREACHABLE, "workload reachable")
                                                  .compose(cleared -> decide(current, desired, workload, target));
        } else {
            ret = decide(current, desired, workload, target);
        }
        return ret;
    }

    private Future<Requeue> decide(MicroserviceDeployment current, DeploymentState desired, Workload workload, ProjectDeployment target) {
        ReconcileState<DeploymentState> state = current.getState();
        boolean intentSeen = state.getObservedGeneration() >= state.getGeneration();
        boolean open = workload != null && workload.getStatus().isOpen();
        // a start that went unanswered may have been answered FAILED before its node said the VM runs
        boolean runningSinceFailure = workload != null && workload.getStatus() == WorkloadStatus.RUNNING
                && state.getObserved() != null && state.getObserved().phase() == DeploymentStatusType.FAILED;
        Future<Requeue> ret;
        if (open && intentSeen && !runningSinceFailure) {
            // the running VM answered this intent already; a change to its run brings the record back here
            ret = Future.succeededFuture(Requeue.NONE);
        } else if (target == null || target.getNodeId() == null) {
            ret = failIntent(current, desired, "Project " + current.getProjectId() + " has no deployment target; deploy the project first");
        } else if (target.getArtifacts() == null || !desired.commitSha().equals(target.getArtifacts().commitSha())) {
            ret = Future.succeededFuture(Requeue.after(ARTIFACTS_WAIT));
        } else {
            MicroserviceArtifact artifact = target.getArtifacts().microservices().stream()
                                                  .filter(candidate -> candidate.name().equals(current.getName()))
                                                  .findFirst()
                                                  .orElse(null);
            if (artifact == null) {
                ret = failIntent(current, desired, "Commit " + desired.commitSha() + " has no microservice " + current.getName());
            } else {
                ret = ensureWorkload(current, desired, workload, target, artifact);
            }
        }
        return ret;
    }

    private Future<Requeue> ensureWorkload(MicroserviceDeployment current, DeploymentState desired, Workload workload,
                                           ProjectDeployment target, MicroserviceArtifact artifact) {
        boolean open = workload != null && workload.getStatus().isOpen();
        Future<Requeue> ret;
        if (open && startedAs(current, artifact)) {
            // the running supervisor picks the new commit up through the reload sentinel the sync workload wrote
            ret = answered(current, desired, new DeploymentState(DeploymentStatusType.DEPLOYED, desired.commitSha()), null);
        } else if (open) {
            // the replacement starts only once the VM holding the old network policy has stopped; a
            // failed stop fails the pass, which the reconciler retries against the same workload
            ret = workloadOrchestrationService.stopWorkload(workload.getId())
                    .compose(v -> deploy(current, desired, target, artifact));
        } else if (workload != null && workload.getStatus() == WorkloadStatus.FAILED) {
            ret = workload.getFailure() != null && BACKED_OFF.contains(workload.getFailure().type())
                    ? restartAfterBackoff(current, desired, workload, target, artifact)
                    : restartAfterLoss(current, desired, workload, target, artifact);
        } else {
            ret = deploy(current, desired, target, artifact);
        }
        return ret;
    }

    // A VM's module and network policy are fixed when it is created, so one started with either
    // differing from the commit's is replaced rather than reloaded; the order hosts are declared
    // in grants nothing
    private static boolean startedAs(MicroserviceDeployment current, MicroserviceArtifact artifact) {
        return entryPointOf(artifact).equals(current.getEntryPoint())
                && Set.copyOf(artifact.allowedHosts()).equals(Set.copyOf(current.getAllowedHosts()));
    }

    private static String entryPointOf(MicroserviceArtifact artifact) {
        return artifact.dir() + "/" + artifact.entry();
    }

    // Each failure in a row since the current intent doubles the wait before the next start, so a
    // failing service costs a VM every five minutes at most; a new intent counts from zero
    private Future<Requeue> restartAfterBackoff(MicroserviceDeployment current, DeploymentState desired, Workload workload,
                                                ProjectDeployment target, MicroserviceArtifact artifact) {
        return workloadRepository.findFailedFor(madeBy(current), current.getState().getDesiredAt(), BACKOFF_HISTORY)
                .compose(failures -> {
                    long attempts = failuresInARow(failures);
                    return restartAfter(current, desired, workload, target, artifact,
                                        backoff(BACKOFF_DELAY, MAX_BACKOFF_DELAY, attempts),
                                        describeFailure(workload) + "; failure " + attempts + " in a row");
                });
    }

    // The backed-off failures newest first, up to and including the first run of any failure type that
    // stayed up long enough to reset the count; a failure before the current intent is not counted, so a
    // restart asked for since the last failure starts the microservice at once
    private static long failuresInARow(List<Workload> failures) {
        long ret = 0;
        for (Workload failure : failures) {
            boolean backedOff = failure.getFailure() != null && BACKED_OFF.contains(failure.getFailure().type());
            if (backedOff) {
                ret++;
            }
            if (ranFor(failure).compareTo(BACKOFF_RESET) >= 0) {
                break;
            }
        }
        return ret;
    }

    private static Duration ranFor(Workload workload) {
        return workload.getCreated() == null || workload.getUpdated() == null
                ? Duration.ZERO
                : Duration.ofMillis(workload.getUpdated().getTime() - workload.getCreated().getTime());
    }

    // The run just lost is one of the losses counted, so the first restart after a loss is made at once
    private Future<Requeue> restartAfterLoss(MicroserviceDeployment current, DeploymentState desired, Workload workload,
                                             ProjectDeployment target, MicroserviceArtifact artifact) {
        long since = Math.max(current.getState().getDesiredAt(), System.currentTimeMillis() - LOSS_WINDOW.toMillis());
        return workloadRepository.countFailedForExcept(madeBy(current), since, BACKED_OFF)
                .compose(losses -> restartAfter(current, desired, workload, target, artifact,
                                                backoff(LOSS_RESTART_DELAY, MAX_LOSS_RESTART_DELAY, losses - 1),
                                                describeFailure(workload) + "; " + losses + " time(s) in the last "
                                                        + LOSS_WINDOW.toMinutes() + " minutes"));
    }

    // What a person reads about a failed run: its exit code, or the failure the node or the server recorded
    private static String describeFailure(Workload workload) {
        WorkloadFailure failure = workload.getFailure();
        String ret;
        if (failure == null || failure.type() == WorkloadFailureType.EXITED) {
            ret = workload.getExitCode() != null
                    ? "The VM exited with code " + workload.getExitCode()
                    : "The VM is no longer running";
        } else {
            ret = failure.type().getDescription() + (failure.message() != null ? ": " + failure.message() : "");
        }
        return ret;
    }

    private Future<Requeue> restartAfter(MicroserviceDeployment current, DeploymentState desired, Workload workload,
                                         ProjectDeployment target, MicroserviceArtifact artifact, Duration delay, String reason) {
        Duration remaining = delay.minus(sinceEnded(workload));
        Future<Requeue> ret;
        if (remaining.isPositive()) {
            Instant restartAt = Instant.now().plus(remaining);
            ret = microserviceDeploymentRepository.recordRestartWait(current.getId(), reason + "; started again at " + restartAt,
                                                                     Date.from(restartAt))
                    .map(Requeue.after(remaining));
        } else {
            ret = deploy(current, desired, target, artifact);
        }
        return ret;
    }

    private static WatchedParent madeBy(MicroserviceDeployment deployment) {
        return new WatchedParent(WatchedType.MICROSERVICE_DEPLOYMENT, deployment.getOrganizationId(), deployment.getId());
    }

    // Doubles the delay with each attempt after the first, up to the cap; zero attempts wait nothing
    private static Duration backoff(Duration delay, Duration max, long attempts) {
        Duration ret;
        if (attempts <= 0) {
            ret = Duration.ZERO;
        } else {
            Duration doubled = delay.multipliedBy(1L << Math.min(attempts - 1, 10));
            ret = doubled.compareTo(max) < 0 ? doubled : max;
        }
        return ret;
    }

    private static Duration sinceEnded(Workload workload) {
        return workload.getUpdated() == null ? BACKOFF_DELAY : Duration.ofMillis(System.currentTimeMillis() - workload.getUpdated().getTime());
    }

    /**
     * Runs the microservice in a fresh VM on the project's node with its own machine identity, and
     * records the outcome: the VM and its module, and that the intent is answered, or why the VM
     * could not be started, in which case it is started again. While the node is not taking
     * workloads the deployment is reported failed and looks again every {@link #NODE_WAIT}.
     */
    private Future<Requeue> deploy(MicroserviceDeployment current, DeploymentState desired, ProjectDeployment target, MicroserviceArtifact artifact) {
        return Future.all(projectRepository.findById(current.getProjectId(), current.getOrganizationId()),
                          vmNodeRepository.findById(target.getNodeId()))
                .compose(found -> {
                    Project project = found.resultAt(0);
                    VmNode node = found.resultAt(1);
                    Future<Requeue> ret;
                    if (project == null) {
                        ret = Future.succeededFuture(Requeue.NONE);
                    } else if (node == null || !node.getState().isReconciled()) {
                        ret = awaitNode(current, desired, target.getNodeId());
                    } else {
                        ret = projectDeployIdentityService.issueRuntimeCredentials(project, current)
                                .compose(credentials -> start(current, desired, artifact,
                                                              projectWorkloadFactory.runtime(project, target.getNodeId(), target.getHostDir(), current,
                                                                                             entryPointOf(artifact), artifact.allowedHosts(), credentials)))
                                // the failure is reported before the pass fails, so the deploy job and the console see why
                                .recover(error -> failIntent(current, desired, error.getMessage())
                                        .transform(reported -> Future.failedFuture(error)));
                    }
                    return ret;
                });
    }

    private Future<Requeue> start(MicroserviceDeployment current, DeploymentState desired, MicroserviceArtifact artifact, Workload workload) {
        // the VM is the deployment's before it starts, so a pass after a start that failed, went
        // unanswered, or whose answer could not be written finds it instead of starting another
        workload.setId(UUID.randomUUID().toString());
        return microserviceDeploymentRepository.recordWorkload(current.getId(), workload.getId(), entryPointOf(artifact), artifact.allowedHosts())
                .compose(recorded -> workloadOrchestrationService.deployWorkload(workload))
                .transform(started -> {
                    Future<Requeue> ret;
                    if (started.succeeded()) {
                        ret = answered(current, desired, new DeploymentState(DeploymentStatusType.DEPLOYED, desired.commitSha()), null);
                    } else if (started.cause() instanceof RpcServiceUnavailableException) {
                        // the node may be running the VM; the workload marked unreachable brings the record
                        // back here, onto the path that starts nothing beside it
                        ret = Future.succeededFuture(Requeue.NONE);
                    } else {
                        ret = Future.failedFuture(started.cause());
                    }
                    return ret;
                });
    }

    // A node is placeable exactly when its state is reconciled; until then no credentials are issued
    // and no start is made that could only fail, and a wait already reported is not written again
    private Future<Requeue> awaitNode(MicroserviceDeployment current, DeploymentState desired, String nodeId) {
        String message = "Node " + nodeId + " is not taking workloads; the microservice starts once it is";
        ReconcileState<DeploymentState> state = current.getState();
        Future<Requeue> ret;
        if (message.equals(current.getFailureMessage()) && state.getObservedGeneration() >= state.getGeneration()) {
            ret = Future.succeededFuture(Requeue.after(NODE_WAIT));
        } else {
            ret = failIntent(current, desired, message).map(Requeue.after(NODE_WAIT));
        }
        return ret;
    }

    // The record answers the intent with what the microservice is, and why when it is not running as it should
    private Future<Requeue> answered(MicroserviceDeployment current, DeploymentState desired, DeploymentState observed, String failure) {
        return microserviceDeploymentRepository.recordFailure(current.getId(), failure)
                .compose(v -> microserviceDeploymentRepository.reportObserved(current.getId(), observed, current.getState().getGeneration(),
                                                                              "deploy of " + desired.commitSha()))
                .map(Requeue.NONE);
    }

    private Future<Requeue> failIntent(MicroserviceDeployment current, DeploymentState desired, String message) {
        return answered(current, desired, new DeploymentState(DeploymentStatusType.FAILED, DeploymentState.commitOf(current.getState().getObserved())), message);
    }

    /**
     * Stops the microservice's VM when one runs, removes its machine identity, and deletes the record.
     * What is already gone is not a failure: a VM on a node the platform cannot reach is cut off by
     * the removal of its machine at its next reconnect.
     */
    private Future<Requeue> finalizeRemoval(MicroserviceDeployment current) {
        log.info("Removing microservice {} of project {}", current.getName(), current.getProjectId());
        return workloadOf(current)
                .compose(workload -> workload != null
                        ? workloadOrchestrationService.stopWorkload(workload.getId())
                                                      .recover(error -> {
                                                          log.warn("Workload {} of microservice {} could not be stopped: {}",
                                                                   workload.getId(), current.getName(), error.getMessage());
                                                          return Future.succeededFuture();
                                                      })
                        : Future.succeededFuture())
                // a run that could not be stopped is still open and keeps its record and logs
                .compose(v -> workloadRemovalService.deleteEndedMadeBy(
                        new WatchedParent(WatchedType.MICROSERVICE_DEPLOYMENT, current.getOrganizationId(), current.getId())))
                .compose(v -> removeMachine(current))
                .compose(v -> microserviceDeploymentRepository.deleteByIdSync(current.getId()))
                .map(Requeue.NONE);
    }

    // A machine an org member already removed from the console deletes as nothing; any other failure fails
    // the reconcile, which is retried, so the machine's credentials never outlive the microservice unnoticed
    private Future<Void> removeMachine(MicroserviceDeployment deployment) {
        return deployment.getMachineIdentityId() == null
                ? Future.succeededFuture()
                : participantIdentityService.deleteById(deployment.getMachineIdentityId());
    }
}
