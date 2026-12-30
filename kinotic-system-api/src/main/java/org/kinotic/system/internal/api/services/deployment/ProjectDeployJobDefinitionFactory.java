package org.kinotic.system.internal.api.services.deployment;

import io.vertx.core.Future;
import java.util.function.Supplier;
import org.kinotic.domain.api.model.Reconcilable;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.management.api.model.deployment.DeploymentState;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.model.WatchedParent;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.management.api.model.deployment.DeploymentStatusType;

import org.kinotic.management.api.model.deployment.MicroserviceArtifact;
import org.kinotic.management.api.model.deployment.MicroserviceDeployment;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.TaskViews;
import org.kinotic.management.api.model.deployment.ProjectArtifacts;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.deployment.SbomGeneration;
import org.kinotic.management.api.model.deployment.UiDeployment;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadFailureType;
import org.kinotic.management.api.model.workload.WorkloadLog;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.model.workload.WorkloadType;
import org.kinotic.management.api.repositories.MicroserviceDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.repositories.UiDeploymentRepository;
import org.kinotic.management.api.services.ProjectRepoTokenProvider;
import org.kinotic.system.api.config.KinoticSystemApiProperties;
import org.kinotic.system.api.exceptions.PlacementRefusedException;
import org.kinotic.system.api.exceptions.WorkloadInterruptedException;
import org.kinotic.domain.api.exceptions.BetaLimitException;
import org.kinotic.domain.api.utils.FutureUtil;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.grind.api.model.JobDefinition;
import org.kinotic.grind.api.model.Store;
import org.kinotic.grind.api.model.Tasks;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.kinotic.system.internal.api.services.workload.PlacementAlertRecorder;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.management.api.model.deployment.DeployTarget;
import org.kinotic.system.api.model.deployment.MicroserviceDeployments;
import org.kinotic.system.api.model.deployment.ProjectDeployResultNames;
import org.kinotic.system.api.model.deployment.UiDeployments;
import org.kinotic.system.internal.api.services.workload.WorkloadSecretIssuer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Creates the grind {@link JobDefinition} that deploys one commit of a project: resolve
 * the target node and checkout directory, bring the checkout to the commit with a
 * foreground sync workload, bind the artifacts that workload found into the run, ask for one
 * long-lived runtime workload per microservice of the commit and wait for the microservices'
 * workers to answer, upload its UIs and ask for their sites to serve them, and keep the
 * project's SBOM current with a foreground SBOM workload. The resolved {@link DeployTarget} and
 * the artifacts are stored in the job scope under their {@link ProjectDeployResultNames} for the
 * later tasks. Each step shows its icon, and the steps that run a workload show its log from their
 * start; the target is also recorded on the project's deployment as soon as it is resolved.
 * <p>
 * It also issues the secrets of each start of a sync or SBOM workload: a token for the project's
 * repository, for a sync, and the credentials of the project's sync machine, rotated by every start.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectDeployJobDefinitionFactory implements WorkloadSecretIssuer {

    /** The start of the name of every project deploy job, which ends with the project's id. */
    public static final String JOB_NAME_PREFIX = "project-deploy-";

    /** Longer than placing and booting every microservice's VM, or a first look at every site, takes. */
    private static final Duration CONVERGENCE_TIMEOUT = Duration.ofMinutes(10);
    private static final Duration CONVERGENCE_POLL_INTERVAL = Duration.ofSeconds(2);

    private final Vertx vertx;
    private final VmNodeOrchestrationService vmNodeOrchestrationService;
    private final VmNodeRepository vmNodeRepository;
    private final WorkloadOrchestrationService workloadOrchestrationService;
    private final ProjectRepoTokenProvider projectRepoTokenProvider;
    private final ProjectRepository projectRepository;
    private final ProjectDeploymentRepository projectDeploymentRepository;
    private final MicroserviceDeploymentRepository microserviceDeploymentRepository;
    private final UiDeploymentRepository uiDeploymentRepository;
    private final UiSitePublisher uiSitePublisher;
    private final ProjectDeployIdentityService projectDeployIdentityService;
    private final ProjectWorkloadFactory projectWorkloadFactory;
    private final KinoticSystemApiProperties properties;
    private final KinoticManagementApiProperties managementApiProperties;
    private final PlacementAlertRecorder placementAlertRecorder;

    @Override
    public Set<WorkloadType> issuedTypes() {
        return Set.of(WorkloadType.PROJECT_SYNC, WorkloadType.PROJECT_SBOM);
    }

    @Override
    public Future<Map<String, String>> issueSecrets(Workload workload) {
        WatchedParent deployment = workload.getState().getParent();
        return projectRepository.findById(deployment.id(), deployment.scope())
                .compose(project -> {
                    Future<Map<String, String>> ret;
                    if (project == null) {
                        ret = Future.failedFuture(new IllegalStateException("Project " + deployment.id() + " no longer exists"));
                    } else if (workload.getType() == WorkloadType.PROJECT_SYNC) {
                        ret = projectRepoTokenProvider.issueRepoToken(project.getOrganizationId(), project.getId())
                                .compose(token -> projectDeployIdentityService.issueSyncCredentials(project)
                                        .map(credentials -> projectWorkloadFactory.syncSecrets(token, credentials)));
                    } else {
                        // the sync workload has exited, so the SBOM workload takes over its machine's credentials
                        ret = projectDeployIdentityService.issueSyncCredentials(project)
                                                          .map(projectWorkloadFactory::connectionSecrets);
                    }
                    return ret;
                });
    }

    /**
     * Creates the job definition deploying the given commit of the project.
     * The definition is one run's worth of tasks - create a fresh one for each run.
     *
     * @param project the project to deploy
     * @param existing the project's current {@link ProjectDeployment}, or {@code null} when
     *                 it has never been deployed
     * @param commitSha the commit to bring the node's checkout to
     * @return the assembled definition
     */
    public JobDefinition createJobDefinition(Project project, ProjectDeployment existing, String commitSha) {
        String projectId = project.getId();
        return JobDefinition.create("Deploy project " + projectId + " at commit " + commitSha)
                .name(JOB_NAME_PREFIX + projectId)
                .version("1.0.0")
                // Store.state: the target is a decision later effects are bound to - the sync
                // checkout lives on this node, the run's workloads are deployed under its ids - so a
                // resume must replay the recorded choice from the run's own records, never
                // re-derive it and risk landing on a different node
                .task(Tasks.fromCallable("Resolve deployment target",
                                         () -> markingRetry(project, resolveTarget(project, existing))
                                                 .compose(target -> recordTarget(project, existing, target))
                                                 .toCompletionStage().toCompletableFuture())
                           .icon("crosshair")
                           .store(Store.state(ProjectDeployResultNames.DEPLOY_TARGET)))
                .task(Tasks.fromCallable("Sync project source", new Callable<CompletableFuture<String>>() {

                    @Autowired
                    private DeployTarget target;

                    @Override
                    public CompletableFuture<String> call() {
                        return markingRetry(project, syncSource(project, target, commitSha)).toCompletionStage().toCompletableFuture();
                    }
                })
                           .icon("folder-git-2")
                           .startView(DeployTarget.class, target -> TaskViews.WORKLOAD_LOG.of(new WorkloadLog(target.syncWorkloadId()))))
                // Store.state: what the sync workload found in the commit, injected by every later
                // task, so a resume replays it alongside the skipped sync
                .task(Tasks.fromCallable("Resolve artifacts",
                                         () -> resolveArtifacts(project, commitSha)
                                                 .compose(artifacts -> requireRoomForMicroservices(project, artifacts))
                                                 .toCompletionStage().toCompletableFuture())
                           .icon("package")
                           .store(Store.state(ProjectDeployResultNames.ARTIFACTS))
                           .resultView(TaskViews.PROJECT_ARTIFACTS::of))
                .task(Tasks.fromCallable("Ensure runtime workloads", new Callable<CompletableFuture<MicroserviceDeployments>>() {

                    @Autowired
                    private ProjectArtifacts artifacts;

                    @Override
                    public CompletableFuture<MicroserviceDeployments> call() {
                        return markingRetry(project, ensureRuntimeWorkloads(project, artifacts, commitSha))
                                .toCompletionStage().toCompletableFuture();
                    }
                })
                           .icon("server"))
                .task(Tasks.fromCallable("Publish UIs", new Callable<CompletableFuture<UiDeployments>>() {

                    @Autowired
                    private DeployTarget target;

                    @Autowired
                    private ProjectArtifacts artifacts;

                    @Override
                    public CompletableFuture<UiDeployments> call() {
                        return markingRetry(project, publishUis(project, target, artifacts, commitSha)).toCompletionStage().toCompletableFuture();
                    }
                })
                           .icon("globe")
                           .startView(DeployTarget.class, target -> TaskViews.WORKLOAD_LOG.of(new WorkloadLog(target.uiPublishWorkloadId()))))
                .task(Tasks.fromCallable("Generate SBOM", new Callable<CompletableFuture<Boolean>>() {

                    @Autowired
                    private DeployTarget target;

                    @Autowired
                    private ProjectArtifacts artifacts;

                    @Override
                    public CompletableFuture<Boolean> call() {
                        return markingRetry(project, generateSbom(project, target, artifacts)).toCompletionStage().toCompletableFuture();
                    }
                })
                           .icon("list-tree")
                           .startView(DeployTarget.class, target -> TaskViews.SBOM_GENERATION.of(
                                   new SbomGeneration(target.sbomWorkloadId(), null)))
                           .resultView(DeployTarget.class, (Boolean generated, DeployTarget target) -> TaskViews.SBOM_GENERATION.of(
                                   new SbomGeneration(target.sbomWorkloadId(), generated))));
    }

    /**
     * The step's outcome unchanged, with the project's deployment marked when it failed for a reason that
     * is not the commit's: {@link StatusConditionType#NO_ROOM} when a workload was refused a place, and
     * {@link StatusConditionType#NODE_LOST} when one was cut off by its node. The run fails, and the
     * deployment's worker deploys the commit again once a node takes its workloads.
     */
    private <T> Future<T> markingRetry(Project project, Future<T> step) {
        return step.recover(error -> {
            Future<T> ret;
            if (error instanceof PlacementRefusedException) {
                ret = marked(project, StatusConditionType.NO_ROOM, "placement refused", error);
            } else if (error instanceof WorkloadInterruptedException) {
                ret = marked(project, StatusConditionType.NODE_LOST, "workload cut off by its node", error);
            } else {
                ret = Future.failedFuture(error);
            }
            return ret;
        });
    }

    private <T> Future<T> marked(Project project, StatusConditionType type, String source, Throwable error) {
        return projectDeploymentRepository.setCondition(project.getId(), project.getOrganizationId(),
                                                        new StatusCondition(type, error.getMessage(), new Date()), source)
                                          .onFailure(unmarked -> log.error("Could not mark the deployment of project {} to be deployed again",
                                                                           project.getId(), unmarked))
                                          .transform(_ -> Future.failedFuture(error));
    }

    /**
     * Reuses the node and checkout directory of an existing deployment. A first deployment, or one whose
     * node is lost or was removed, picks a node with the capacity the project needs and derives the checkout
     * directory from the node's advertised workload data directory. Either way the run's workloads get
     * fresh ids.
     */
    private Future<DeployTarget> resolveTarget(Project project, ProjectDeployment existing) {
        return vmNodeRepository.findUnlessLost(existing != null ? existing.getNodeId() : null)
                .compose(node -> node != null
                        ? Future.succeededFuture(targetOn(node.getId(), existing.getHostDir()))
                        : pickTarget(project));
    }

    private static DeployTarget targetOn(String nodeId, String hostDir) {
        return new DeployTarget(nodeId, hostDir, UUID.randomUUID().toString(), UUID.randomUUID().toString(), UUID.randomUUID().toString());
    }

    private Future<DeployTarget> pickTarget(Project project) {
        String projectId = project.getId();
        PlacementRequest needed = ProjectWorkloadSizes.newProjectRoom();
        log.debug("Resolving deploy target for project {}: asking for a node with {} cpus, {}MB memory, {}MB disk",
                 projectId, needed.getCpus(), needed.getMemoryMb(), needed.getDiskMb());

        return vmNodeOrchestrationService.findAvailableNode(needed.getCpus(), needed.getMemoryMb(), needed.getDiskMb())
                .onFailure(error -> log.error("Placement query failed for project {}", projectId, error))
                .compose(node -> {
                    log.info("Placement query for project {} returned {}", projectId,
                             node != null ? node.getId() + " (workloadDataDir=" + node.getWorkloadDataDir() + ")" : "no node");

                    Future<DeployTarget> resolved;

                    if (node == null) {
                        PlacementRefusedException refused = new PlacementRefusedException(
                                "No available node has room for project " + projectId + " beside the room it keeps for deployments");
                        resolved = placementAlertRecorder.refused(null, needed, refused.getMessage())
                                                         .onFailure(error -> log.warn("Could not raise the placement alert for project {}",
                                                                                      projectId, error))
                                                         .transform(_ -> Future.failedFuture(refused));
                    } else if (node.getWorkloadDataDir() == null) {
                        resolved = Future.failedFuture(new IllegalStateException(
                                "Node " + node.getId() + " does not advertise a workload data directory"));
                    } else {
                        resolved = Future.succeededFuture(
                                // a project id is unique only within its organization, so the checkout
                                // directory is qualified by it: projects of two organizations never share one
                                targetOn(node.getId(),
                                         node.getWorkloadDataDir() + "/projects/" + project.getOrganizationId() + "/" + projectId));
                    }

                    return resolved;
                });
    }

    // The microservice workers read the target from the project's deployment, and this run's
    // "Ensure runtime workloads" waits on them, so the target is written before any workload runs. The
    // checkout of a project given another node is empty until the sync, and the artifacts of the last one
    // would have a microservice's worker start a VM from it
    private Future<DeployTarget> recordTarget(Project project, ProjectDeployment existing, DeployTarget target) {
        boolean moved = existing != null && existing.getNodeId() != null && !existing.getNodeId().equals(target.nodeId());
        Future<Void> cleared = moved
                ? projectDeploymentRepository.clearArtifacts(project.getId(), project.getOrganizationId())
                : Future.succeededFuture();
        return cleared.compose(v -> projectDeploymentRepository.recordTarget(project.getId(), project.getOrganizationId(), target))
                      .map(target);
    }

    /**
     * Runs the checkout-and-sync workload in the foreground on the target node; a failed run
     * fails the job.
     */
    private Future<String> syncSource(Project project, DeployTarget target, String commitSha) {
        // the token itself is issued again for the start, so only the clone URL it names is kept here
        return projectRepoTokenProvider.issueRepoToken(project.getOrganizationId(), project.getId())
                .map(token -> projectWorkloadFactory.sync(project, target, token.getCloneUrl(), commitSha))
                .compose(workloadOrchestrationService::deployWorkload)
                .compose(finished -> requireSucceeded(finished, "Sync"));
    }

    /**
     * Passes a foreground workload's run only when it exited cleanly, and otherwise fails naming the
     * workload and how it ended, followed by the reason the workload reported for itself, or else the
     * failure its node recorded, when there is one. The node has removed the VM either way; the
     * workload's record and logs stay as the run's outcome. A run its node lost fails as interrupted,
     * since it says nothing of the commit.
     */
    private Future<String> requireSucceeded(Workload finished, String role) {
        Future<String> ret;
        if (finished.getStatus() == WorkloadStatus.STOPPED && Integer.valueOf(0).equals(finished.getExitCode())) {
            ret = Future.succeededFuture(finished.getId());
        } else {
            String ended = role + " workload " + finished.getId() + " ended " + finished.getStatus()
                    + " with exit code " + finished.getExitCode();
            String reason = finished.getFailureReason();
            if (reason == null && finished.getFailure() != null) {
                reason = finished.getFailure().describe();
            }
            String message = reason != null ? ended + ": " + reason : ended;
            ret = Future.failedFuture(finished.getFailure() != null && finished.getFailure().type() == WorkloadFailureType.NODE_LOST
                                              ? new WorkloadInterruptedException(message)
                                              : new IllegalStateException(message));
        }
        return ret;
    }

    /**
     * Binds the artifacts the sync workload reported for the commit into the run. The
     * workload reports them through {@code ProjectArtifactService.recordArtifacts} before it
     * writes the sentinel, so a record naming another commit means the report never arrived,
     * and the run fails rather than deploy against what an earlier commit contained.
     */
    private Future<ProjectArtifacts> resolveArtifacts(Project project, String commitSha) {
        return projectDeploymentRepository.findById(project.getId(), project.getOrganizationId())
                .map(deployment -> {
                    if (deployment == null || deployment.getArtifacts() == null || !commitSha.equals(deployment.getArtifacts().commitSha())) {
                        throw new IllegalStateException("The sync workload of project " + project.getId()
                                + " did not report the artifacts of commit " + commitSha);
                    }
                    return deployment.getArtifacts();
                });
    }

    /**
     * Passes the artifacts on when the application stays within the beta limit on microservices
     * with them deployed: the commit's microservices together with the running microservices of the
     * application's other projects, which leaves out ones asked to be removed. Fails the run, before
     * any new runtime workload is asked for or UI published, when it does not.
     */
    private Future<ProjectArtifacts> requireRoomForMicroservices(Project project, ProjectArtifacts artifacts) {
        Integer max = managementApiProperties.getManagementApi().getBetaLimits().getMaxMicroservicesPerApplication();
        Future<ProjectArtifacts> ret;
        if (max == null || artifacts.microservices().isEmpty()) {
            ret = Future.succeededFuture(artifacts);
        } else {
            ret = microserviceDeploymentRepository.findAllForApplication(project.getApplicationId(), project.getOrganizationId())
                    .compose(deployments -> {
                        // this project's microservices are the commit's, since the ones it drops are removed
                        Set<String> running = new HashSet<>();
                        deployments.stream()
                                   .filter(deployment -> !project.getId().equals(deployment.getProjectId()))
                                   .filter(deployment -> deployment.getState().getDeletionRequested() == null)
                                   .forEach(deployment -> running.add(deployment.getId()));
                        artifacts.microservices().forEach(artifact -> running.add(deploymentId(project, artifact)));
                        int total = running.size();
                        return total > max
                                ? Future.failedFuture(new BetaLimitException(
                                        "The application " + project.getApplicationId() + " can have at most " + max
                                                + " microservices, and deploying this commit would give it " + total + "."
                                                + " Put new services into the application's existing microservice instead of"
                                                + " adding another package under packages/microservices."))
                                : Future.succeededFuture(artifacts);
                    });
        }
        return ret;
    }

    /**
     * Removes every microservice the commit no longer contains and writes what every microservice of
     * the deployed commit should be, running the commit with one VM and one machine identity each,
     * then waits for the removals and for the microservices' workers to answer: a running VM is kept
     * and picks the new commit up through the reload sentinel the sync workload wrote, one whose run
     * ended or whose entry module moved gets a new VM, and a microservice without a deployment gets
     * one. A microservice that does not come up is recorded with why and the others still deploy;
     * the task then fails naming the failed ones, or the ones that were not removed or whose worker
     * gave no answer in time.
     */
    private Future<MicroserviceDeployments> ensureRuntimeWorkloads(Project project, ProjectArtifacts artifacts, String commitSha) {
        String source = "deploy of " + commitSha;
        Supplier<Future<List<MicroserviceDeployment>>> listing = () -> microserviceDeploymentRepository.findAllForProject(project.getId(), project.getOrganizationId());
        Function<MicroserviceArtifact, Future<Void>> ensure = artifact -> microserviceDeploymentRepository.updateDesired(
                        deploymentId(project, artifact), new DeploymentState(DeploymentStatusType.DEPLOYED, commitSha), newDeployment(project, artifact), source)
                // an earlier run of the same commit left the intent in place, so one that is not up answers it
                // anew, and one that failed or waits to be started again is started now
                .compose(row -> row.getState().isIntentAnswered() && row.getState().getObserved().phase() != DeploymentStatusType.DEPLOYED
                        ? microserviceDeploymentRepository.renewDesired(row.getId(), source)
                        : Future.succeededFuture());
        Set<String> contained = artifacts.microservices().stream().map(MicroserviceArtifact::name).collect(Collectors.toSet());
        return listing.get()
                .compose(existing -> {
                    Set<String> leaving = existing.stream()
                                                  .filter(deployment -> deployment.getState().getDeletionRequested() != null)
                                                  .map(MicroserviceDeployment::getName)
                                                  .collect(Collectors.toSet());
                    List<MicroserviceDeployment> dropped = existing.stream()
                                                                   .filter(deployment -> !contained.contains(deployment.getName()))
                                                                   .filter(deployment -> !leaving.contains(deployment.getName()))
                                                                   .toList();
                    // an intent written to a record being removed would go with it, so a microservice the
                    // commit brings back while its removal runs is asked for once the removal has finished
                    Map<Boolean, List<MicroserviceArtifact>> byLeaving = artifacts.microservices().stream()
                                                                                  .collect(Collectors.partitioningBy(artifact -> leaving.contains(artifact.name())));
                    return FutureUtil.forEachSequentially(dropped, deployment -> microserviceDeploymentRepository.requestDeletion(deployment.getId(), source))
                            .compose(v -> FutureUtil.forEachSequentially(byLeaving.get(false), ensure))
                            .compose(v -> awaitAll("Microservices of project " + project.getId() + " were not removed", listing,
                                                   deployment -> deployment.getState().getDeletionRequested() == null,
                                                   MicroserviceDeployment::getName))
                            .compose(v -> FutureUtil.forEachSequentially(byLeaving.get(true), ensure));
                })
                .compose(v -> awaitAll("Microservices of project " + project.getId() + " were not answered", listing,
                                       deployment -> deployment.getState().isIntentAnswered(), MicroserviceDeployment::getName))
                .compose(rows -> requireNoneFailed(project, rows))
                .map(MicroserviceDeployments::new);
    }

    // A project id is unique only within its organization, and the microservice deployment index is not
    // organization-scoped, so the organization is part of the id
    private static String deploymentId(Project project, MicroserviceArtifact artifact) {
        return project.getOrganizationId() + "--" + project.getId() + ":" + artifact.name();
    }

    // The record a microservice's first intent creates, belonging to the project's deployment
    private static MicroserviceDeployment newDeployment(Project project, MicroserviceArtifact artifact) {
        MicroserviceDeployment deployment = new MicroserviceDeployment()
                .setId(deploymentId(project, artifact))
                .setOrganizationId(project.getOrganizationId())
                .setApplicationId(project.getApplicationId())
                .setProjectId(project.getId())
                .setName(artifact.name())
                .setCreated(new Date())
                .setUpdated(new Date());
        deployment.getState().setParent(new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, project.getOrganizationId(), project.getId()));
        return deployment;
    }

    /**
     * The listed deployments once every one is settled, listed again every few seconds until then;
     * fails with {@code failure}, naming the ones that are not, when they take longer than
     * {@link #CONVERGENCE_TIMEOUT}.
     */
    private <R extends Reconcilable<?>> Future<List<R>> awaitAll(String failure, Supplier<Future<List<R>>> listing, Predicate<R> settled,
                                                                Function<R, String> nameOf) {
        return awaitAll(failure, listing, settled, nameOf, System.currentTimeMillis() + CONVERGENCE_TIMEOUT.toMillis());
    }

    private <R extends Reconcilable<?>> Future<List<R>> awaitAll(String failure, Supplier<Future<List<R>>> listing, Predicate<R> settled,
                                                                Function<R, String> nameOf, long deadline) {
        return listing.get()
                .compose(rows -> {
                    List<String> unsettled = rows.stream()
                                                 .filter(settled.negate())
                                                 .map(nameOf)
                                                 .toList();
                    Future<List<R>> ret;
                    if (unsettled.isEmpty()) {
                        ret = Future.succeededFuture(rows);
                    } else if (System.currentTimeMillis() >= deadline) {
                        ret = Future.failedFuture(new IllegalStateException(failure + " within "
                                + CONVERGENCE_TIMEOUT.toMinutes() + " minutes: " + String.join(", ", unsettled)));
                    } else {
                        ret = vertx.timer(CONVERGENCE_POLL_INTERVAL.toMillis()).compose(id -> awaitAll(failure, listing, settled, nameOf, deadline));
                    }
                    return ret;
                });
    }

    /**
     * Uploads the built UIs of the deployed commit through a foreground publish workload holding
     * nothing but a short-lived upload URL per site, then writes what every UI's deployment should
     * be — serving the commit — and what every UI the commit no longer contains should be, orphaned
     * and still serving, and waits for the deployments' workers to answer. A UI's first publish mints
     * its site's hostname label; the site serves as soon as its files are up, which the worker keeps
     * checking. A commit without UIs publishes nothing.
     */
    private Future<UiDeployments> publishUis(Project project, DeployTarget target, ProjectArtifacts artifacts, String commitSha) {
        // nothing serves a site without site storage, so nothing is uploaded either
        boolean serving = properties.getSystemApi().getUiDeployment().storesSites();
        String source = "deploy of " + commitSha;
        return uiDeploymentRepository.findAllForProject(project.getId(), project.getOrganizationId())
                .compose(existing -> {
                    Map<String, UiDeployment> unmatched = new HashMap<>();
                    existing.forEach(deployment -> unmatched.put(deployment.getName(), deployment));
                    Future<Void> published;
                    if (artifacts.uis().isEmpty()) {
                        published = Future.succeededFuture();
                    } else {
                        // a site's directory is its hostname, so a first publish mints the label first
                        published = FutureUtil.collectSequentially(artifacts.uis(), ui -> uiSitePublisher.deploymentFor(project, ui, unmatched.remove(ui.name())))
                                .compose(rows -> (serving
                                                ? uiSitePublisher.upload(project, target, rows, commitSha)
                                                                 .compose(finished -> requireSucceeded(finished, "UI publish"))
                                                                 .mapEmpty()
                                                : Future.<Void>succeededFuture())
                                        .compose(v -> FutureUtil.forEachSequentially(rows, row -> uiDeploymentRepository.updateDesired(row.getId(), new DeploymentState(DeploymentStatusType.READY, commitSha), null, source))));
                    }
                    return published.compose(v -> FutureUtil.forEachSequentially(unmatched.values(),
                                                                                 orphan -> uiDeploymentRepository.updateDesired(orphan.getId(), new DeploymentState(DeploymentStatusType.ORPHANED, commitSha), null, source)));
                })
                .compose(v -> awaitAll("UIs of project " + project.getId() + " were not answered",
                                       () -> uiDeploymentRepository.findAllForProject(project.getId(), project.getOrganizationId()),
                                       deployment -> deployment.getState().isIntentAnswered(), UiDeployment::getName))
                .map(UiDeployments::new);
    }

    /**
     * Keeps the project's SBOM current: when the project's SBOM does not list the dependencies the
     * sync workload reported, a foreground SBOM workload reads the dependency tree of the checkout's
     * bun.lock and records it; otherwise no workload runs and the SBOM stays. Emits whether this run
     * generated the SBOM, and fails when the checkout has no bun.lock.
     */
    private Future<Boolean> generateSbom(Project project, DeployTarget target, ProjectArtifacts artifacts) {
        return sbomGenerated(project)
                .compose(generated -> {
                    Future<Boolean> ret;
                    if (artifacts.dependencyHash() == null) {
                        ret = Future.failedFuture(new IllegalStateException("The checkout of project " + project.getId() + " at "
                                + artifacts.commitSha() + " has no bun.lock, which its SBOM is generated from"));
                    } else if (generated) {
                        // recordArtifacts clears the flag when the dependencies change, so a set flag
                        // means the SBOM lists the dependencies of this run
                        ret = Future.succeededFuture(false);
                    } else {
                        ret = workloadOrchestrationService.deployWorkload(projectWorkloadFactory.sbom(project, target))
                                .compose(finished -> requireSucceeded(finished, "SBOM"))
                                .compose(workloadId -> sbomGenerated(project))
                                .map(recorded -> {
                                    if (!recorded) {
                                        throw new IllegalStateException("The SBOM workload of project " + project.getId()
                                                + " did not record the SBOM of " + artifacts.commitSha());
                                    }
                                    return true;
                                });
                    }
                    return ret;
                });
    }

    // Whether the project's SBOM lists the dependencies its deployment records
    private Future<Boolean> sbomGenerated(Project project) {
        return projectDeploymentRepository.findById(project.getId(), project.getOrganizationId())
                .map(deployment -> deployment != null && deployment.isSbomGenerated());
    }

    /**
     * Emits the microservices unchanged unless any is failed, then fails naming every failed one with
     * its reason: as a refused placement when each was refused a place for its VM.
     */
    private static Future<List<MicroserviceDeployment>> requireNoneFailed(Project project, List<MicroserviceDeployment> rows) {
        List<MicroserviceDeployment> failures = rows.stream().filter(ProjectDeployJobDefinitionFactory::failed).toList();
        Future<List<MicroserviceDeployment>> ret;
        if (failures.isEmpty()) {
            ret = Future.succeededFuture(rows);
        } else {
            String message = "Microservices of project " + project.getId() + " could not be deployed: "
                    + failures.stream().map(row -> row.getName() + ": " + row.getFailureMessage()).collect(Collectors.joining("; "));
            boolean refused = failures.stream()
                                      .allMatch(row -> StatusConditions.has(row.getState().getConditions(), StatusConditionType.NO_ROOM));
            ret = Future.failedFuture(refused ? new PlacementRefusedException(message) : new IllegalStateException(message));
        }
        return ret;
    }

    // Whether the microservice's answer to the commit is that it is not up, even where it is tried again:
    // the deployment that asked for it did not succeed
    private static boolean failed(MicroserviceDeployment deployment) {
        return switch (deployment.getState().getObserved().phase()) {
            case FAILED, RESTARTING, CRASH_LOOPING, WAITING_FOR_ROOM -> true;
            default -> false;
        };
    }

}
