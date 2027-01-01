package org.kinotic.system.internal.api.services.deployment;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.annotations.KinoticConsumer;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.repositories.ServiceDirectoryEntryRepository;
import org.kinotic.domain.api.services.Reconciler;
import org.kinotic.domain.api.model.Requeue;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.kinotic.management.api.model.deployment.DeploymentState;
import org.kinotic.management.api.model.deployment.DeploymentStatusType;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.FutureUtil;
import org.kinotic.management.api.model.deployment.MicroserviceDeployment;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.deployment.ProjectPushEvent;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.deployment.UiDeployment;
import org.kinotic.grind.api.model.JobOwner;
import org.kinotic.management.api.repositories.MicroserviceDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectDependenciesRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.repositories.UiDeploymentRepository;
import org.kinotic.management.api.repositories.AlertRepository;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.management.api.services.WorkloadRemovalService;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.model.JobRunHandle;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.grind.api.services.JobService;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Deploys a project whenever a commit lands on its repository's default branch, and keeps it
 * deployed. Consumes the verified {@link ProjectPushEvent}s the management module publishes to
 * every node, so a push is recorded no matter which node received the webhook, as what the
 * project's {@link ProjectDeployment} should be: the commit, running. The reconcile master then
 * calls this worker, on one node, which starts each qualifying commit as a grind job created by
 * {@link ProjectDeployJobDefinitionFactory} and returns. The run is made by the record, so the master
 * calls the worker again when the run ends, and the worker reports the run's outcome on the record:
 * the commit running when the run completed, the failure when it failed, and a new run when the run
 * ended because its node left the cluster. A run that failed because a workload was refused a place
 * leaves the deployment marked {@link StatusConditionType#NO_ROOM}, one that failed because its node cut
 * a workload off leaves it marked {@link StatusConditionType#NODE_LOST}, and the worker starts a new run
 * of the same commit once a node takes its workloads and has room for them; any other failure waits for
 * the next push or a redeploy. A project whose run or microservice has waited for its node for some
 * minutes is deployed on another with room for all of it, where its microservices then start. The
 * project's own repository has no CI, this job is it, so a commit whose build fails never reaches the
 * runtime workloads.
 * <p>
 * Pushes arriving while a deployment runs collapse to the newest commit, which deploys next: the
 * record holds only the latest intent, and the worker starts its run once the outcome is reported.
 * Intermediate commits are skipped, and GitHub redeliveries of the same commit are harmless because
 * an intent already in place is not written twice.
 * <p>
 * A deployment whose removal was asked for, which a project's deletion asks, is finalized bottom-up:
 * the removal of its microservice and UI deployments is asked for and their workers carry it out,
 * then the sync, publish and SBOM workloads are stopped, the records and logs of the workloads it made
 * that have ended deleted with the project's service directory entries, the sync machine removed, and
 * the SBOM and the record deleted.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectDeployOrchestrator implements Reconciler<ProjectDeployment> {

    /** How long between looks at children whose removal is under way. */
    private static final Duration CHILDREN_WAIT = Duration.ofSeconds(5);

    /** How long a deployment that failed for want of a node waits before each look for one. */
    private static final Duration NODE_WAIT = Duration.ofSeconds(30);

    /**
     * How long a project waits for room on its own node, or for its node to take workloads, before it is
     * deployed on another: as long as a node may be silent before its projects are.
     */
    private static final Duration MOVE_AFTER = Duration.ofMinutes(3);

    /** What marks a deployment whose last run failed for want of a node, which is run again. */
    private static final List<StatusConditionType> RUN_AGAIN = List.of(StatusConditionType.NO_ROOM, StatusConditionType.NODE_LOST);

    private final JobService jobService;
    private final ProjectDeployJobDefinitionFactory jobDefinitionFactory;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final ProjectDependenciesRepository projectDependenciesRepository;
    private final AlertRepository alertRepository;
    private final ProjectRepository projectRepository;
    private final MicroserviceDeploymentRepository microserviceDeploymentRepository;
    private final UiDeploymentRepository uiDeploymentRepository;
    private final WorkloadRepository workloadRepository;
    private final WorkloadOrchestrationService workloadOrchestrationService;
    private final WorkloadRemovalService workloadRemovalService;
    private final ServiceDirectoryEntryRepository serviceDirectoryEntryRepository;
    private final ParticipantIdentityService participantIdentityService;
    private final JobRunRepository jobRunRepository;
    private final VmNodeRepository vmNodeRepository;
    private final Vertx vertx;

    /**
     * Records that the given commit of the project should be deployed. The deployment itself runs
     * once the reconcile master calls this worker for the record.
     *
     * @param organizationId the organization owning the project
     * @param projectId the project to deploy
     * @param commitSha the commit to bring the node's checkout to
     * @return a future that completes once the intent is recorded
     */
    public Future<Void> deployProject(String organizationId, String projectId, String commitSha) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        Validate.notBlank(projectId, "projectId cannot be blank");
        Validate.notBlank(commitSha, "commitSha cannot be blank");
        return projectRepository.findById(projectId, organizationId)
                .compose(project -> {
                    Future<Void> ret;
                    if (project == null) {
                        ret = Future.failedFuture(new IllegalArgumentException("Project not found: " + projectId));
                    } else {
                        ProjectDeployment upsert = new ProjectDeployment()
                                .setId(project.getId())
                                .setOrganizationId(project.getOrganizationId())
                                .setApplicationId(project.getApplicationId())
                                .setCreated(new Date())
                                .setUpdated(new Date());
                        ret = projectDeploymentRepository.updateDesired(projectId, organizationId,
                                                                        new DeploymentState(DeploymentStatusType.RUNNING, commitSha),
                                                                        upsert, "push of " + commitSha)
                                                         .mapEmpty();
                    }
                    return ret;
                });
    }

    @KinoticConsumer
    void onPush(ProjectPushEvent event) {
        deployProject(event.getOrganizationId(), event.getProjectId(), event.getCommitSha())
                .onFailure(error -> log.error("Could not record the push of {} to project {}",
                                              event.getCommitSha(), event.getProjectId(), error));
    }

    @Override
    public WatchedType type() {
        return WatchedType.PROJECT_DEPLOYMENT;
    }

    @Override
    public Future<Requeue> reconcile(ProjectDeployment current) {
        ReconcileState<DeploymentState> state = current.getState();
        DeploymentState desired = state.getDesired();
        DeploymentState observed = state.getObserved();
        Future<Requeue> ret;
        if (state.getDeletionRequested() != null) {
            ret = finalizeRemoval(current);
        } else if (desired == null || desired.commitSha() == null) {
            ret = Future.succeededFuture(Requeue.NONE);
        } else if (observed != null && observed.phase() == DeploymentStatusType.DEPLOYING) {
            ret = followRun(current).map(Requeue.NONE);
        } else if (state.isIntentAnswered()) {
            ret = findNodeFor(current);
        } else {
            ret = deploy(current).map(Requeue.NONE);
        }
        return ret;
    }

    /**
     * Deploys the commit again when that gives the project what it has no room for: on its own node once
     * that takes the run that failed for want of it, or on another once the run, or a microservice of the
     * commit, has waited {@link #MOVE_AFTER} and another node has room for the whole project. A run that
     * failed for any other reason waits for the next push or a redeploy, on whichever node.
     */
    private Future<Requeue> findNodeFor(ProjectDeployment current) {
        ReconcileState<DeploymentState> state = current.getState();
        Optional<StatusCondition> failed = RUN_AGAIN.stream()
                                                    .flatMap(type -> StatusConditions.find(state.getConditions(), type).stream())
                                                    .findFirst();
        Future<Requeue> ret;
        if (failed.isEmpty() && state.getObserved().phase() != DeploymentStatusType.RUNNING) {
            ret = Future.succeededFuture(Requeue.NONE);
        } else {
            ret = microserviceDeploymentRepository.findAllForProject(current.getId(), current.getOrganizationId())
                    .compose(microservices -> {
                        List<Instant> refused = microservices.stream()
                                                             .flatMap(row -> waitsForRoomSince(current, row).stream())
                                                             .toList();
                        return Stream.concat(failed.map(condition -> condition.since().toInstant()).stream(), refused.stream())
                                     .min(Comparator.naturalOrder())
                                     .map(since -> move(current, since, microservices.size(), refused.size())
                                             .compose(moved -> moved
                                                     ? Future.succeededFuture(Requeue.NONE)
                                                     : failed.map(condition -> deployOnceANodeTakesIt(current, condition, !refused.isEmpty()))
                                                             .orElseGet(() -> Future.succeededFuture(Requeue.after(NODE_WAIT)))))
                                     .orElseGet(() -> Future.succeededFuture(Requeue.NONE));
                    });
        }
        return ret;
    }

    // Deploys the project on another node when it has waited long enough for its own and only another has
    // room for it
    private Future<Boolean> move(ProjectDeployment current, Instant waitingSince, int microservices, int refused) {
        return current.getNodeId() == null || Duration.between(waitingSince, Instant.now()).compareTo(MOVE_AFTER) < 0
                ? Future.succeededFuture(false)
                : leavesNode(current, microservices, refused).compose(moves -> {
                    Future<Boolean> ret;
                    if (moves) {
                        log.info("Moving project {} off node {}, where it has waited since {}", current.getId(), current.getNodeId(), waitingSince);
                        // tied to no node, the run gives the project one as it does a new project
                        ret = deploy(current.setNodeId(null)).map(true);
                    } else {
                        ret = Future.succeededFuture(false);
                    }
                    return ret;
                });
    }

    // The project's own node needs room only for what waits, which is then started there at its worker's next
    // look; another needs it for all of the project
    private Future<Boolean> leavesNode(ProjectDeployment current, int microservices, int refused) {
        PlacementRequest waiting = refused == 0 ? ProjectWorkloadSizes.syncRoom() : ProjectWorkloadSizes.newProjectRoom(refused);
        return Future.all(vmNodeRepository.hasRoom(null, ProjectWorkloadSizes.newProjectRoom(microservices)),
                          vmNodeRepository.hasRoom(current.getNodeId(), waiting))
                     .compose(room -> room.<Boolean>resultAt(0) && !room.<Boolean>resultAt(1)
                             // the new run records workloads of its own, so those of the last one are stopped while they are known
                             ? workloadOrchestrationService.stopWorkloads(runWorkloads(current)).map(stopping -> !stopping)
                             : Future.succeededFuture(false));
    }

    private Future<Requeue> deployOnceANodeTakesIt(ProjectDeployment current, StatusCondition failed, boolean microserviceWaits) {
        Duration remaining = NODE_WAIT.minus(Duration.between(failed.since().toInstant(), Instant.now()));
        return remaining.isPositive()
                ? Future.succeededFuture(Requeue.after(remaining))
                : hasRoomFor(current, microserviceWaits).compose(room -> room
                        ? deploy(current).map(Requeue.NONE)
                        : Future.succeededFuture(Requeue.after(NODE_WAIT)));
    }

    // A microservice of this commit refused a place is started again by its own worker, and until it has one a
    // new run on the same node would build the commit only to be refused again
    private Future<Boolean> hasRoomFor(ProjectDeployment current, boolean microserviceWaits) {
        return vmNodeRepository.findUnlessLost(current.getNodeId())
                               .compose(node -> node == null
                                       // the run gives the project a node, which it is new to
                                       ? vmNodeRepository.hasRoom(null, ProjectWorkloadSizes.newProjectRoom(0))
                                       // a build its node was cut off from may still run there, and two never share the checkout
                                       : workloadOrchestrationService.stopWorkloads(runWorkloads(current))
                                               .compose(stopping -> stopping || microserviceWaits
                                               ? Future.succeededFuture(false)
                                               : vmNodeRepository.hasRoom(node.getId(), ProjectWorkloadSizes.syncRoom())));
    }

    // The foreground workloads of the deployment's last run
    private static List<String> runWorkloads(ProjectDeployment deployment) {
        return Stream.of(deployment.getSyncWorkloadId(), deployment.getUiPublishWorkloadId(), deployment.getSbomWorkloadId())
                     .filter(Objects::nonNull)
                     .toList();
    }

    // Since when the microservice has been refused a place for the commit the project is to run, counted from
    // its latest intent so a run that moved the project starts the wait over. One an earlier commit asked for
    // says nothing about this one, which may fix or drop it
    private static Optional<Instant> waitsForRoomSince(ProjectDeployment project, MicroserviceDeployment microservice) {
        ReconcileState<DeploymentState> state = microservice.getState();
        return StatusConditions.find(state.getConditions(), StatusConditionType.NO_ROOM)
                               .filter(refused -> state.getDeletionRequested() == null && state.getDesired() != null
                                       && project.getState().getDesired().commitSha().equals(state.getDesired().commitSha()))
                               .map(refused -> Instant.ofEpochMilli(Math.max(refused.since().getTime(), state.getDesiredAt())));
    }

    // A deployment that is DEPLOYING answers for its run: nothing while the run executes, its outcome
    // once it has ended. Reporting the outcome is a write to the record, which brings the master back
    // for an intent that arrived meanwhile.
    private Future<Void> followRun(ProjectDeployment current) {
        String projectId = current.getId();
        String jobRunId = current.getLastJobRunId();
        return jobRunRepository.findRun(jobRunId).compose(run -> {
            Future<Void> ret;
            if (run == null || abandoned(run)) {
                // the run was never recorded or ended with its node, so the commit asked for is deployed by a new one
                log.warn("Deployment run {} of project {} is gone, deploying again", jobRunId, projectId);
                ret = deploy(current);
            } else if (run.getStatus() == ExecutionStatus.RUNNING) {
                ret = Future.succeededFuture();
            } else if (run.getStatus() == ExecutionStatus.COMPLETED) {
                ret = recordDeployed(current);
            } else {
                String failure = run.getStatus() == ExecutionStatus.CANCELLED ? "The deployment was cancelled" : run.getError();
                log.error("Deployment run {} of project {} failed: {}", jobRunId, projectId, failure);
                if (StatusConditions.has(current.getState().getConditions(), StatusConditionType.NO_ROOM)) {
                    failure += "; the commit is deployed again once its node has room, or another does";
                } else if (StatusConditions.has(current.getState().getConditions(), StatusConditionType.NODE_LOST)) {
                    failure += "; the commit is deployed again once its node takes workloads, or another does";
                }
                // the run's failure is the record's, not the worker's, which starts another only for want of a node
                ret = recordOutcome(current,
                                    new DeploymentState(DeploymentStatusType.FAILED, DeploymentState.commitOf(current.getState().getObserved())),
                                    failure);
            }
            return ret;
        });
    }

    // A run completes only after it resolved the artifacts of the commit it deployed. It may have
    // written them since the worker's copy of the record was read, so the commit is read from the
    // record as it stands.
    private Future<Void> recordDeployed(ProjectDeployment current) {
        String projectId = current.getId();
        return projectDeploymentRepository.find(projectId, current.getOrganizationId()).compose(deployed -> {
            Future<Void> ret;
            if (deployed == null) {
                // removed since the worker was called, so there is no record to report on
                ret = Future.succeededFuture();
            } else {
                String commitSha = deployed.getArtifacts().commitSha();
                log.debug("Deployed project {} at commit {}", projectId, commitSha);
                ret = recordOutcome(current, new DeploymentState(DeploymentStatusType.RUNNING, commitSha), null);
            }
            return ret;
        });
    }

    private static boolean abandoned(JobRun run) {
        return StatusConditions.has(run.getState().getConditions(), StatusConditionType.SERVER_NODE_LEFT);
    }

    // Starts a run deploying the commit the record asks for, and completes once the run is recorded
    private Future<Void> deploy(ProjectDeployment existing) {
        return projectRepository.findById(existing.getId(), existing.getOrganizationId())
                                .compose(project -> project == null
                                        ? Future.succeededFuture()
                                        : startRun(project, existing));
    }

    private Future<Void> startRun(Project project, ProjectDeployment existing) {
        String projectId = project.getId();
        String commitSha = existing.getState().getDesired().commitSha();
        long generation = existing.getState().getGeneration();
        JobDefinition definition = jobDefinitionFactory.createJobDefinition(project, existing, commitSha);
        JobRunHandle handle = jobService.run(definition,
                                             JobOwner.ofApplication(project.getOrganizationId(),
                                                                    project.getApplicationId(),
                                                                    projectId),
                                             new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, project.getOrganizationId(), projectId));
        String jobRunId = handle.getJobRunId();
        log.debug("Deploying project {} at commit {} in job run {}", projectId, commitSha, jobRunId);
        // The job starts when its events are subscribed, so the DEPLOYING record is in place before
        // any task runs. The run is recorded before its first event, so the worker's next call for
        // this record, which waits for this one to return, finds the run.
        // A failure to record leaves the run unstarted, and the worker's next call deploys again.
        return recordDeploying(existing, jobRunId, generation)
                // before the run starts, which may be refused a place or cut off in turn
                .compose(v -> FutureUtil.forEachSequentially(RUN_AGAIN, type -> projectDeploymentRepository.clearCondition(
                        projectId, project.getOrganizationId(), type, "deploy job " + jobRunId)))
                .compose(v -> Future.fromCompletionStage(handle.getEvents().next().toFuture(), vertx.getOrCreateContext()))
                .compose(v -> recordFirstDeployed(project, existing, commitSha));
    }

    // The starter template is deployed like any commit, but is not yet something the organization built
    private Future<Void> recordFirstDeployed(Project project, ProjectDeployment existing, String commitSha) {
        return existing.getFirstDeployed() != null || project.isStarterCommit(commitSha)
                ? Future.succeededFuture()
                : projectDeploymentRepository.recordFirstDeployed(project.getId(), project.getOrganizationId(), new Date())
                                             // the date is only reported on, and the project's next deployment records it instead
                                             .recover(err -> {
                                                 log.warn("Could not record the first deployment of project {}", project.getId(), err);
                                                 return Future.succeededFuture();
                                             });
    }

    /**
     * Asks for the removal of every microservice and UI deployment of the project and waits for their
     * workers to finish, then stops the sync, publish and SBOM workloads and waits for their nodes to
     * stop them, unless a node is not answering, then deletes the records and logs of
     * the workloads the deployment made that have ended, the project's service directory entries, removes
     * the sync machine and deletes the SBOM, its vulnerability alerts and the record. What is already gone
     * is not a failure.
     */
    private Future<Requeue> finalizeRemoval(ProjectDeployment current) {
        String projectId = current.getId();
        String source = "removal of project " + projectId;
        return Future.all(microserviceDeploymentRepository.findAllForProject(projectId, current.getOrganizationId()),
                          uiDeploymentRepository.findAllForProject(projectId, current.getOrganizationId()))
                .compose(found -> {
                    List<MicroserviceDeployment> microservices = found.resultAt(0);
                    List<UiDeployment> uis = found.resultAt(1);
                    Future<Requeue> ret;
                    if (microservices.isEmpty() && uis.isEmpty()) {
                        log.info("Removing the deployment of project {}: its children are gone", projectId);
                        // a stop the node has yet to carry out holds the removal, so every record and log goes with it
                        ret = workloadOrchestrationService.stopWorkloads(runWorkloads(current))
                                .compose(stopping -> stopping
                                        ? Future.succeededFuture(Requeue.after(CHILDREN_WAIT))
                                        : deleteRemains(current));
                    } else {
                        // asked once each; a child whose removal was already asked for keeps its request
                        ret = FutureUtil.forEachSequentially(microservices, microservice -> microserviceDeploymentRepository.requestDeletion(microservice.getId(), source))
                                .compose(v -> FutureUtil.forEachSequentially(uis, ui -> uiDeploymentRepository.requestDeletion(ui.getId(), source)))
                                .map(Requeue.after(CHILDREN_WAIT));
                    }
                    return ret;
                });
    }

    // What the deployment leaves once its children and workloads are gone
    private Future<Requeue> deleteRemains(ProjectDeployment current) {
        String projectId = current.getId();
        return workloadRemovalService.deleteEndedMadeBy(new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, current.getOrganizationId(), projectId))
                // a microservice registers its services for as long as it runs, so they go once its VM has
                .compose(v -> serviceDirectoryEntryRepository.deleteAllForProject(projectId, current.getOrganizationId()))
                .compose(v -> removeMachine(current.getSyncMachineIdentityId()))
                // gone from search before the alerts, so an advisory scan running alongside raises none again
                .compose(v -> projectDependenciesRepository.deleteByIdSync(projectId, current.getOrganizationId()))
                .compose(v -> alertRepository.deleteAllForProject(projectId, current.getOrganizationId()))
                .compose(v -> projectDeploymentRepository.deleteByIdSync(projectId, current.getOrganizationId()))
                .map(Requeue.NONE);
    }

    // A machine an org member already removed from the console deletes as nothing; any other failure fails
    // the reconcile, which is retried, so the machine's credentials never outlive the project unnoticed
    private Future<Void> removeMachine(String machineIdentityId) {
        return machineIdentityId == null
                ? Future.succeededFuture()
                : participantIdentityService.deleteById(machineIdentityId);
    }

    // The run reports that it is deploying, which generation of intent it answers, and the commit
    // that stays live meanwhile
    private Future<Void> recordDeploying(ProjectDeployment deployment, String jobRunId, long generation) {
        String projectId = deployment.getId();
        String organizationId = deployment.getOrganizationId();
        return projectDeploymentRepository.recordJobRun(projectId, organizationId, jobRunId)
                .compose(v -> projectDeploymentRepository.reportObserved(projectId, organizationId,
                                                                        new DeploymentState(DeploymentStatusType.DEPLOYING, DeploymentState.commitOf(deployment.getState().getObserved())),
                                                                        generation, "deploy job " + jobRunId));
    }

    // The run's own tasks write the record's entity fields as they go, so the outcome is written field
    // by field rather than from the copy the worker was called with. It answers the generation of
    // intent the run was started for, which the DEPLOYING report recorded as seen.
    private Future<Void> recordOutcome(ProjectDeployment deployment, DeploymentState observed, String failure) {
        String projectId = deployment.getId();
        String organizationId = deployment.getOrganizationId();
        return projectDeploymentRepository.recordFailure(projectId, organizationId, failure)
                  .compose(v -> projectDeploymentRepository.reportObserved(projectId, organizationId, observed,
                                                                           deployment.getState().getObservedGeneration(),
                                                                           "deploy job " + deployment.getLastJobRunId()));
    }

}
