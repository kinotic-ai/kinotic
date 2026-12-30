package org.kinotic.system.internal.api.services.deployment;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.services.Reconciler;
import org.kinotic.domain.api.model.Requeue;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.MicroserviceFailingAlert;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.kinotic.management.api.model.deployment.DeploymentState;
import org.kinotic.management.api.model.deployment.DeploymentStatusType;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.management.api.model.deployment.MicroserviceArtifact;
import org.kinotic.management.api.model.deployment.MicroserviceDeployment;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.repositories.AlertRepository;
import org.kinotic.management.api.repositories.MicroserviceDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.system.api.exceptions.PlacementRefusedException;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.system.internal.api.services.billing.MicroserviceBilling;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.Set;

/**
 * Keeps each microservice of a deployed project running as its deployment says it should: the worker
 * the reconcile master calls for a {@link MicroserviceDeployment} when its intent changes, when its
 * workload changes, and when it is found not in its desired state. A running VM that starts the
 * module the commit names is kept, and picks the commit up through the reload sentinel the sync
 * workload wrote; one whose module moved is stopped and replaced; one whose run ended is replaced,
 * after a wait when it failed; one whose run ended because the microservice itself ends every time it
 * is started is reported failed and tried again every hour, or at once by a new commit or a restart;
 * one on a node the system cannot reach is left alone, since it may well be running, and the deployment says so beside what it
 * reports. A deployment whose removal was asked for, or whose recorded intent says the commit
 * dropped the microservice, is finalized: its VM stopped, the records and logs of its runs that
 * have ended deleted, its machine identity removed, its record deleted.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MicroserviceDeployOrchestrator implements Reconciler<MicroserviceDeployment> {

    /** How long a VM that failed waits before it is started again. */
    static final Duration RESTART_DELAY = Duration.ofSeconds(30);
    /** The longest a VM that keeps failing waits between starts. */
    static final Duration MAX_RESTART_DELAY = Duration.ofMinutes(10);
    /** How long a microservice that ends every time it is started waits before it is tried again. */
    static final Duration CRASH_LOOP_DELAY = Duration.ofHours(1);

    // How long a VM started again must stay up for its microservice to count as running: longer than the
    // twelve and a half minutes the runner can take to give up on one
    private static final Duration STAYED_UP = Duration.ofMinutes(15);

    // The deploy job records the commit's artifacts before it writes the intents; an intent ahead of
    // its artifacts is looked at again once the job has caught up
    private static final Duration ARTIFACTS_WAIT = Duration.ofSeconds(10);

    // The exit code of the workload runner's supervise.ts once it has given up on a microservice that
    // ends every time it is started, and the least time it takes to
    private static final int CRASH_LOOP_EXIT_CODE = 70;
    private static final Duration CRASH_LOOP_DURATION = Duration.ofMinutes(5);

    private final MicroserviceDeploymentRepository microserviceDeploymentRepository;
    private final ProjectRepository projectRepository;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final WorkloadRepository workloadRepository;
    private final WorkloadOrchestrationService workloadOrchestrationService;
    private final WorkloadRemovalService workloadRemovalService;
    private final ProjectDeployIdentityService projectDeployIdentityService;
    private final ProjectWorkloadFactory projectWorkloadFactory;
    private final ParticipantIdentityService participantIdentityService;
    private final OrganizationService organizationService;
    // present where Kinotic Cloud bills organizations
    private final Optional<MicroserviceBilling> microserviceBilling;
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
            ret = bill(current).map(Requeue.NONE);
        } else {
            ret = bill(current)
                    .compose(v -> organizationService.findById(current.getOrganizationId()))
                    .compose(organization -> organization != null && organization.getDeactivated() != null
                            ? suspend(current)
                            : reconcileIntent(current, desired));
        }
        return ret;
    }

    // a deployment is billed from its own state each time it is reconciled, so billing that fails is caught up the next time
    private Future<Void> bill(MicroserviceDeployment current) {
        return microserviceBilling.map(billing -> billing.track(current).recover(error -> {
                                      log.warn("Could not bring the billing of microservice {} of project {} up to date",
                                               current.getName(), current.getProjectId(), error);
                                      return Future.<Void>succeededFuture();
                                  }))
                                  .orElseGet(Future::succeededFuture);
    }

    // a failure fails the removal, so the record is kept and the removal retried until its runs are ended
    private Future<Void> endBilling(MicroserviceDeployment current) {
        return microserviceBilling.map(billing -> billing.untrack(current)).orElseGet(Future::succeededFuture);
    }

    private Future<Requeue> reconcileIntent(MicroserviceDeployment current, DeploymentState desired) {
        Future<Requeue> ret;
        if (desired.phase() == DeploymentStatusType.ORPHANED) {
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

    // a deactivated organization's VM is stopped, and a stop that fails is retried before the deployment is reported
    // suspended; reactivating the organization renews the intent, which deploys it again
    private Future<Requeue> suspend(MicroserviceDeployment current) {
        return stopWorkloadOf(current)
                .compose(v -> microserviceDeploymentRepository.reportObserved(current.getId(),
                                                                              new DeploymentState(DeploymentStatusType.SUSPENDED,
                                                                                                  DeploymentState.commitOf(current.getState().getObserved())),
                                                                              current.getState().getGeneration(),
                                                                              "organization deactivated"))
                .map(Requeue.NONE);
    }

    private Future<Workload> workloadOf(MicroserviceDeployment deployment) {
        return deployment.getWorkloadId() == null
                ? Future.succeededFuture()
                : workloadRepository.findById(deployment.getWorkloadId());
    }

    private Future<Requeue> ensureRunning(MicroserviceDeployment current, DeploymentState desired, Workload workload, ProjectDeployment target) {
        Future<Requeue> ret;
        StatusCondition unreachable = workload == null ? null
                : StatusConditions.find(workload.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE).orElse(null);
        if (unreachable != null) {
            // the VM may well be running on the far side of a partition, so nothing is deployed beside
            // it; the node's next report, or its loss, brings the record back here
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
        ReconcileState<DeploymentState> state = current.getState();
        boolean intentSeen = state.isIntentAnswered();
        boolean open = workload != null && workload.getStatus().isOpen();
        Future<Requeue> ret;
        if (open && intentSeen) {
            // the running VM answered this intent already; a change to its run brings the record back here
            ret = Future.succeededFuture(Requeue.NONE);
        } else if (target == null || target.getNodeId() == null) {
            ret = failIntent(current, desired, "Project " + current.getProjectId() + " has no deployment target; deploy the project first");
        } else if (target.getArtifacts() == null || !desired.commitSha().equals(target.getArtifacts().commitSha())) {
            // the deployment of a later commit failed after the running VM had loaded it, so no intent follows
            ret = intentSeen && failed(target)
                    ? failIntent(current, desired, runEnded(workload) + " after the project's last deployment failed; "
                            + "push a fix or deploy the project again")
                    : Future.succeededFuture(Requeue.after(ARTIFACTS_WAIT));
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
        ReconcileState<DeploymentState> state = current.getState();
        boolean intentSeen = state.isIntentAnswered();
        boolean open = workload != null && workload.getStatus().isOpen();
        Future<Requeue> ret;
        if (open && startedAs(current, artifact)) {
            ret = running(current, desired, workload);
        } else if (open) {
            // the replacement starts only once the VM holding the old network policy has stopped; a
            // failed stop fails the pass, which the reconciler retries against the same workload
            ret = workloadOrchestrationService.stopWorkload(workload.getId())
                    .compose(v -> deploy(current, desired, target, artifact));
        } else if (intentSeen && current.getRestartAt() != null && current.getRestartAt().after(new Date())) {
            // the end of a run, a start the node refused included, calls this worker at once, so the
            // wait is honoured whatever brings the record back here; a new intent starts at once
            ret = Future.succeededFuture(Requeue.after(Duration.between(Instant.now(), current.getRestartAt().toInstant())));
        } else if (workload != null && workload.getStatus() == WorkloadStatus.FAILED) {
            ret = restartAfterBackoff(current, desired, workload, target, artifact);
        } else {
            ret = deploy(current, desired, target, artifact);
        }
        return ret;
    }

    // The running supervisor picks a new commit up through the reload sentinel the sync workload wrote. A VM
    // started again after it exited answers an intent already answered and may exit again, so its alert is
    // cleared only once the VM has stayed up
    private Future<Requeue> running(MicroserviceDeployment current, DeploymentState desired, Workload workload) {
        DeploymentState deployed = new DeploymentState(DeploymentStatusType.DEPLOYED, desired.commitSha());
        Duration settling = workload.getCreated() == null ? Duration.ZERO
                : STAYED_UP.minus(Duration.ofMillis(System.currentTimeMillis() - workload.getCreated().getTime()));
        Future<Requeue> ret;
        if (!current.getState().isIntentAnswered()) {
            // answered(...) clears the alert of an intent it answers for the first time
            ret = answered(current, desired, deployed, null);
        } else if (settling.isPositive()) {
            ret = answered(current, desired, deployed, null).map(Requeue.after(settling));
        } else {
            ret = clearFailing(current).compose(v -> answered(current, desired, deployed, null));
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

    private static boolean failed(ProjectDeployment project) {
        ReconcileState<DeploymentState> state = project.getState();
        return state.isIntentAnswered() && state.getObserved() != null && state.getObserved().phase() == DeploymentStatusType.FAILED;
    }

    // Whether the runner gave up on the code of the current intent. A VM kept from an earlier commit may
    // have been giving up on that one when the intent was written, and its end be reported only after
    private static boolean crashLooped(MicroserviceDeployment current, Workload workload) {
        long desiredAt = current.getState().getDesiredAt();
        return Integer.valueOf(CRASH_LOOP_EXIT_CODE).equals(workload.getExitCode())
                && (workload.getCreated().getTime() >= desiredAt
                    || workload.getUpdated().getTime() >= desiredAt + CRASH_LOOP_DURATION.toMillis());
    }

    // Each failure since the current intent doubles the wait before the next start, so a failing node
    // costs a VM every ten minutes at most; a new intent counts from zero and starts at once. A
    // microservice that ends every time it is started would do so again, unless what it depends on was
    // down, so it is tried once an hour. The wait is kept on the record, which outlives the failed run
    private Future<Requeue> restartAfterBackoff(MicroserviceDeployment current, DeploymentState desired, Workload workload,
                                                ProjectDeployment target, MicroserviceArtifact artifact) {
        return workloadRepository.countFailedFor(parentOf(current), current.getState().getDesiredAt())
                .compose(failures -> {
                    boolean crashLooped = crashLooped(current, workload);
                    Duration remaining = (crashLooped ? CRASH_LOOP_DELAY : restartDelay(failures)).minus(sinceEnded(workload));
                    String ended = crashLooped
                            ? "The microservice ends every time it is started, and its log says why; push a fix, or restart it once the cause is gone"
                            : runEnded(workload) + ", " + failures + " failure(s) since the last deployment";
                    // the alert is raised either way
                    Future<?> reported = crashLooped ? failIntent(current, desired, ended) : raiseFailing(current, ended);
                    return reported.compose(v -> {
                        Future<Requeue> ret;
                        if (remaining.isPositive()) {
                            Instant restartAt = Instant.now().plus(remaining);
                            ret = microserviceDeploymentRepository.recordRestartWait(current.getId(),
                                            ended + "; started again at " + restartAt,
                                            Date.from(restartAt))
                                    .map(Requeue.after(remaining));
                        } else {
                            ret = deploy(current, desired, target, artifact);
                        }
                        return ret;
                    });
                });
    }

    private static Duration restartDelay(long failures) {
        Duration ret;
        if (failures <= 0) {
            ret = Duration.ZERO;
        } else {
            Duration doubled = RESTART_DELAY.multipliedBy(1L << Math.min(failures - 1, 10));
            ret = doubled.compareTo(MAX_RESTART_DELAY) < 0 ? doubled : MAX_RESTART_DELAY;
        }
        return ret;
    }

    private static Duration sinceEnded(Workload workload) {
        return workload.getUpdated() == null ? RESTART_DELAY : Duration.ofMillis(System.currentTimeMillis() - workload.getUpdated().getTime());
    }

    private static String runEnded(Workload workload) {
        return workload != null && workload.getExitCode() != null
                ? "The VM exited with code " + workload.getExitCode()
                : "The VM is no longer running";
    }

    /**
     * Runs the microservice in a fresh VM on the project's node with its own machine identity, and
     * records the outcome: the VM and its module, and that the intent is answered, or why it could not
     * be. A VM the node refused to start is tried again after the same wait as one that failed,
     * doubling with each failure since the intent.
     */
    private Future<Requeue> deploy(MicroserviceDeployment current, DeploymentState desired, ProjectDeployment target, MicroserviceArtifact artifact) {
        boolean restarted = current.getState().isIntentAnswered();
        return projectRepository.findById(current.getProjectId(), current.getOrganizationId())
                .compose(project -> {
                    Future<Requeue> ret;
                    if (project == null) {
                        ret = Future.succeededFuture(Requeue.NONE);
                    } else {
                        ret = deployWorkload(project, current, target, artifact)
                                .compose(workload -> microserviceDeploymentRepository.recordWorkload(current.getId(), workload.getId(),
                                                                                                     entryPointOf(artifact), artifact.allowedHosts()))
                                // only a VM that could not be started fails the intent; an answer that cannot
                                // be written fails the pass, which is retried with the VM in place
                                .transform(started -> {
                                    Future<Requeue> answer;
                                    if (started.succeeded()) {
                                        answer = answered(current, desired, new DeploymentState(DeploymentStatusType.DEPLOYED, desired.commitSha()), null)
                                                // a VM started again is looked at once more when it has stayed up long enough to clear its alert
                                                .map(restarted ? Requeue.after(STAYED_UP) : Requeue.NONE);
                                    } else {
                                        log.error("Microservice {} of project {} could not be deployed", current.getName(), current.getProjectId(), started.cause());
                                        answer = markRefusal(current, started.cause())
                                                .compose(marked -> failIntent(current, desired, started.cause().getMessage()))
                                                .compose(answered -> waitBeforeNextStart(current, started.cause().getMessage()));
                                    }
                                    return answer;
                                });
                    }
                    return ret;
                });
    }

    // The deploy job reads the mark to tell a VM refused a place from one that would not start
    private Future<Void> markRefusal(MicroserviceDeployment current, Throwable cause) {
        return cause instanceof PlacementRefusedException
                ? microserviceDeploymentRepository.setCondition(current.getId(),
                                                                new StatusCondition(StatusConditionType.NO_ROOM, cause.getMessage(), new Date()),
                                                                "placement refused")
                                                  .mapEmpty()
                : clearRefusal(current);
    }

    private Future<Void> clearRefusal(MicroserviceDeployment current) {
        return StatusConditions.has(current.getState().getConditions(), StatusConditionType.NO_ROOM)
                ? microserviceDeploymentRepository.clearCondition(current.getId(), StatusConditionType.NO_ROOM, "placed").mapEmpty()
                : Future.succeededFuture();
    }

    // What the microservice's runs name as the record that made them
    private static WatchedParent parentOf(MicroserviceDeployment deployment) {
        return new WatchedParent(WatchedType.MICROSERVICE_DEPLOYMENT, deployment.getOrganizationId(), deployment.getId());
    }

    private Future<Requeue> waitBeforeNextStart(MicroserviceDeployment current, String failure) {
        return workloadRepository.countFailedFor(parentOf(current), current.getState().getDesiredAt())
                .compose(failures -> {
                    // the refused run may not be counted yet, and a refusal never starts again at once
                    Duration delay = failures > 1 ? restartDelay(failures) : RESTART_DELAY;
                    Instant restartAt = Instant.now().plus(delay);
                    return microserviceDeploymentRepository.recordRestartWait(current.getId(),
                                                                              failure + "; started again at " + restartAt,
                                                                              Date.from(restartAt))
                                                           .map(Requeue.after(delay));
                });
    }

    // The first start of a microservice leaves the room its node keeps for deployments. One that has run may
    // use that room, so a full node never keeps it from coming back
    private Future<Workload> deployWorkload(Project project, MicroserviceDeployment deployment, ProjectDeployment target, MicroserviceArtifact artifact) {
        PlacementRequest kept = deployment.getWorkloadId() == null ? ProjectWorkloadSizes.keptForDeployments() : new PlacementRequest();
        return projectDeployIdentityService.issueRuntimeCredentials(project, deployment)
                .compose(credentials -> workloadOrchestrationService.deployWorkloadKeepingRoom(
                        projectWorkloadFactory.runtime(project, target.getNodeId(), target.getHostDir(), deployment,
                                                       entryPointOf(artifact), artifact.allowedHosts(), credentials),
                        kept));
    }

    // The record answers the intent with what the microservice is, and why when it is not running as it should
    private Future<Requeue> answered(MicroserviceDeployment current, DeploymentState desired, DeploymentState observed, String failure) {
        ReconcileState<DeploymentState> state = current.getState();
        boolean firstAnswer = !state.isIntentAnswered();
        Future<Void> alerted;
        if (observed.phase() == DeploymentStatusType.FAILED) {
            alerted = raiseFailing(current, failure);
        } else if (firstAnswer) {
            alerted = clearFailing(current);
        } else {
            // a VM started again after it exited answers an intent already answered, and
            // may exit again; running(...) clears the alert once it has stayed up
            alerted = Future.succeededFuture();
        }
        // the alert is settled before the intent is reported answered: a pass that could not settle it
        // fails and is retried, where an answered intent is not looked at again
        return alerted
                .compose(v -> observed.phase() == DeploymentStatusType.DEPLOYED ? clearRefusal(current) : Future.succeededFuture())
                .compose(v -> microserviceDeploymentRepository.recordFailure(current.getId(), failure))
                .compose(v -> microserviceDeploymentRepository.reportObserved(current.getId(), observed, state.getGeneration(),
                                                                              "deploy of " + desired.commitSha()))
                .map(Requeue.NONE);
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

    private Future<Requeue> failIntent(MicroserviceDeployment current, DeploymentState desired, String message) {
        return answered(current, desired, new DeploymentState(DeploymentStatusType.FAILED, DeploymentState.commitOf(current.getState().getObserved())), message);
    }

    /**
     * Ends the microservice's VM when one runs, removes its machine identity, and deletes the record.
     * What is already gone is not a failure: a VM on a node the system cannot reach is cut off by
     * the removal of its machine at its next reconnect. A VM its node can neither stop nor destroy
     * fails the removal, which is retried.
     */
    private Future<Requeue> finalizeRemoval(MicroserviceDeployment current) {
        log.info("Removing microservice {} of project {}", current.getName(), current.getProjectId());
        return workloadOf(current)
                .compose(workload -> workload != null ? endRun(current, workload) : Future.succeededFuture())
                // the run of a node that did not answer is still open and keeps its record and logs
                .compose(v -> workloadRemovalService.deleteEndedMadeBy(parentOf(current)))
                .compose(v -> endBilling(current))
                .compose(v -> removeMachine(current))
                .compose(v -> clearFailing(current))
                .compose(v -> microserviceDeploymentRepository.deleteByIdSync(current.getId()))
                .map(Requeue.NONE);
    }

    private Future<Void> stopWorkloadOf(MicroserviceDeployment current) {
        return workloadOf(current)
                .compose(workload -> workload != null
                        ? workloadOrchestrationService.stopWorkload(workload.getId())
                        : Future.succeededFuture());
    }

    // A node refuses to stop a VM it has lost or one that will not shut down, and destroying either
    // removes whatever is left of it
    private Future<Void> endRun(MicroserviceDeployment current, Workload workload) {
        return workloadOrchestrationService.stopWorkload(workload.getId())
                .recover(error -> {
                    Future<Void> ret;
                    if (KinoticUtil.isServiceUnreachable(error)) {
                        ret = Future.failedFuture(error);
                    } else {
                        log.warn("Workload {} of microservice {} could not be stopped, destroying it",
                                 workload.getId(), current.getName(), error);
                        ret = workloadOrchestrationService.destroyWorkload(workload.getId());
                    }
                    return ret;
                })
                .recover(error -> {
                    Future<Void> ret;
                    if (KinoticUtil.isServiceUnreachable(error)) {
                        log.warn("The node of workload {} of microservice {} did not answer",
                                 workload.getId(), current.getName(), error);
                        ret = Future.succeededFuture();
                    } else {
                        ret = Future.failedFuture(error);
                    }
                    return ret;
                });
    }

    // A machine an org member already removed from the console deletes as nothing; any other failure fails
    // the reconcile, which is retried, so the machine's credentials never outlive the microservice unnoticed
    private Future<Void> removeMachine(MicroserviceDeployment deployment) {
        return deployment.getMachineIdentityId() == null
                ? Future.succeededFuture()
                : participantIdentityService.deleteById(deployment.getMachineIdentityId());
    }
}
