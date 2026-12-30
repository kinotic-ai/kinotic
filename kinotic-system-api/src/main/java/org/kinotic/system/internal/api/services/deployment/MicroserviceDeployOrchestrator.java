package org.kinotic.system.internal.api.services.deployment;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.Requeue;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.services.Reconciler;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.MicroserviceFailingAlert;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.kinotic.management.api.model.deployment.DeploymentState;
import org.kinotic.management.api.model.deployment.DeploymentStatusType;
import org.kinotic.management.api.model.deployment.MicroserviceArtifact;
import org.kinotic.management.api.model.deployment.MicroserviceDeployment;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadFailure;
import org.kinotic.management.api.model.workload.WorkloadFailureType;
import org.kinotic.management.api.model.workload.WorkloadProcess;
import org.kinotic.management.api.model.workload.WorkloadProcessEndType;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.model.workload.WorkloadType;
import org.kinotic.management.api.repositories.AlertRepository;
import org.kinotic.management.api.repositories.MicroserviceDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.system.api.exceptions.PlacementRefusedException;
import org.kinotic.system.api.model.workload.VmNode;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.kinotic.system.internal.api.services.workload.WorkloadSecretIssuer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Date;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Keeps each microservice of a deployed project running as its deployment says it should: the worker
 * the reconcile master calls for a {@link MicroserviceDeployment} when its intent changes, when its
 * workload changes, and when it is found not in its desired state. The microservice runs as one detached
 * workload on the project's node, which starts its VM again whenever it ends, and the runner in the VM
 * starts the microservice's process again whenever that ends; both report what happened, and whether to
 * go on is decided here. The worker keeps one workload with the module and network policy the commit
 * names: a workload started with them is kept, and picks the commit up through the reload sentinel the
 * sync workload wrote; one whose module or policy moved, or whose VM an earlier commit left waiting to be
 * started again, is stopped and, once it has ended, replaced; one that ended, which only a stop or the
 * loss of its node does, is replaced at once.
 * <p>
 * The deployment says which of these the microservice is in: {@link DeploymentStatusType#STARTING} until
 * its process is up from the commit, {@link DeploymentStatusType#DEPLOYED} once it is,
 * {@link DeploymentStatusType#RESTARTING} with the reason while its process or its VM is started again,
 * {@link DeploymentStatusType#WAITING_FOR_ROOM} while its node takes no workloads or has no room for it,
 * marked {@link StatusConditionType#NO_ROOM} until it has, and {@link DeploymentStatusType#FAILED} once
 * nothing starts it again but a new intent: its process kept ending, which only a change of its code or
 * of what it depends on ends, so its workload is stopped, or there is nothing to start it from. A VM that
 * cannot be started is tried for as long as it takes. A workload on a node the system cannot reach is left
 * as it is, since it may well be running, and the deployment says so.
 * <p>
 * A deployment whose removal was asked
 * for, or whose recorded intent says the commit dropped the microservice, is finalized: its workload
 * stopped and ended, the records and logs of its workloads deleted, its machine identity removed, its
 * record deleted.
 * <p>
 * It also issues the secrets of each start of a microservice's VM: the credentials of the microservice's
 * machine, rotated by every start.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MicroserviceDeployOrchestrator implements Reconciler<MicroserviceDeployment>, WorkloadSecretIssuer {

    // How often a microservice whose node is not taking workloads looks again: the longest it stays
    // down once the node is back
    private static final Duration NODE_WAIT = Duration.ofSeconds(5);

    // How often a microservice its node has no room for asks for a place again
    private static final Duration ROOM_WAIT = Duration.ofSeconds(30);

    // The deploy job records the commit's artifacts before it writes the intents; an intent ahead of
    // its artifacts is looked at again once the job has caught up
    private static final Duration ARTIFACTS_WAIT = Duration.ofSeconds(10);

    // How often a removal looks again while the node stops the microservice's VM
    private static final Duration STOP_WAIT = Duration.ofSeconds(5);

    // How long a VM its node started again must stay up before the microservice's failing alert clears:
    // the run after which the node counts its failures afresh
    private static final Duration FAILING_SETTLE = Duration.ofMinutes(10);

    // Ends in a row, with the runner's growing delay between them, after which a process is failing
    // rather than recovering, about fifteen seconds, and after which it is stopped, about five minutes
    private static final int FAILING_CRASHES = 5;
    private static final int MAX_CRASHES = 15;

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
    private final AlertRepository alertRepository;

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
            // a release that kept the microservices a commit dropped wrote this intent
            ret = microserviceDeploymentRepository.requestDeletion(current.getId(), "dropped by commit " + desired.commitSha())
                                                  .map(Requeue.NONE);
        } else {
            ret = Future.all(workloadOf(current),
                             projectDeploymentRepository.findById(current.getProjectId(), current.getOrganizationId()))
                        .compose(found -> ensureRunning(current, desired, found.resultAt(0), found.resultAt(1)));
        }
        return ret;
    }

    @Override
    public Set<WorkloadType> issuedTypes() {
        return Set.of(WorkloadType.MICROSERVICE);
    }

    @Override
    public Future<Map<String, String>> issueSecrets(Workload workload) {
        String deploymentId = workload.getState().getParent().id();
        return microserviceDeploymentRepository.findById(deploymentId)
                .compose(deployment -> {
                    Future<Map<String, String>> ret;
                    if (deployment == null) {
                        ret = Future.failedFuture(new IllegalStateException("Microservice deployment " + deploymentId + " no longer exists"));
                    } else {
                        ret = projectRepository.findById(deployment.getProjectId(), deployment.getOrganizationId())
                                .compose(project -> project == null
                                        ? Future.failedFuture(new IllegalStateException("Project " + deployment.getProjectId() + " no longer exists"))
                                        : projectDeployIdentityService.issueRuntimeCredentials(project, deployment))
                                .map(projectWorkloadFactory::connectionSecrets);
                    }
                    return ret;
                });
    }

    private Future<Workload> workloadOf(MicroserviceDeployment deployment) {
        return deployment.getWorkloadId() == null
                ? Future.succeededFuture()
                : workloadRepository.findById(deployment.getWorkloadId());
    }

    private Future<Requeue> ensureRunning(MicroserviceDeployment current, DeploymentState desired, Workload workload, ProjectDeployment target) {
        Future<Requeue> ret;
        // only an open workload can still be on its node; an ended one keeps the mark it ended with
        StatusCondition unreachable = workload == null || !workload.getStatus().isOpen() ? null
                : StatusConditions.find(workload.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE).orElse(null);
        if (unreachable != null) {
            // the VM may well be running on the far side of a partition, so nothing is deployed beside it;
            // the node's next report, or its loss, brings the record back here
            ret = microserviceDeploymentRepository.setCondition(current.getId(), unreachable, "workload " + workload.getId())
                                                  .map(Requeue.NONE);
        } else if (StatusConditions.has(current.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE)) {
            ret = microserviceDeploymentRepository.clearCondition(current.getId(), StatusConditionType.NODE_UNREACHABLE, "workload reachable")
                                                  .compose(cleared -> decide(current, desired, workload, target));
        } else {
            ret = decide(current, desired, workload, target);
        }
        return ret;
    }

    private Future<Requeue> decide(MicroserviceDeployment current, DeploymentState desired, Workload workload, ProjectDeployment target) {
        boolean intentSeen = current.getState().isIntentAnswered();
        boolean targetReady = target != null && target.getNodeId() != null
                && target.getArtifacts() != null && desired.commitSha().equals(target.getArtifacts().commitSha());
        Future<Requeue> ret;
        if (workload != null && workload.getStatus() == WorkloadStatus.STOPPING) {
            // the replacement waits for the VM it replaces to stop; its end brings the record back here
            ret = Future.succeededFuture(Requeue.NONE);
        } else if (stoppedTrying(current)) {
            // a pass that recorded the failure and could not stop the workload leaves it to this one
            ret = workload != null && workload.getStatus().isOpen()
                    ? workloadOrchestrationService.stopWorkload(workload.getId()).map(Requeue.NONE)
                    : Future.succeededFuture(Requeue.NONE);
        } else if (!targetReady && intentSeen && workload != null && workload.getStatus().isOpen()) {
            // a later commit is being deployed, or its deployment failed: the workload of this intent stays
            // as it is, and what its node reports is still the answer
            ret = answerFrom(current, desired, workload);
        } else if (target == null || target.getNodeId() == null) {
            ret = fail(current, "Project " + current.getProjectId() + " has no deployment target; deploy the project first");
        } else if (!targetReady) {
            // the deployment of a later commit failed and left its checkout, so nothing of this one can be started
            ret = failed(target)
                    ? fail(current, describeEnd(workload) + " after the project's last deployment failed; "
                            + "push a fix or deploy the project again")
                    : Future.succeededFuture(Requeue.after(ARTIFACTS_WAIT));
        } else {
            MicroserviceArtifact artifact = target.getArtifacts().microservices().stream()
                                                  .filter(candidate -> candidate.name().equals(current.getName()))
                                                  .findFirst()
                                                  .orElse(null);
            if (artifact == null) {
                ret = fail(current, "Commit " + desired.commitSha() + " has no microservice " + current.getName());
            } else {
                ret = ensureWorkload(current, desired, workload, target, artifact);
            }
        }
        return ret;
    }

    private Future<Requeue> ensureWorkload(MicroserviceDeployment current, DeploymentState desired, Workload workload,
                                           ProjectDeployment target, MicroserviceArtifact artifact) {
        boolean open = workload != null && workload.getStatus().isOpen();
        // a workload placed before workloads carried their type is issued no secrets, so a VM of one that its
        // node has to start again cannot connect, and the workload is replaced instead
        boolean restartable = workload == null || workload.getType() != null || workload.getStatus() != WorkloadStatus.RESTARTING;
        Future<Requeue> ret;
        if (open && startedAs(current, artifact) && restartable && !waitedForEarlierIntent(current, workload)) {
            // the running supervisor picks the new commit up through the reload sentinel the sync workload wrote
            ret = answerFrom(current, desired, workload);
        } else if (open) {
            ret = workloadOrchestrationService.stopWorkload(workload.getId()).map(Requeue.NONE);
        } else {
            ret = deploy(current, target, artifact);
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

    /**
     * Reports what the workload's node and the runner in its VM say of the microservice, and decides
     * whether that answers the intent. The microservice's failing alert is raised once its VM waits to be
     * started again or its process has ended {@link #FAILING_CRASHES} times in a row, and cleared once it
     * is up, or, for a VM its node started again, once that VM has stayed up {@link #FAILING_SETTLE}.
     */
    private Future<Requeue> answerFrom(MicroserviceDeployment current, DeploymentState desired, Workload workload) {
        Future<Requeue> ret;
        if (workload.getStatus() == WorkloadStatus.RESTARTING && workload.getRestartAt() != null) {
            String reason = describeEnd(workload) + "; started again at " + workload.getRestartAt().toInstant()
                    + ", restart " + (workload.getRestartCount() + 1);
            // a node that restarted says nothing of the commit, so a deployment waiting for the answer waits on
            boolean nodeLost = workload.getFailure() != null && workload.getFailure().type() == WorkloadFailureType.NODE_LOST;
            ret = nodeLost && !current.getState().isIntentAnswered()
                    ? reportUnanswered(current, DeploymentStatusType.RESTARTING, reason, workload.getRestartAt())
                    : answerFailing(current, DeploymentStatusType.RESTARTING, reason, workload.getRestartAt());
        } else if (workload.getStatus() == WorkloadStatus.RUNNING) {
            ret = answerFromProcess(current, desired, workload);
        } else if (workload.getRestartCount() == 0) {
            ret = reportUnanswered(current, DeploymentStatusType.STARTING, null, null);
        } else {
            // a VM being started again is still restarting until it runs
            ret = Future.succeededFuture(Requeue.NONE);
        }
        return ret;
    }

    // The part of answerFrom(...) for a VM that is up, whose process decides
    private Future<Requeue> answerFromProcess(MicroserviceDeployment current, DeploymentState desired, Workload workload) {
        WorkloadProcess process = workload.getProcess();
        Future<Requeue> ret;
        if (workload.getType() == null) {
            // a workload placed before workloads carried their type reports no process, so its VM answers for it
            ret = answerUp(current, desired, workload);
        } else if (process == null || !speaksFor(current, desired, workload)) {
            ret = reportUnanswered(current, DeploymentStatusType.STARTING, null, null);
        } else if (process.crashCount() >= crashesAllowed(process)) {
            // reported first: a workload that ended with the deployment not failed would be replaced
            ret = fail(current, describeCrashes(process) + "; push a fix, or restart it once the cause is gone")
                    .compose(reported -> workloadOrchestrationService.stopWorkload(workload.getId()))
                    .map(Requeue.NONE);
        } else if (process.crashCount() >= FAILING_CRASHES) {
            ret = answerFailing(current, DeploymentStatusType.RESTARTING, describeCrashes(process), null);
        } else if (process.crashCount() > 0) {
            // the count returns to zero once the process has stayed up, so one that ends moments after each
            // start is restarting throughout
            ret = reportUnanswered(current, DeploymentStatusType.RESTARTING, describeCrashes(process), null);
        } else if (process.up()) {
            ret = answerUp(current, desired, workload);
        } else {
            ret = reportUnanswered(current, DeploymentStatusType.STARTING, null, null);
        }
        return ret;
    }

    /**
     * Whether what the workload's process does answers the current intent. An intent already answered is
     * answered on by whatever the VM runs; one that is not needs the process of its commit, and, when an
     * earlier run of the same commit left the process failing, what it did since the intent was written.
     */
    private static boolean speaksFor(MicroserviceDeployment current, DeploymentState desired, Workload workload) {
        ReconcileState<DeploymentState> state = current.getState();
        WorkloadProcess process = workload.getProcess();
        return state.isIntentAnswered()
                || desired.commitSha().equals(process.commitSha())
                    && (process.crashCount() == 0 || workload.getProcessUpdated().getTime() >= state.getDesiredAt());
    }

    private Future<Requeue> answerUp(MicroserviceDeployment current, DeploymentState desired, Workload workload) {
        // updated is when the run reached RUNNING
        Duration settling = workload.getRestartCount() == 0 || workload.getUpdated() == null ? Duration.ZERO
                : FAILING_SETTLE.minus(Duration.ofMillis(System.currentTimeMillis() - workload.getUpdated().getTime()));
        // the alert is settled before the intent is reported answered: a pass that could not settle it fails
        // and is retried, where an answered intent is not looked at again
        return (settling.isPositive() && current.getState().isIntentAnswered() ? Future.<Void>succeededFuture() : clearFailing(current))
                .compose(v -> clearRefusal(current))
                .compose(v -> report(current, new DeploymentState(DeploymentStatusType.DEPLOYED, desired.commitSha()), true, null, null))
                .map(settling.isPositive() ? Requeue.after(settling) : Requeue.NONE);
    }

    // Code that cannot be loaded stays so until a push, and is stopped as soon as it counts as failing. Any
    // other end may be of something that passes, such as a dependency that is down
    private static int crashesAllowed(WorkloadProcess process) {
        return process.lastEnd() != null && process.lastEnd().type() == WorkloadProcessEndType.NOT_LOADED
                ? FAILING_CRASHES
                : MAX_CRASHES;
    }

    // What a person reads about a process that keeps ending
    private static String describeCrashes(WorkloadProcess process) {
        return (process.lastEnd() == null ? "The process ended" : process.lastEnd().describe())
                + (process.crashCount() == 1 ? "; it is started again" : "; it ended " + process.crashCount() + " times in a row");
    }

    // What a person reads about why a VM ended: its exit code, or the failure its node recorded
    private static String describeEnd(Workload workload) {
        WorkloadFailure failure = workload == null ? null : workload.getFailure();
        String ret;
        if (failure != null && failure.type() != WorkloadFailureType.EXITED) {
            ret = failure.describe();
        } else if (workload != null && workload.getExitCode() != null) {
            ret = "The VM exited with code " + workload.getExitCode();
        } else {
            ret = "The VM is no longer running";
        }
        return ret;
    }

    // Whether the workload's VM waited to be started again when the current intent was written, so the
    // intent is owed a VM now
    private static boolean waitedForEarlierIntent(MicroserviceDeployment current, Workload workload) {
        ReconcileState<DeploymentState> state = current.getState();
        return workload.getStatus() == WorkloadStatus.RESTARTING
                && !state.isIntentAnswered()
                && workload.getCreated().getTime() < state.getDesiredAt();
    }

    // Whether the current intent was answered as failed for good. A failure with a restart time or a mark
    // for room was recorded by a release that reported a microservice it still tried as failed
    private static boolean stoppedTrying(MicroserviceDeployment current) {
        ReconcileState<DeploymentState> state = current.getState();
        return state.isIntentAnswered()
                && state.getObserved() != null && state.getObserved().phase() == DeploymentStatusType.FAILED
                && current.getRestartAt() == null
                && !StatusConditions.has(state.getConditions(), StatusConditionType.NO_ROOM);
    }

    private static boolean failed(ProjectDeployment project) {
        ReconcileState<DeploymentState> state = project.getState();
        return state.isIntentAnswered() && state.getObserved() != null && state.getObserved().phase() == DeploymentStatusType.FAILED;
    }

    /**
     * Assigns the microservice a fresh detached workload on the project's node, recorded on the
     * deployment before it is assigned so a pass after a write that failed finds it, and leaves the
     * answer to what the node reports. While the node is not taking workloads, or has no room for this
     * one, the deployment is reported waiting for room, marked {@link StatusConditionType#NO_ROOM}, and
     * looks again every {@link #NODE_WAIT} or {@link #ROOM_WAIT}. An assignment that failed for any other
     * reason is reported restarting and fails the pass, which the reconciler retries.
     */
    private Future<Requeue> deploy(MicroserviceDeployment current, ProjectDeployment target, MicroserviceArtifact artifact) {
        return Future.all(projectRepository.findById(current.getProjectId(), current.getOrganizationId()),
                          vmNodeRepository.findById(target.getNodeId()))
                .compose(found -> {
                    Project project = found.resultAt(0);
                    VmNode node = found.resultAt(1);
                    Future<Requeue> ret;
                    if (project == null) {
                        ret = Future.succeededFuture(Requeue.NONE);
                    } else if (node == null || !node.getState().isReconciled()) {
                        // a node is placeable exactly when its state is reconciled; until then nothing is assigned to it
                        ret = refused(current, "Node " + target.getNodeId() + " is not taking workloads; the microservice starts once it is",
                                      NODE_WAIT);
                    } else {
                        Workload workload = projectWorkloadFactory.runtime(project, target.getNodeId(), target.getHostDir(), current,
                                                                           entryPointOf(artifact), artifact.allowedHosts());
                        workload.setId(UUID.randomUUID().toString());
                        ret = microserviceDeploymentRepository.recordWorkload(current.getId(), workload.getId(), entryPointOf(artifact), artifact.allowedHosts())
                                .compose(recorded -> workloadOrchestrationService.deployWorkloadKeepingRoom(workload, keptFor(current)))
                                .compose(assigned -> clearRefusal(current))
                                .map(Requeue.NONE)
                                // the failure is reported before the pass fails, so the deploy job and the console see why
                                .recover(error -> error instanceof PlacementRefusedException
                                        ? refused(current, error.getMessage(), ROOM_WAIT)
                                        : clearRefusal(current)
                                                .compose(cleared -> answerFailing(current, DeploymentStatusType.RESTARTING,
                                                                                  "The VM could not be placed: " + error.getMessage(), null))
                                                .transform(reported -> Future.failedFuture(error)));
                    }
                    return ret;
                });
    }

    // The first VM of a microservice leaves the room its node keeps for deployments. One that has run may
    // use that room, so a full node never keeps it from coming back
    private static PlacementRequest keptFor(MicroserviceDeployment current) {
        return DeploymentState.commitOf(current.getState().getObserved()) == null
                ? ProjectWorkloadSizes.keptForDeployments()
                : new PlacementRequest();
    }

    // Reports that the node gave the microservice no place, which the deploy job tells by the mark from a VM
    // that would not start, and asks for another look after the wait
    private Future<Requeue> refused(MicroserviceDeployment current, String message, Duration wait) {
        // a mark already set keeps its date
        return microserviceDeploymentRepository.setCondition(current.getId(),
                                                             new StatusCondition(StatusConditionType.NO_ROOM, message, new Date()),
                                                             "placement refused")
                                               .compose(marked -> answerFailing(current, DeploymentStatusType.WAITING_FOR_ROOM, message, null))
                                               .map(Requeue.after(wait));
    }

    private Future<Void> clearRefusal(MicroserviceDeployment current) {
        return StatusConditions.has(current.getState().getConditions(), StatusConditionType.NO_ROOM)
                ? microserviceDeploymentRepository.clearCondition(current.getId(), StatusConditionType.NO_ROOM, "placed").mapEmpty()
                : Future.succeededFuture();
    }

    // Answers the intent with a microservice that is not up, and will not be tried again before a new one
    private Future<Requeue> fail(MicroserviceDeployment current, String message) {
        return answerFailing(current, DeploymentStatusType.FAILED, message, null);
    }

    // Answers the intent with a microservice that is not up. The alert is raised before the answer, so a pass
    // that could not raise it is retried
    private Future<Requeue> answerFailing(MicroserviceDeployment current, DeploymentStatusType phase, String message, Date restartAt) {
        DeploymentState observed = new DeploymentState(phase, DeploymentState.commitOf(current.getState().getObserved()));
        return reported(current, observed, true, message, restartAt)
                ? Future.succeededFuture(Requeue.NONE)
                : raiseFailing(current, message).compose(v -> report(current, observed, true, message, restartAt));
    }

    // Reports what the microservice is while the intent, if it has no answer yet, still waits for one
    private Future<Requeue> reportUnanswered(MicroserviceDeployment current, DeploymentStatusType phase, String message, Date restartAt) {
        return report(current, new DeploymentState(phase, DeploymentState.commitOf(current.getState().getObserved())), false, message, restartAt);
    }

    // Records what the microservice is, and why when it is not running as it should, once each. The reason
    // is written first, so whoever reads the state finds the reason with it
    private Future<Requeue> report(MicroserviceDeployment current, DeploymentState observed, boolean answers, String message, Date restartAt) {
        ReconcileState<DeploymentState> state = current.getState();
        return reported(current, observed, answers, message, restartAt)
                ? Future.succeededFuture(Requeue.NONE)
                : microserviceDeploymentRepository.recordFailure(current.getId(), message, restartAt)
                        .compose(v -> microserviceDeploymentRepository.reportObserved(current.getId(), observed,
                                                                                      answers ? state.getGeneration() : state.getObservedGeneration(),
                                                                                      "deploy of " + state.getDesired().commitSha()))
                        .map(Requeue.NONE);
    }

    private static boolean reported(MicroserviceDeployment current, DeploymentState observed, boolean answers, String message, Date restartAt) {
        ReconcileState<DeploymentState> state = current.getState();
        return (!answers || state.isIntentAnswered())
                && observed.equals(state.getObserved())
                && Objects.equals(message, current.getFailureMessage())
                && Objects.equals(restartAt, current.getRestartAt());
    }

    private Future<Void> raiseFailing(MicroserviceDeployment deployment, String reason) {
        Alert alert = new MicroserviceFailingAlert().setId(AlertRepository.alertId(AlertType.MICROSERVICE_FAILING, deployment.getId()))
                                                    .setOrganizationId(deployment.getOrganizationId())
                                                    .setApplicationId(deployment.getApplicationId())
                                                    .setProjectId(deployment.getProjectId())
                                                    .setSubjectId(deployment.getId())
                                                    .setReason("Microservice " + deployment.getName() + ": " + reason)
                                                    .setCreated(new Date());
        return alertRepository.raise(alert);
    }

    private Future<Void> clearFailing(MicroserviceDeployment deployment) {
        return alertRepository.clear(AlertRepository.alertId(AlertType.MICROSERVICE_FAILING, deployment.getId()), deployment.getOrganizationId());
    }

    /**
     * Stops the microservice's workload and waits for its node to stop it, unless the node is not
     * answering, then deletes the records and logs of its workloads, removes its machine identity, and
     * deletes the record. A VM on a node the system cannot reach is stopped by that node once it
     * answers again, and is cut off by the removal of its machine at its next reconnect.
     */
    private Future<Requeue> finalizeRemoval(MicroserviceDeployment current) {
        log.info("Removing microservice {} of project {}", current.getName(), current.getProjectId());
        return workloadOrchestrationService.stopWorkloads(Stream.of(current.getWorkloadId()).filter(Objects::nonNull).toList())
                .compose(stopping -> stopping
                        ? Future.succeededFuture(Requeue.after(STOP_WAIT))
                        // a workload whose node is not answering is still open and keeps its record and logs
                        : workloadRemovalService.deleteEndedMadeBy(
                                        new WatchedParent(WatchedType.MICROSERVICE_DEPLOYMENT, current.getOrganizationId(), current.getId()))
                                .compose(v -> removeMachine(current))
                                .compose(v -> clearFailing(current))
                                .compose(v -> microserviceDeploymentRepository.deleteByIdSync(current.getId()))
                                .map(Requeue.NONE));
    }

    // A machine an org member already removed from the console deletes as nothing; any other failure fails
    // the reconcile, which is retried, so the machine's credentials never outlive the microservice unnoticed
    private Future<Void> removeMachine(MicroserviceDeployment deployment) {
        return deployment.getMachineIdentityId() == null
                ? Future.succeededFuture()
                : participantIdentityService.deleteById(deployment.getMachineIdentityId());
    }
}
