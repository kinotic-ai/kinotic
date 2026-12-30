package org.kinotic.test.tests.system;

import io.vertx.core.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.kinotic.core.api.ServiceRegistry;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.domain.api.model.Requeue;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.repositories.ServiceDirectoryEntryRepository;
import org.kinotic.domain.api.services.Reconciler;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.management.api.services.ProjectService;
import org.kinotic.management.api.repositories.SystemAlertRepository;
import org.kinotic.grind.api.model.ExecutionStatus;
import org.kinotic.grind.api.model.JobRun;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.ProjectRepoToken;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.model.deployment.DeployTarget;
import org.kinotic.management.api.model.deployment.DeploymentState;
import org.kinotic.management.api.model.deployment.DeploymentStatusType;
import org.kinotic.management.api.model.deployment.MicroserviceArtifact;
import org.kinotic.management.api.model.deployment.MicroserviceDeployment;
import org.kinotic.management.api.model.deployment.ProjectArtifacts;
import org.kinotic.management.api.model.deployment.ProjectDependencies;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.deployment.UiDeployment;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadFailure;
import org.kinotic.management.api.model.workload.WorkloadFailureType;
import org.kinotic.management.api.model.workload.WorkloadProcess;
import org.kinotic.management.api.model.workload.WorkloadProcessEnd;
import org.kinotic.management.api.model.workload.WorkloadProcessEndType;
import org.kinotic.management.api.model.workload.WorkloadRun;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.repositories.MicroserviceDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectDependenciesRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
import org.kinotic.management.api.repositories.UiDeploymentRepository;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.repositories.AlertRepository;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.system.api.model.workload.WorkloadStatusReport;
import org.kinotic.management.internal.api.services.ProjectRepoTokenIssuer;
import org.kinotic.system.api.model.workload.VmNode;
import org.kinotic.system.api.model.workload.WorkloadStatusReport;
import org.kinotic.system.api.services.deployment.DeploymentOperationsService;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.kinotic.system.internal.api.services.deployment.ProjectWorkloadSizes;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.system.NodeFixtures;
import org.kinotic.test.support.system.StubVmManager;
import org.kinotic.test.support.system.VmManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The deployment workers against their real repositories: what each answers for an intent it cannot
 * carry out, for a record the commit dropped, and for a removal, what the microservice worker
 * does with a restart, with a VM its node lost and with one its node is restarting, and what the project worker reports
 * once its deployment run has ended. A
 * worker is called directly where the test asserts its answer, as the reconcile master calls it; a
 * removal, a restart and the end of a run are left to the master running in this context, and the
 * test waits for the record to go, the VM to be replaced, or the outcome to be reported.
 */
@SpringBootTest
@Import(DeployWorkerTests.RepoTokenConfiguration.class)
public class DeployWorkerTests extends KinoticTestBase {

    private static final String COMMIT = "0123456789abcdef0123456789abcdef01234567";
    private static final String NEXT_COMMIT = "89abcdef0123456789abcdef0123456789abcdef";
    private static final String NODE_ID = "worker-node";
    private static final String OTHER_NODE_ID = "other-worker-node";
    private static final String RUN_NODE_ID = "run-node";

    /** Stands in for the system's Gitea, whose tokens the stub node never uses. */
    @TestConfiguration
    static class RepoTokenConfiguration {

        @Bean
        ProjectRepoTokenIssuer repoTokenIssuer() {
            return new ProjectRepoTokenIssuer() {

                @Override
                public RepoHostType repoHost() {
                    return RepoHostType.GITEA;
                }

                @Override
                public Future<ProjectRepoToken> issueReadToken(Project project) {
                    return Future.succeededFuture(new ProjectRepoToken("token", Instant.now().plus(Duration.ofHours(1)),
                                                                       "https://git.invalid/" + project.getRepoFullName() + ".git", "main"));
                }

                @Override
                public Future<ProjectRepoToken> issueWriteToken(Project project) {
                    return Future.failedFuture(new UnsupportedOperationException());
                }
            };
        }
    }

    @Autowired
    private Reconciler<MicroserviceDeployment> microserviceWorker;

    @Autowired
    private Reconciler<UiDeployment> uiWorker;

    @Autowired
    private Reconciler<ProjectDeployment> projectWorker;

    @Autowired
    private MicroserviceDeploymentRepository microservices;

    @Autowired
    private UiDeploymentRepository uis;

    @Autowired
    private ProjectDeploymentRepository projectDeployments;

    @Autowired
    private ProjectDependenciesRepository projectDependencies;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private DeploymentOperationsService deploymentOperations;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private SystemAlertRepository systemAlerts;

    @Autowired
    private VmNodeOrchestrationService nodeOrchestration;

    @Autowired
    private VmNodeRepository nodes;

    @Autowired
    private Reconciler<VmNode> nodeWorker;

    @Autowired
    private WorkloadRepository workloads;

    @Autowired
    private AlertRepository alerts;

    @Autowired
    private ParticipantIdentityService identities;

    @Autowired
    private ServiceRegistry serviceRegistry;

    @Autowired
    private JobRunRepository jobRuns;

    @Autowired
    private ServiceDirectoryEntryRepository serviceDirectory;

    private final List<String> jobRunIds = new ArrayList<>();
    private final List<String> microserviceIds = new ArrayList<>();
    private final List<String> uiIds = new ArrayList<>();
    private final List<String> projectIds = new ArrayList<>();
    private StubVmManager vmManager;
    private StubVmManager otherVmManager;

    @AfterEach
    public void removeCreatedRecords() throws Exception {
        for (String id : microserviceIds) {
            MicroserviceDeployment deployment = await(microservices.findById(id));
            if (deployment != null) {
                if (deployment.getMachineIdentityId() != null) {
                    await(runAsOrganization(() -> identities.deleteById(deployment.getMachineIdentityId())));
                }
                await(microservices.deleteByIdSync(id));
            }
        }
        if (vmManager != null) {
            removeNode(NODE_ID);
            vmManager = null;
        }
        if (otherVmManager != null) {
            removeNode(OTHER_NODE_ID);
            otherVmManager = null;
        }
        for (String id : uiIds) {
            if (await(uis.findById(id)) != null) {
                await(uis.deleteByIdSync(id));
            }
        }
        for (String id : projectIds) {
            await(projectDependencies.deleteById(id, TEST_ORG_ID));
            if (await(projectDeployments.findById(id, TEST_ORG_ID)) != null) {
                await(projectDeployments.deleteByIdSync(id, TEST_ORG_ID));
            }
            if (await(projects.findById(id, TEST_ORG_ID)) != null) {
                await(projects.deleteByIdSync(id, TEST_ORG_ID));
            }
        }
        for (String id : jobRunIds) {
            await(jobRuns.deleteByIdSync(id));
        }
        microserviceIds.clear();
        uiIds.clear();
        projectIds.clear();
        jobRunIds.clear();
    }

    @Test
    public void aMicroserviceOfAProjectNeverDeployedFailsItsIntent() throws Exception {
        MicroserviceDeployment deployment = microservice("worker-no-target", "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        Requeue requeue = await(microserviceWorker.reconcile(deployment));

        assertEquals(Requeue.NONE, requeue, "the next push or a restart renews the intent");
        MicroserviceDeployment answered = await(microservices.findById(deployment.getId()));
        assertEquals(DeploymentStatusType.FAILED, answered.getState().getObserved().phase());
        assertEquals(answered.getState().getGeneration(), answered.getState().getObservedGeneration(), "the intent is answered");
        assertFalse(answered.getState().isReconciled());
        assertTrue(answered.getFailureMessage().contains("no deployment target"), answered.getFailureMessage());
    }

    @Test
    public void aMicroserviceAheadOfItsProjectsArtifactsWaitsForTheDeployJob() throws Exception {
        String projectId = "worker-artifacts";
        projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, "old"));
        await(projectDeployments.recordTarget(projectId, TEST_ORG_ID, new DeployTarget("node-x", "/srv/" + projectId, null, null, null)));
        await(projectDeployments.recordArtifacts(projectId, TEST_ORG_ID,
                                                 new ProjectArtifacts("old", List.of(new MicroserviceArtifact("api", "services/api", "index.ts", List.of())), List.of(), null),
                                                 false));
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        Requeue requeue = await(microserviceWorker.reconcile(deployment));

        assertTrue(requeue.wanted(), "the job records the commit's artifacts before it writes the intents");
        assertEquals(Duration.ofSeconds(10), requeue.after());
        MicroserviceDeployment waiting = await(microservices.findById(deployment.getId()));
        assertNull(waiting.getState().getObserved(), "nothing is answered while the artifacts are behind");
    }

    @Test
    public void aRemovedMicroserviceWaitsForItsNodeToStopItsVm() throws Exception {
        String projectId = "worker-removed-held";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String running = awaitDeployed(deployment.getId(), null).getWorkloadId();
        vmManager.holdStops = true;

        await(microservices.requestDeletion(deployment.getId(), "removeMicroservice"));

        awaitUntil(() -> workloads.findById(running), workload -> workload.getStatus() == WorkloadStatus.STOPPING);
        assertEquals(WorkloadStatus.STOPPING, await(workloads.findById(running)).getStatus());
        assertNotNull(await(microservices.findById(deployment.getId())), "the record stays while its VM runs");

        vmManager.holdStops = false;
        awaitGone(() -> microservices.findById(deployment.getId()), "microservice deployment " + deployment.getId());
        assertEquals(List.of(running), vmManager.stopped);
        assertNull(await(workloads.findById(running)), "the stopped run goes with the deployment");
    }

    @Test
    public void aMicroserviceOnANodeThatIsUnreachableIsRemoved() throws Exception {
        String projectId = "worker-removed-node-gone";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String running = awaitDeployed(deployment.getId(), null).getWorkloadId();
        vmManager.holdStops = true;
        // what the node's worker records of its open workloads once the node misses its heartbeat
        await(workloads.setCondition(running, new StatusCondition(StatusConditionType.NODE_UNREACHABLE, "missed its heartbeat", new Date()), "test"));

        await(microservices.requestDeletion(deployment.getId(), "removeMicroservice"));

        awaitGone(() -> microservices.findById(deployment.getId()), "microservice deployment " + deployment.getId());
        assertEquals(WorkloadStatus.STOPPING, await(workloads.findById(running)).getStatus(), "the node stops the VM once it answers again");
    }

    @Test
    public void aMicroserviceRecordedOrphanedIsRemoved() throws Exception {
        MicroserviceDeployment deployment = microservice("worker-recorded-orphan", "api", new DeploymentState(DeploymentStatusType.ORPHANED, COMMIT));

        awaitGone(() -> microservices.findById(deployment.getId()), "microservice deployment " + deployment.getId());
    }

    @Test
    public void aCommitThatDropsAMicroserviceRemovesIt() throws Exception {
        String projectId = "worker-commit-drops";
        deployable(projectId);
        MicroserviceDeployment dropped = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String droppedRun = awaitDeployed(dropped.getId(), null).getWorkloadId();
        // the project has no repository yet, so the run its record started has failed
        assertEquals(DeploymentStatusType.FAILED, awaitRunEnded(projectId).getState().getObserved().phase());
        withRepository(projectId);
        // the sync workload reports a commit that replaced api with billing, and the SBOM workload its SBOM
        vmManager.onStart = workload -> workload.isDetached()
                ? Future.succeededFuture()
                : projectDeployments.recordArtifacts(projectId, TEST_ORG_ID,
                                                     new ProjectArtifacts(NEXT_COMMIT, List.of(new MicroserviceArtifact("billing", "services/billing", "index.ts", List.of())),
                                                                          List.of(), "dependencies"),
                                                     true)
                                    .compose(v -> vmManager.load(NEXT_COMMIT))
                                    .onSuccess(v -> vmManager.completeRun(WorkloadStatus.STOPPED, 0));
        String added = TEST_ORG_ID + "--" + projectId + ":billing";
        microserviceIds.add(added);
        vmManager.holdStops = true;

        projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, NEXT_COMMIT));

        awaitDeployed(added, null);
        assertNotNull(await(microservices.findById(dropped.getId())), "a removal its node has not carried out holds up no other microservice");
        vmManager.holdStops = false;

        ProjectDeployment deployed = awaitRunEnded(projectId);
        assertEquals(new DeploymentState(DeploymentStatusType.RUNNING, NEXT_COMMIT), deployed.getState().getObserved(), deployed.getFailureMessage());
        assertEquals(List.of("billing"), await(microservices.findAllForProject(projectId, TEST_ORG_ID)).stream().map(MicroserviceDeployment::getName).toList());
        assertNull(await(workloads.findById(droppedRun)), "the dropped microservice's run is ended and goes with it");
        String syncMachineId = deployed.getSyncMachineIdentityId();
        await(runAsOrganization(() -> identities.deleteById(syncMachineId)));
    }

    @Test
    public void aFailingMicroserviceHasAnAlertUntilItIsRemoved() throws Exception {
        MicroserviceDeployment deployment = microservice("worker-alert", "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String alertId = AlertRepository.alertId(AlertType.MICROSERVICE_FAILING, deployment.getId());

        await(microserviceWorker.reconcile(deployment));

        Alert alert = await(alerts.findById(alertId, TEST_ORG_ID));
        assertNotNull(alert, "a microservice whose intent failed should have its alert");
        assertEquals(deployment.getProjectId(), alert.getProjectId());
        assertEquals(deployment.getId(), alert.getSubjectId());
        assertTrue(alert.getReason().contains("no deployment target"), alert.getReason());

        await(microservices.requestDeletion(deployment.getId(), "removeMicroservice"));

        awaitGone(() -> microservices.findById(deployment.getId()), "microservice deployment " + deployment.getId());
        awaitGone(() -> alerts.findById(alertId, TEST_ORG_ID), "alert " + alertId);
    }

    @Test
    public void aMicroserviceWhoseRemovalWasAskedForIsFinalizedByItsWorker() throws Exception {
        MicroserviceDeployment deployment = microservice("worker-removed", "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        await(microservices.requestDeletion(deployment.getId(), "removeMicroservice"));

        awaitGone(() -> microservices.findById(deployment.getId()), "microservice deployment " + deployment.getId());
    }

    @Test
    public void aRunningMicroserviceWhoseRemovalWasAskedForTakesItsRunsWithIt() throws Exception {
        String projectId = "worker-removed-running";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String running = awaitDeployed(deployment.getId(), null).getWorkloadId();
        Workload earlier = await(workloads.saveSync(endedWorkload(new WatchedParent(WatchedType.MICROSERVICE_DEPLOYMENT, TEST_ORG_ID, deployment.getId()))));

        await(microservices.requestDeletion(deployment.getId(), "removeMicroservice"));

        awaitGone(() -> microservices.findById(deployment.getId()), "microservice deployment " + deployment.getId());
        assertNull(await(workloads.findById(running)), "the run the removal stopped goes with the deployment");
        assertNull(await(workloads.findById(earlier.getId())), "a run that ended earlier goes with the deployment");
    }

    @Test
    public void aRestartReplacesTheRunningVmAtOnce() throws Exception {
        String projectId = "worker-restart";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        // the master calls the worker for the intent, and the worker runs the VM on the project's node
        MicroserviceDeployment deployed = awaitDeployed(deployment.getId(), null);
        String firstRun = deployed.getWorkloadId();
        assertEquals(1, vmManager.started.size());

        await(runAsOrganization(() -> deploymentOperations.restartMicroservice(deployment.getId())));

        // the node stops the VM, the run's end brings the worker back, and a fresh workload replaces it
        MicroserviceDeployment replaced = awaitDeployed(deployment.getId(), firstRun);
        assertEquals(2, vmManager.started.size(), "a fresh VM took the place of the one stopped");
        assertNull(replaced.getRestartAt(), "a stop is not a failure, so nothing waits");
        assertEquals(WorkloadStatus.STOPPED, await(workloads.findById(firstRun)).getStatus());
        assertEquals(WorkloadStatus.RUNNING, await(workloads.findById(replaced.getWorkloadId())).getStatus());
        assertEquals(4 - ProjectWorkloadSizes.RUNTIME_CPUS, await(nodes.findById(NODE_ID)).getFreeCpus(), "one VM's room is held");
    }

    @Test
    public void aNewMicroserviceWaitsForRoomBesideTwoDeploymentsAndARestartedOneUsesIt() throws Exception {
        String projectId = "worker-microservice-no-room";
        // room for the microservice, and not for two sync VMs beside it
        deployable(projectId, 2048);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        // the answer is written after the mark
        MicroserviceDeployment refused = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                    found -> found.getState().isIntentAnswered()
                                                            && StatusConditions.has(found.getState().getConditions(), StatusConditionType.NO_ROOM));
        assertEquals(DeploymentStatusType.WAITING_FOR_ROOM, refused.getState().getObserved().phase(), describe(refused));
        assertTrue(vmManager.started.isEmpty(), "the room is kept for deployments");
        assertTrue(StatusConditions.has(refused.getState().getConditions(), StatusConditionType.NO_ROOM), describe(refused));

        registerNode(4096);

        MicroserviceDeployment deployed = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                     found -> found.getState().getObserved().phase() == DeploymentStatusType.DEPLOYED,
                                                     60_000);
        assertEquals(DeploymentStatusType.DEPLOYED, deployed.getState().getObserved().phase(), describe(deployed));
        assertFalse(StatusConditions.has(deployed.getState().getConditions(), StatusConditionType.NO_ROOM), "it has its room");

        registerNode(2048);
        await(runAsOrganization(() -> deploymentOperations.restartMicroservice(deployment.getId())));

        String restarted = awaitDeployed(deployment.getId(), deployed.getWorkloadId()).getWorkloadId();
        assertFalse(deployed.getWorkloadId().equals(restarted), "a microservice that has run comes back in the room kept for deployments");
    }

    @Test
    public void aNewProjectIsGivenANodeOnlyWithRoomBesideTwoDeployments() throws Exception {
        String projectId = "worker-new-project-no-room";
        startNode(2048);
        projectIds.add(projectId);
        await(projects.createSync(project(projectId), TEST_ORG_ID));

        projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        ProjectDeployment refused = awaitRunEnded(projectId);
        jobRunIds.add(refused.getLastJobRunId());
        assertNull(refused.getNodeId(), "room for one sync VM is the room the node keeps");
        assertTrue(StatusConditions.has(refused.getState().getConditions(), StatusConditionType.NO_ROOM), refused.getFailureMessage());

        registerNode(4096);

        ProjectDeployment placed = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                              found -> found.getNodeId() != null,
                                              60_000);
        jobRunIds.add(placed.getLastJobRunId());
        assertEquals(NODE_ID, placed.getNodeId());
        awaitRunEnded(projectId);
    }

    @Test
    public void aProjectItsNodeHasNoRoomForIsDeployedOnceThereIsRoom() throws Exception {
        String projectId = "worker-project-no-room";
        ProjectDeployment refused = refusedForRoom(projectId);
        assertTrue(refused.getFailureMessage().contains("deployed again once its node has room, or another does"), refused.getFailureMessage());
        String refusedRun = refused.getLastJobRunId();
        assertTrue(vmManager.started.isEmpty());

        // the wait passes with the node still full, and no run is started for it to refuse
        Thread.sleep(35_000);
        assertEquals(refusedRun, await(projectDeployments.findById(projectId, TEST_ORG_ID)).getLastJobRunId());

        registerNode(4096);

        ProjectDeployment deploying = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                                 found -> !refusedRun.equals(found.getLastJobRunId()),
                                                 60_000);
        jobRunIds.add(deploying.getLastJobRunId());
        assertFalse(refusedRun.equals(deploying.getLastJobRunId()), "the refused commit is deployed with no new push");
        awaitUntil(() -> Future.succeededFuture(vmManager.started.size()), started -> started == 1);
        assertEquals(1, vmManager.started.size(), "the sync VM has its room");
        assertFalse(StatusConditions.has(await(projectDeployments.findById(projectId, TEST_ORG_ID)).getState().getConditions(),
                                         StatusConditionType.NO_ROOM));

        // the build fails, which is the commit's own failure, so no other run follows
        vmManager.completeRun(WorkloadStatus.FAILED, 1);
        ProjectDeployment failed = awaitRunEnded(projectId);
        assertEquals(DeploymentStatusType.FAILED, failed.getState().getObserved().phase());
        assertEquals(Requeue.NONE, await(projectWorker.reconcile(failed)));

        await(runAsOrganization(() -> projectService.redeploy(projectId)));

        ProjectDeployment redeployed = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                                  found -> !failed.getLastJobRunId().equals(found.getLastJobRunId()));
        jobRunIds.add(redeployed.getLastJobRunId());
        assertFalse(failed.getLastJobRunId().equals(redeployed.getLastJobRunId()), "a redeploy starts a new run of the same commit");
        assertEquals(NEXT_COMMIT, redeployed.getState().getDesired().commitSha());
        awaitUntil(() -> Future.succeededFuture(vmManager.started.size()), started -> started == 2);
        vmManager.completeRun(WorkloadStatus.FAILED, 1);
        awaitRunEnded(projectId);
    }

    @Test
    public void aDeploymentCutOffByARestartOfItsNodeIsRunAgain() throws Exception {
        String projectId = "worker-project-node-restart";
        String cutOff = building(projectId);

        await(vmManager.loseRun("The host restarted"));

        ProjectDeployment interrupted = awaitRunEnded(projectId);
        assertEquals(DeploymentStatusType.FAILED, interrupted.getState().getObserved().phase());
        assertTrue(interrupted.getFailureMessage().contains("The host restarted"), interrupted.getFailureMessage());
        assertTrue(interrupted.getFailureMessage().contains("deployed again once its node takes workloads"), interrupted.getFailureMessage());

        // the build of the run that follows fails, which is the commit's own failure, so no other run does
        ProjectDeployment failed = failNextRun(projectId, cutOff);
        assertEquals(NEXT_COMMIT, failed.getState().getDesired().commitSha(), "the same commit, with no new push");
        assertEquals(Requeue.NONE, await(projectWorker.reconcile(failed)));
    }

    @Test
    public void aDeploymentCutOffByANodeThatStoppedAnsweringIsRunAgainOnceTheNodeIsBack() throws Exception {
        String projectId = "worker-project-node-silent";
        String cutOff = building(projectId);
        String firstSync = vmManager.lastStarted.getId();

        vmManager.holdStops = true;
        silentSince(Instant.now());

        ProjectDeployment interrupted = awaitRunEnded(projectId);
        assertTrue(interrupted.getFailureMessage().contains("stopped answering"), interrupted.getFailureMessage());
        // the wait passes with the node still away, and no run is started for it to refuse
        Thread.sleep(35_000);
        assertEquals(cutOff, await(projectDeployments.findById(projectId, TEST_ORG_ID)).getLastJobRunId());

        vmManager.holdStops = false;
        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of())));
        await(vmManager.pass());

        failNextRun(projectId, cutOff);
        assertEquals(List.of(firstSync), vmManager.stopped, "the build cut off is stopped before the next one uses its checkout");
    }

    /** A project whose run of {@link #NEXT_COMMIT} has its sync VM running on the node; its run's id is returned. */
    private String building(String projectId) throws Exception {
        deployable(projectId);
        // the project has no repository yet, so the run its record started has failed
        awaitRunEnded(projectId);
        withRepository(projectId);
        projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, NEXT_COMMIT));
        awaitUntil(() -> Future.succeededFuture(vmManager.started.size()), started -> started == 1);
        assertEquals(1, vmManager.started.size(), "the sync VM never started");
        // the node's report of the start, which would say that a node a test then silences is still there
        String sync = vmManager.lastStarted.getId();
        Workload running = awaitUntil(() -> workloads.findById(sync), found -> found.getStatus() == WorkloadStatus.RUNNING);
        assertEquals(WorkloadStatus.RUNNING, running.getStatus());
        String ret = await(projectDeployments.findById(projectId, TEST_ORG_ID)).getLastJobRunId();
        jobRunIds.add(ret);
        return ret;
    }

    /** Waits for a run after the given one to start its sync VM, and fails its build. */
    private ProjectDeployment failNextRun(String projectId, String previousRunId) throws Exception {
        ProjectDeployment next = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                            found -> !previousRunId.equals(found.getLastJobRunId()),
                                            60_000);
        assertNotEquals(previousRunId, next.getLastJobRunId(), "no run followed: " + next.getFailureMessage());
        jobRunIds.add(next.getLastJobRunId());
        awaitUntil(() -> Future.succeededFuture(vmManager.started.size()), started -> started == 2);
        assertEquals(2, vmManager.started.size());
        await(vmManager.completeRun(WorkloadStatus.FAILED, 1));
        ProjectDeployment ret = awaitRunEnded(projectId);
        assertEquals(DeploymentStatusType.FAILED, ret.getState().getObserved().phase());
        return ret;
    }

    @Test
    public void aPushIsNotHeldUpByAMicroserviceAnEarlierCommitHasNoRoomFor() throws Exception {
        String projectId = "worker-push-past-no-room";
        ProjectDeployment refused = refusedForRoom(projectId);
        MicroserviceDeployment earlier = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        awaitUntil(() -> microservices.findById(earlier.getId()),
                   found -> StatusConditions.has(found.getState().getConditions(), StatusConditionType.NO_ROOM));

        // room for the sync VM, and still not for a new microservice beside the room kept for deployments
        registerNode(1536);

        ProjectDeployment deploying = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                                 found -> !refused.getLastJobRunId().equals(found.getLastJobRunId()),
                                                 60_000);
        jobRunIds.add(deploying.getLastJobRunId());
        assertNotEquals(refused.getLastJobRunId(), deploying.getLastJobRunId(), "the later commit is deployed");
        awaitUntil(() -> Future.succeededFuture(vmManager.started.size()), started -> started == 1);
        vmManager.completeRun(WorkloadStatus.FAILED, 1);
        awaitRunEnded(projectId);
    }

    @Test
    public void aProjectWaitingForRoomOnANodeThatIsRemovedIsGivenAnother() throws Exception {
        String projectId = "worker-no-room-node-gone";
        ProjectDeployment refused = refusedForRoom(projectId);

        await(runAsNode(NODE_ID, () -> nodeOrchestration.deregisterNode(NODE_ID)));

        awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                   found -> !refused.getLastJobRunId().equals(found.getLastJobRunId()),
                   60_000);
        ProjectDeployment waiting = awaitRunEnded(projectId);
        assertNotEquals(refused.getLastJobRunId(), waiting.getLastJobRunId());
        jobRunIds.add(waiting.getLastJobRunId());
        assertTrue(waiting.getFailureMessage().contains("No available node has room"), waiting.getFailureMessage());
        assertTrue(StatusConditions.has(waiting.getState().getConditions(), StatusConditionType.NO_ROOM), waiting.getFailureMessage());

        otherNode();

        ProjectDeployment moved = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                             found -> OTHER_NODE_ID.equals(found.getNodeId()),
                                             60_000);
        jobRunIds.add(moved.getLastJobRunId());
        assertEquals(OTHER_NODE_ID, moved.getNodeId());
        awaitUntil(() -> Future.succeededFuture(otherVmManager.started.size()), started -> started == 1);
        otherVmManager.completeRun(WorkloadStatus.FAILED, 1);
        awaitRunEnded(projectId);
    }

    @Test
    @Timeout(300)
    public void aProjectWhoseBuildOnANewNodeIsCutOffIsBuiltAgainThoughItsMicroserviceWaitedForRoom() throws Exception {
        String projectId = "worker-moved-waiting";
        // no room for the microservice beside the room kept for deployments, nor for a sync VM
        deployable(projectId, 768);
        awaitRunEnded(projectId);
        withRepository(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        awaitPhase(deployment.getId(), DeploymentStatusType.WAITING_FOR_ROOM);
        await(runAsOrganization(() -> projectService.redeploy(projectId)));
        ProjectDeployment refused = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                               found -> found.getState().isIntentAnswered()
                                                       && found.getState().getObserved().phase() == DeploymentStatusType.FAILED
                                                       && StatusConditions.has(found.getState().getConditions(), StatusConditionType.NO_ROOM));
        assertTrue(StatusConditions.has(refused.getState().getConditions(), StatusConditionType.NO_ROOM), refused.getFailureMessage());
        jobRunIds.add(refused.getLastJobRunId());

        otherNode();
        await(runAsNode(NODE_ID, () -> nodeOrchestration.deregisterNode(NODE_ID)));
        awaitUntil(() -> Future.succeededFuture(otherVmManager.started.size()), started -> started == 1, 60_000);
        assertEquals(1, otherVmManager.started.size(), "the project is built on the other node");
        String cutOff = otherVmManager.lastStarted.getId();
        awaitUntil(() -> workloads.findById(cutOff), found -> found.getStatus() == WorkloadStatus.RUNNING);
        jobRunIds.add(await(projectDeployments.findById(projectId, TEST_ORG_ID)).getLastJobRunId());
        assertTrue(StatusConditions.has(await(microservices.findById(deployment.getId())).getState().getConditions(), StatusConditionType.NO_ROOM),
                   "the microservice still waits for room when the build is cut off");

        otherVmManager.onStart = workload -> workload.isDetached()
                ? Future.succeededFuture()
                : projectDeployments.recordArtifacts(projectId, TEST_ORG_ID,
                                                     new ProjectArtifacts(COMMIT, List.of(new MicroserviceArtifact("api", "services/api", "index.ts", List.of())),
                                                                          List.of(), "dependencies"),
                                                     true)
                                    .onSuccess(v -> otherVmManager.completeRun(WorkloadStatus.STOPPED, 0));
        await(otherVmManager.loseRun("The host restarted"));

        ProjectDeployment rebuilt = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                               found -> found.getState().getObserved().phase() == DeploymentStatusType.RUNNING,
                                               120_000);
        jobRunIds.add(rebuilt.getLastJobRunId());
        assertEquals(DeploymentStatusType.RUNNING, rebuilt.getState().getObserved().phase(), rebuilt.getFailureMessage());
        MicroserviceDeployment deployed = awaitDeployed(deployment.getId(), null);
        assertEquals(OTHER_NODE_ID, await(workloads.findById(deployed.getWorkloadId())).getNodeId());
        assertFalse(StatusConditions.has(deployed.getState().getConditions(), StatusConditionType.NO_ROOM), describe(deployed));
    }

    @Test
    @Timeout(300)
    public void aProjectWhoseMicroserviceWaitsTooLongForRoomIsMovedToANodeWithRoomForAllOfIt() throws Exception {
        String projectId = "worker-move-for-room";
        // room for one microservice beside the room kept for deployments
        deployable(projectId, 2560);
        ProjectArtifacts artifacts = new ProjectArtifacts(COMMIT,
                                                          List.of(new MicroserviceArtifact("api", "services/api", "index.ts", List.of()),
                                                                  new MicroserviceArtifact("jobs", "services/jobs", "index.ts", List.of())),
                                                          List.of(), "dependencies");
        await(projectDeployments.recordArtifacts(projectId, TEST_ORG_ID, artifacts, true));
        // the project has no repository yet, so the run its record started has failed
        String firstRun = awaitRunEnded(projectId).getLastJobRunId();
        jobRunIds.add(firstRun);
        withRepository(projectId);
        MicroserviceDeployment api = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.DEPLOYED, COMMIT));
        String served = awaitDeployed(api.getId(), null).getWorkloadId();
        MicroserviceDeployment jobs = microservice(projectId, "jobs", new DeploymentState(DeploymentStatusType.DEPLOYED, COMMIT));
        awaitPhase(jobs.getId(), DeploymentStatusType.WAITING_FOR_ROOM);
        // the project is live at the commit, so nothing on its own record says that a microservice waits
        await(projectDeployments.clearCondition(projectId, TEST_ORG_ID, StatusConditionType.NO_ROOM, "test"));
        await(projectDeployments.reportObserved(projectId, TEST_ORG_ID, new DeploymentState(DeploymentStatusType.RUNNING, COMMIT),
                                                await(projectDeployments.findById(projectId, TEST_ORG_ID)).getState().getGeneration(), "test"));
        otherNode();
        otherVmManager.onStart = workload -> workload.isDetached()
                ? Future.succeededFuture()
                : projectDeployments.recordArtifacts(projectId, TEST_ORG_ID, artifacts, true)
                                    .onSuccess(v -> otherVmManager.completeRun(WorkloadStatus.STOPPED, 0));

        assertEquals(Requeue.after(Duration.ofSeconds(30)),
                     await(projectWorker.reconcile(await(projectDeployments.findById(projectId, TEST_ORG_ID)))),
                     "room may still come free on its own node");
        assertEquals(firstRun, await(projectDeployments.findById(projectId, TEST_ORG_ID)).getLastJobRunId());

        MicroserviceDeployment waiting = await(microservices.findById(jobs.getId()));
        waiting.getState().setDesiredAt(fourMinutesAgo().getTime());
        waitingSince(waiting.getState().getConditions());
        await(microservices.saveSync(waiting));

        ProjectDeployment moved = awaitUntil(() -> runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of()))
                                                     .compose(v -> runAsNode(OTHER_NODE_ID, () -> nodeOrchestration.heartbeat(List.of())))
                                                     .compose(v -> projectDeployments.findById(projectId, TEST_ORG_ID)),
                                             found -> !firstRun.equals(found.getLastJobRunId())
                                                     && found.getState().getObserved().phase() != DeploymentStatusType.DEPLOYING,
                                             120_000);
        jobRunIds.add(moved.getLastJobRunId());
        assertEquals(DeploymentStatusType.RUNNING, moved.getState().getObserved().phase(), moved.getFailureMessage());
        assertEquals(OTHER_NODE_ID, moved.getNodeId());
        assertTrue(moved.getHostDir().startsWith("/var/lib/kinotic/" + OTHER_NODE_ID + "/"), moved.getHostDir());
        for (String id : List.of(api.getId(), jobs.getId())) {
            MicroserviceDeployment deployed = await(microservices.findById(id));
            assertEquals(DeploymentStatusType.DEPLOYED, deployed.getState().getObserved().phase(), describe(deployed));
            assertFalse(StatusConditions.has(deployed.getState().getConditions(), StatusConditionType.NO_ROOM), describe(deployed));
            assertEquals(OTHER_NODE_ID, await(workloads.findById(deployed.getWorkloadId())).getNodeId());
        }
        assertFalse(await(workloads.findById(otherVmManager.started.getFirst())).isDetached(), "nothing starts from the new checkout before its sync");
        assertEquals(List.of(served), vmManager.stopped, "no VM of the project stays on the node it left");
        assertEquals(WorkloadStatus.STOPPED, await(workloads.findById(served)).getStatus());
        assertEquals(2560, await(nodes.findById(NODE_ID)).getFreeMemoryMb(), "the node has its room back");

        String checkout = "/var/lib/kinotic/workloads/projects/" + TEST_ORG_ID + "/" + projectId;
        String deleted = "/var/lib/kinotic/workloads/projects/" + TEST_ORG_ID + "/worker-never-existed";
        assertEquals(List.of(checkout, deleted), await(runAsNode(NODE_ID, () -> nodeOrchestration.findUnusedCheckouts(List.of(checkout, deleted)))));
        assertEquals(List.of(deleted), await(runAsNode(OTHER_NODE_ID, () -> nodeOrchestration.findUnusedCheckouts(List.of(checkout, deleted)))));
    }

    @Test
    public void aProjectItsNodeHasNoRoomToBuildIsMovedOnceItHasWaitedTooLong() throws Exception {
        String projectId = "worker-move-to-build";
        ProjectDeployment refused = refusedForRoom(projectId);
        otherNode();
        ProjectDeployment waiting = await(projectDeployments.findById(projectId, TEST_ORG_ID));
        waitingSince(waiting.getState().getConditions());
        await(projectDeployments.saveSync(waiting, TEST_ORG_ID));

        ProjectDeployment moved = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                             found -> OTHER_NODE_ID.equals(found.getNodeId()),
                                             60_000);
        jobRunIds.add(moved.getLastJobRunId());
        assertNotEquals(refused.getLastJobRunId(), moved.getLastJobRunId());
        assertEquals(OTHER_NODE_ID, moved.getNodeId());
        awaitUntil(() -> Future.succeededFuture(otherVmManager.started.size()), started -> started == 1);
        otherVmManager.completeRun(WorkloadStatus.FAILED, 1);
        awaitRunEnded(projectId);
    }

    // The server counts a node's silence from its own start at the earliest, which may be seconds ago here
    @Test
    @Timeout(300)
    public void aProjectOnANodeThatStaysSilentIsDeployedOnAnotherWithNoPush() throws Exception {
        String projectId = "worker-node-lost";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.DEPLOYED, COMMIT));
        String lost = awaitDeployed(deployment.getId(), null).getWorkloadId();
        // the project has no repository yet, so the run its record started has failed
        String firstRun = awaitRunEnded(projectId).getLastJobRunId();
        jobRunIds.add(firstRun);
        withRepository(projectId);
        otherNode();
        // the sync workload reports the commit the project already ran
        otherVmManager.onStart = workload -> workload.isDetached()
                ? Future.succeededFuture()
                : projectDeployments.recordArtifacts(projectId, TEST_ORG_ID,
                                                     new ProjectArtifacts(COMMIT, List.of(new MicroserviceArtifact("api", "services/api", "index.ts", List.of())),
                                                                          List.of(), "dependencies"),
                                                     true)
                                    .onSuccess(v -> otherVmManager.completeRun(WorkloadStatus.STOPPED, 0));
        silentSince(Instant.now());
        awaitUntil(() -> microservices.findById(deployment.getId()),
                   found -> StatusConditions.has(found.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE));
        assertEquals(firstRun, await(projectDeployments.findById(projectId, TEST_ORG_ID)).getLastJobRunId(),
                     "a node just gone silent may come back, so its projects stay on it");

        silentSince(Instant.now().minus(Duration.ofMinutes(4)));

        ProjectDeployment project = awaitUntil(() -> runAsNode(OTHER_NODE_ID, () -> nodeOrchestration.heartbeat(List.of()))
                                                       .compose(v -> projectDeployments.findById(projectId, TEST_ORG_ID)),
                                               found -> found.getState().getObserved().phase() == DeploymentStatusType.RUNNING,
                                               240_000);
        jobRunIds.add(project.getLastJobRunId());
        assertEquals(DeploymentStatusType.RUNNING, project.getState().getObserved().phase(), project.getFailureMessage());
        assertEquals(OTHER_NODE_ID, project.getNodeId());
        assertTrue(project.getHostDir().startsWith("/var/lib/kinotic/" + OTHER_NODE_ID + "/"), project.getHostDir());
        MicroserviceDeployment moved = awaitDeployed(deployment.getId(), lost);
        assertNotEquals(lost, moved.getWorkloadId(), describe(moved));
        assertEquals(OTHER_NODE_ID, await(workloads.findById(moved.getWorkloadId())).getNodeId());
        assertFalse(StatusConditions.has(moved.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE), describe(moved));
        assertFalse(await(workloads.findById(otherVmManager.started.getFirst())).isDetached(), "nothing starts from the new checkout before its sync");
        assertEquals(WorkloadStatus.FAILED, await(workloads.findById(lost)).getStatus());

        // the node comes back with the VM it was running
        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of())));
        await(runAsNode(NODE_ID, () -> nodeOrchestration.reportWorkloadStatus(List.of(
                new WorkloadStatusReport().setWorkloadId(lost).setStatus(WorkloadStatus.RUNNING).setUpdated(System.currentTimeMillis())))));
        await(vmManager.pass());

        assertEquals(List.of(lost), vmManager.removed, "the microservice runs on another node now");
        assertEquals(WorkloadStatus.FAILED, await(workloads.findById(lost)).getStatus());
        VmNode back = await(nodes.findById(NODE_ID));
        assertTrue(back.getState().isReconciled(), "it takes workloads again: " + back.getState().getConditions());
        assertEquals(4, back.getFreeCpus(), "the room of the run it lost was returned");
    }

    @Test
    public void aProjectNeverDeployedCannotBeRedeployed() throws Exception {
        String projectId = "worker-project-never-deployed";
        projectIds.add(projectId);
        await(projects.createSync(project(projectId), TEST_ORG_ID));

        Exception refused = assertThrows(Exception.class, () -> await(runAsOrganization(() -> projectService.redeploy(projectId))));
        assertTrue(String.valueOf(refused.getMessage()).contains("never been deployed"), refused.toString());
    }

    @Test
    public void aMicroserviceIsDeployedOnceItsProcessIsUpFromTheCommit() throws Exception {
        String projectId = "worker-process-up";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String workloadId = awaitDeployed(deployment.getId(), null).getWorkloadId();

        // the next commit is asked for while the VM still runs the one before
        recordApi(projectId, NEXT_COMMIT, List.of());
        await(vmManager.reportProcess(workloadId, new WorkloadProcess(COMMIT, true, null, 0)));
        microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, NEXT_COMMIT));
        MicroserviceDeployment starting = awaitPhase(deployment.getId(), DeploymentStatusType.STARTING);
        assertFalse(starting.getState().isIntentAnswered(), describe(starting));

        // it loads the commit, and is up only once it has stayed up for a moment
        await(vmManager.reportProcess(workloadId, new WorkloadProcess(NEXT_COMMIT, false, null, 0)));
        await(microserviceWorker.reconcile(await(microservices.findById(deployment.getId()))));
        assertFalse(await(microservices.findById(deployment.getId())).getState().isIntentAnswered());

        await(vmManager.reportProcess(workloadId, new WorkloadProcess(NEXT_COMMIT, true, null, 0)));
        MicroserviceDeployment up = awaitAnswered(deployment.getId(), 2);
        assertEquals(new DeploymentState(DeploymentStatusType.DEPLOYED, NEXT_COMMIT), up.getState().getObserved());
        assertEquals(workloadId, up.getWorkloadId(), "the running VM loaded it");
    }

    @Test
    public void aMicroserviceThatKeepsEndingIsCrashLoopingAndIsStartedAgainForAsLongAsItTakes() throws Exception {
        String projectId = "worker-crash-loop";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String crashing = awaitDeployed(deployment.getId(), null).getWorkloadId();
        String alertId = AlertRepository.alertId(AlertType.MICROSERVICE_FAILING, deployment.getId());

        await(vmManager.reportProcess(crashing, new WorkloadProcess(COMMIT, false, ended(3), 1)));
        MicroserviceDeployment restarting = awaitPhase(deployment.getId(), DeploymentStatusType.RESTARTING);
        assertTrue(restarting.getFailureMessage().contains("(exit code 3): error: the database refused the connection"), restarting.getFailureMessage());
        assertNull(await(alerts.findById(alertId, TEST_ORG_ID)), "one end is no failing microservice");

        await(vmManager.reportProcess(crashing, new WorkloadProcess(COMMIT, false, ended(3), 3)));
        MicroserviceDeployment looping = awaitPhase(deployment.getId(), DeploymentStatusType.CRASH_LOOPING);
        assertTrue(looping.getFailureMessage().contains("3 times in a row"), looping.getFailureMessage());
        assertNotNull(await(alerts.findById(alertId, TEST_ORG_ID)));

        await(vmManager.reportProcess(crashing, new WorkloadProcess(COMMIT, false, ended(3), 200)));
        MicroserviceDeployment still = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                  found -> found.getFailureMessage().contains("200 times in a row"));
        assertTrue(still.getFailureMessage().contains("200 times in a row"), still.getFailureMessage());
        assertEquals(DeploymentStatusType.CRASH_LOOPING, still.getState().getObserved().phase());
        assertTrue(vmManager.stopped.isEmpty(), "its VM goes on starting it");

        // what it depends on is back, though it may still end again
        await(vmManager.reportProcess(crashing, new WorkloadProcess(COMMIT, true, ended(3), 200)));
        MicroserviceDeployment recovered = awaitPhase(deployment.getId(), DeploymentStatusType.DEPLOYED);
        assertEquals(crashing, recovered.getWorkloadId());
        assertNull(recovered.getFailureMessage());
        assertNotNull(await(alerts.findById(alertId, TEST_ORG_ID)));

        // it stayed up, so its count starts over
        await(vmManager.reportProcess(crashing, new WorkloadProcess(COMMIT, true, null, 0)));
        long deadline = System.currentTimeMillis() + 30_000;
        while (await(alerts.findById(alertId, TEST_ORG_ID)) != null && System.currentTimeMillis() < deadline) {
            Thread.sleep(250);
        }
        assertNull(await(alerts.findById(alertId, TEST_ORG_ID)));
        assertEquals(1, vmManager.started.size());
    }

    @Test
    public void aRestartStartsACrashLoopingMicroserviceInAFreshVm() throws Exception {
        String projectId = "worker-crash-loop-restart";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String crashing = awaitDeployed(deployment.getId(), null).getWorkloadId();
        await(vmManager.reportProcess(crashing, new WorkloadProcess(COMMIT, false, ended(1), 15)));
        awaitPhase(deployment.getId(), DeploymentStatusType.CRASH_LOOPING);

        await(runAsOrganization(() -> deploymentOperations.restartMicroservice(deployment.getId())));

        MicroserviceDeployment restarted = awaitDeployed(deployment.getId(), crashing);
        assertNull(restarted.getFailureMessage());
        assertEquals(List.of(crashing), vmManager.stopped);
        assertEquals(2, vmManager.started.size());
    }

    @Test
    public void aCommitDeployedAgainIsNotAnsweredByWhatItsProcessDidBefore() throws Exception {
        String projectId = "worker-crash-loop-again";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String workloadId = awaitDeployed(deployment.getId(), null).getWorkloadId();
        await(vmManager.reportProcess(workloadId, new WorkloadProcess(COMMIT, false, ended(1), 8)));
        awaitPhase(deployment.getId(), DeploymentStatusType.CRASH_LOOPING);

        // what a redeploy of the same commit writes, once its sync has the VM load the commit again
        await(microservices.renewDesired(deployment.getId(), "test"));
        MicroserviceDeployment starting = awaitPhase(deployment.getId(), DeploymentStatusType.STARTING);
        assertFalse(starting.getState().isIntentAnswered(), describe(starting));

        await(vmManager.load(COMMIT));
        MicroserviceDeployment up = awaitAnswered(deployment.getId(), 2);
        assertEquals(DeploymentStatusType.DEPLOYED, up.getState().getObserved().phase());
        assertEquals(workloadId, up.getWorkloadId());
    }

    @Test
    public void aMicroserviceThatEndsAfterALaterDeploymentFailedIsReported() throws Exception {
        String projectId = "worker-partial-deploy";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String running = awaitDeployed(deployment.getId(), null).getWorkloadId();

        // the run of the next commit reloaded the VM and failed before it asked for the microservice
        recordApi(projectId, NEXT_COMMIT, List.of());
        ProjectDeployment project = await(projectDeployments.find(projectId, TEST_ORG_ID));
        await(projectDeployments.reportObserved(projectId, TEST_ORG_ID, new DeploymentState(DeploymentStatusType.FAILED, COMMIT),
                                                project.getState().getGeneration(), "test"));
        await(vmManager.reportProcess(running, new WorkloadProcess(NEXT_COMMIT, false, ended(1), 15)));

        MicroserviceDeployment looping = awaitPhase(deployment.getId(), DeploymentStatusType.CRASH_LOOPING);
        assertTrue(looping.getFailureMessage().contains("15 times in a row"), looping.getFailureMessage());
        assertNotNull(await(alerts.findById(AlertRepository.alertId(AlertType.MICROSERVICE_FAILING, deployment.getId()), TEST_ORG_ID)));

        // once its VM is gone there is no commit to start another from
        await(runAsOrganization(() -> deploymentOperations.restartMicroservice(deployment.getId())));
        MicroserviceDeployment ended = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                  found -> found.getFailureMessage() != null
                                                          && found.getFailureMessage().contains("last deployment failed"));
        assertTrue(ended.getFailureMessage().contains("last deployment failed"), ended.getFailureMessage());
        assertEquals(1, vmManager.started.size());
    }

    @Test
    public void aCrashLoopingMicroserviceSaysWhyItsProcessEnded() throws Exception {
        String projectId = "worker-not-loaded";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String running = awaitDeployed(deployment.getId(), null).getWorkloadId();
        WorkloadProcessEnd missing = new WorkloadProcessEnd(WorkloadProcessEndType.NOT_LOADED, 1, "error: Cannot find package 'stripe'");

        await(vmManager.reportProcess(running, new WorkloadProcess(COMMIT, false, missing, 3)));

        MicroserviceDeployment looping = awaitPhase(deployment.getId(), DeploymentStatusType.CRASH_LOOPING);
        assertTrue(looping.getFailureMessage().contains("could not be loaded"), looping.getFailureMessage());
        assertTrue(looping.getFailureMessage().contains("Cannot find package 'stripe'"), looping.getFailureMessage());
        assertEquals(missing, await(workloads.findById(running)).getProcess().lastEnd());
    }

    @Test
    public void aMicroserviceVmMayReachTheHostsItDeclares() throws Exception {
        String projectId = "worker-egress";
        deployable(projectId);
        recordApi(projectId, COMMIT, List.of("api.stripe.com"));
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        MicroserviceDeployment deployed = awaitDeployed(deployment.getId(), null);

        assertEquals(List.of("api.stripe.com"), deployed.getAllowedHosts());
        Workload started = vmManager.held.get(deployed.getWorkloadId());
        assertEquals(List.of("localhost"), started.getNetwork().getAllowedHosts(), "the app server");
        assertEquals(List.of("api.stripe.com"), started.getNetwork().getPublicHosts(), "the declared host, kept to public addresses");
    }

    @Test
    public void aCommitThatChangesTheDeclaredHostsReplacesTheRunningVm() throws Exception {
        String projectId = "worker-egress-change";
        deployable(projectId);
        recordApi(projectId, COMMIT, List.of("api.stripe.com"));
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String firstRun = awaitDeployed(deployment.getId(), null).getWorkloadId();

        // a host added to the policy cannot be granted to the running VM, so a fresh one replaces it
        recordApi(projectId, NEXT_COMMIT, List.of("hooks.slack.com", "api.stripe.com"));
        microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, NEXT_COMMIT));
        MicroserviceDeployment replaced = awaitDeployed(deployment.getId(), firstRun);

        assertEquals(2, vmManager.started.size(), "a fresh VM took the place of the one started with other hosts");
        assertEquals(List.of("hooks.slack.com", "api.stripe.com"),
                     vmManager.held.get(replaced.getWorkloadId()).getNetwork().getPublicHosts());
        assertEquals(WorkloadStatus.STOPPED, await(workloads.findById(firstRun)).getStatus());
    }

    @Test
    public void aRestartOfAMicroserviceWithoutAVmRenewsItsIntent() throws Exception {
        MicroserviceDeployment deployment = microservice("worker-restart-renew", "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        // with no deployment target the worker fails the intent, and a failed answer waits for a new one
        MicroserviceDeployment failed = awaitAnswered(deployment.getId(), 1);
        assertEquals(DeploymentStatusType.FAILED, failed.getState().getObserved().phase());
        assertNull(failed.getWorkloadId());

        await(runAsOrganization(() -> deploymentOperations.restartMicroservice(deployment.getId())));

        // the intent is written again as new, and the worker answers the new generation
        MicroserviceDeployment renewed = awaitAnswered(deployment.getId(), 2);
        assertEquals(2, renewed.getState().getGeneration());
        assertEquals(DeploymentStatusType.FAILED, renewed.getState().getObserved().phase(), "still nothing to deploy to");
        assertTrue(renewed.getFailureMessage().contains("no deployment target"), renewed.getFailureMessage());
    }

    @Test
    public void aMicroserviceWhoseNodeWasDownIsStartedOnceTheNodeIsBack() throws Exception {
        String projectId = "worker-node-back";
        deployableProject(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        // the project's node is not registered, so the worker answers the intent with why, which the
        // deploy job and the console read, and starts nothing
        MicroserviceDeployment failed = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                   found -> found.getState().getObserved() != null
                                                           && found.getState().getObserved().phase() == DeploymentStatusType.WAITING_FOR_ROOM);
        assertEquals(DeploymentStatusType.WAITING_FOR_ROOM, failed.getState().getObserved().phase(), "the worker never answered: " + describe(failed));
        assertTrue(failed.getFailureMessage().contains("not taking workloads"), failed.getFailureMessage());
        assertNull(failed.getWorkloadId(), "no start is made while the node is away");

        // nothing renews the intent: the worker looks again, and the node now takes the start
        long back = System.currentTimeMillis();
        startNode(4096);
        MicroserviceDeployment deployed = awaitDeployed(deployment.getId(), null);
        assertTrue(System.currentTimeMillis() - back < 15_000, "the microservice took more than a few seconds to follow its node back");

        assertEquals(1, vmManager.started.size());
        assertEquals(WorkloadStatus.RUNNING, await(workloads.findById(deployed.getWorkloadId())).getStatus());
        assertEquals(new DeploymentState(DeploymentStatusType.DEPLOYED, COMMIT), deployed.getState().getObserved());
        assertNull(deployed.getFailureMessage());
    }

    @Test
    public void aVmThatEndedWithItsNodeIsReplacedAtOnce() throws Exception {
        String projectId = "worker-node-lost";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String lost = awaitDeployed(deployment.getId(), null).getWorkloadId();

        // what the server records for a run whose node was deregistered
        await(workloads.endRunSync(lost, WorkloadRun.failed(WorkloadStatus.FAILED, new WorkloadFailure(WorkloadFailureType.NODE_LOST, "Node deregistered")),
                                   "node deregistered"));

        MicroserviceDeployment replaced = awaitDeployed(deployment.getId(), lost);
        assertNull(replaced.getRestartAt(), "a run the node lost says nothing of the service, so nothing waits");
        assertEquals(2, vmManager.started.size());
    }

    @Test
    public void aVmItsNodeIsRestartingAnswersTheIntentWithWhyAndWhenUntilItRunsAgain() throws Exception {
        String projectId = "worker-crash";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String crashed = awaitDeployed(deployment.getId(), null).getWorkloadId();

        // the process exited, and the node restarts the VM after its backoff
        long restartAt = System.currentTimeMillis() + 10_000;
        reportRestarting(crashed, 1, new WorkloadFailure(WorkloadFailureType.EXITED, null), restartAt);

        // the answer is written after the restart time
        MicroserviceDeployment waiting = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                    found -> found.getRestartAt() != null
                                                            && found.getState().getObserved().phase() == DeploymentStatusType.RESTARTING);
        assertEquals(restartAt, waiting.getRestartAt().getTime(), "the node's restart time: " + describe(waiting));
        assertEquals(DeploymentStatusType.RESTARTING, waiting.getState().getObserved().phase());
        assertTrue(waiting.getFailureMessage().contains("exited with code 1"), waiting.getFailureMessage());
        assertTrue(waiting.getFailureMessage().contains("restart 1"), waiting.getFailureMessage());
        assertEquals(crashed, waiting.getWorkloadId(), "the node restarts the same workload");
        assertEquals(1, vmManager.started.size(), "the server starts nothing of its own");

        // the restarted VM runs, which answers the intent again
        await(runAsNode(NODE_ID, () -> nodeOrchestration.reportWorkloadStatus(List.of(new WorkloadStatusReport()
                .setWorkloadId(crashed)
                .setStatus(WorkloadStatus.RUNNING)
                .setProcess(new WorkloadProcess(COMMIT, true, null, 0))
                .setRestartCount(1)
                .setUpdated(System.currentTimeMillis())))));
        MicroserviceDeployment running = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                    found -> found.getState().getObserved().phase() == DeploymentStatusType.DEPLOYED);
        assertEquals(new DeploymentState(DeploymentStatusType.DEPLOYED, COMMIT), running.getState().getObserved());
        assertNull(running.getRestartAt());
        assertNull(running.getFailureMessage());
        assertEquals(crashed, running.getWorkloadId());
    }

    @Test
    public void aMicroserviceWhoseImageCannotBePulledSaysWhy() throws Exception {
        String projectId = "worker-image-pull";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String workloadId = awaitDeployed(deployment.getId(), null).getWorkloadId();

        reportRestarting(workloadId, null, new WorkloadFailure(WorkloadFailureType.IMAGE_PULL, "pull access denied for acme/api"),
                         System.currentTimeMillis() + 10_000);

        MicroserviceDeployment waiting = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                    found -> found.getFailureMessage() != null
                                                            && found.getFailureMessage().contains("could not be pulled"));
        assertTrue(waiting.getFailureMessage().contains("pull access denied for acme/api"), waiting.getFailureMessage());
        assertNotNull(waiting.getRestartAt());
    }

    @Test
    public void aMicroserviceIsStartedWithTheSecretOfItsMachineWhichItsRecordDoesNotHold() throws Exception {
        String projectId = "worker-secrets";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        MicroserviceDeployment deployed = awaitDeployed(deployment.getId(), null);
        String workloadId = deployed.getWorkloadId();

        String secret = vmManager.startedWith.get(workloadId).get("KINOTIC_CLIENT_SECRET");
        assertNotNull(secret);
        assertNotEquals(Workload.REDACTED_SECRET_VALUE, secret);
        Workload stored = await(workloads.findById(workloadId));
        assertEquals(deployed.getMachineIdentityId(), stored.getEnvironment().get("KINOTIC_CLIENT_ID"));
        assertEquals(Map.of("KINOTIC_CLIENT_SECRET", Workload.REDACTED_SECRET_VALUE), stored.getSecrets(), "the record holds no secret");
        assertFalse(stored.getEnvironment().containsKey("KINOTIC_CLIENT_SECRET"));
    }

    @Test
    public void aMicroserviceWhoseNodeLostItsSecretsIsDeployedAgainWithANewSecret() throws Exception {
        String projectId = "worker-secrets-lost";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        MicroserviceDeployment deployed = awaitDeployed(deployment.getId(), null);
        String lost = deployed.getWorkloadId();
        String firstSecret = vmManager.startedWith.get(lost).get("KINOTIC_CLIENT_SECRET");

        // the node's host restarts, which takes its VMs and the memory its secrets were kept in
        vmManager.held.clear();
        vmManager.heldSecrets.clear();
        await(vmManager.pass());

        MicroserviceDeployment replaced = awaitDeployed(deployment.getId(), lost);
        assertNotEquals(lost, replaced.getWorkloadId(), describe(replaced));
        Workload ended = await(workloads.findById(lost));
        assertEquals(WorkloadStatus.FAILED, ended.getStatus());
        assertEquals(WorkloadFailureType.NODE_LOST, ended.getFailure().type());
        assertEquals(deployed.getMachineIdentityId(), replaced.getMachineIdentityId(), "the microservice keeps its machine");
        String secondSecret = vmManager.startedWith.get(replaced.getWorkloadId()).get("KINOTIC_CLIENT_SECRET");
        assertNotNull(secondSecret);
        assertNotEquals(firstSecret, secondSecret, "the secret the lost VM held is replaced");
    }

    @Test
    public void anOrphanedUiAnswersTheIntentAndKeepsServing() throws Exception {
        DeploymentState orphaned = new DeploymentState(DeploymentStatusType.ORPHANED, COMMIT);
        UiDeployment deployment = ui("worker-ui-orphaned", "site", orphaned);

        Requeue requeue = await(uiWorker.reconcile(deployment));

        assertEquals(Requeue.NONE, requeue);
        UiDeployment answered = await(uis.findById(deployment.getId()));
        assertEquals(orphaned, answered.getState().getObserved());
        assertTrue(answered.getState().isReconciled());
    }

    @Test
    public void aUiWhoseRemovalWasAskedForIsFinalizedByItsWorker() throws Exception {
        // its project was never deployed, so there is no node to delete files through: the record goes on its own
        UiDeployment deployment = ui("worker-ui-removed", "site", new DeploymentState(DeploymentStatusType.ORPHANED, COMMIT));

        await(uis.requestDeletion(deployment.getId(), "removeUiSite"));

        awaitGone(() -> uis.findById(deployment.getId()), "UI deployment " + deployment.getId());
    }

    @Test
    public void aProjectDeploymentWithoutChildrenIsFinalizedByItsWorker() throws Exception {
        String projectId = "worker-project-removed";
        projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        await(projectDependencies.saveSync(new ProjectDependencies().setId(projectId)
                                                                    .setOrganizationId(TEST_ORG_ID)
                                                                    .setApplicationId(TEST_APP_ID)
                                                                    .setDependencyHash("hash-1")
                                                                    .setPackages(List.of("pkg:npm/express@5.1.0"))
                                                                    .setDirect(List.of(0)),
                                           TEST_ORG_ID));
        Workload sync = await(workloads.saveSync(endedWorkload(new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, TEST_ORG_ID, projectId))));
        Workload ofAnother = await(workloads.saveSync(endedWorkload(new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, TEST_ORG_ID, projectId + "-other"))));
        String entryId = "worker-entry-" + suffix();
        await(serviceDirectory.upsertEntry(new ServiceDirectoryEntry().setId(entryId)
                                                                      .setOrganizationId(TEST_ORG_ID)
                                                                      .setApplicationId(TEST_APP_ID)
                                                                      .setProjectId(projectId)
                                                                      .setNamespace("org.example.reports")
                                                                      .setName("ReportService")
                                                                      .setVersion("1.0.0")
                                                                      .setZone(DomainUtil.applicationZone(TEST_ORG_ID, TEST_APP_ID))));

        await(projectDeployments.requestDeletion(projectId, TEST_ORG_ID, "deletion of project " + projectId));

        awaitGone(() -> projectDeployments.findById(projectId, TEST_ORG_ID), "project deployment " + projectId);
        assertNull(await(projectDependencies.findById(projectId, TEST_ORG_ID)), "the project's SBOM goes with its deployment");
        assertNull(await(workloads.findById(sync.getId())), "a workload the deployment made goes with it");
        try {
            assertNotNull(await(workloads.findById(ofAnother.getId())), "another deployment's workload stays");
        } finally {
            await(workloads.deleteById(ofAnother.getId()));
        }
        assertTrue(await(serviceDirectory.findEntriesScopedTo(TEST_ORG_ID, TEST_APP_ID, Pageable.create(0, 100, null)))
                           .getContent().stream().noneMatch(entry -> entryId.equals(entry.getId())),
                   "the project's service directory entries go with its deployment");
    }

    @Test
    public void aProjectDeploymentTakesItsChildrenWithIt() throws Exception {
        String projectId = "worker-project-children";
        projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        MicroserviceDeployment child = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        UiDeployment site = ui(projectId, "site", new DeploymentState(DeploymentStatusType.ORPHANED, COMMIT));

        await(projectDeployments.requestDeletion(projectId, TEST_ORG_ID, "deletion of project " + projectId));

        // bottom-up: the children's removal is asked for and their workers carry it out, then the record goes
        awaitGone(() -> microservices.findById(child.getId()), "microservice deployment " + child.getId());
        awaitGone(() -> uis.findById(site.getId()), "UI deployment " + site.getId());
        awaitGone(() -> projectDeployments.findById(projectId, TEST_ORG_ID), "project deployment " + projectId);
    }

    @Test
    public void aDeployingProjectIsLeftDeployingWhileItsRunExecutes() throws Exception {
        String projectId = "worker-project-run-executing";
        JobRun run = deploying(projectId);

        assertEquals(Requeue.NONE, await(projectWorker.reconcile(await(projectDeployments.findById(projectId, TEST_ORG_ID)))));

        ProjectDeployment deployment = await(projectDeployments.findById(projectId, TEST_ORG_ID));
        assertEquals(DeploymentStatusType.DEPLOYING, deployment.getState().getObserved().phase());
        assertEquals(run.getId(), deployment.getLastJobRunId());
    }

    @Test
    public void aDeployingProjectReportsTheCommitOfItsCompletedRun() throws Exception {
        String projectId = "worker-project-run-completed";
        JobRun run = deploying(projectId);

        await(jobRuns.recordOutcome(run.getId(), ExecutionStatus.COMPLETED, null, new Date(), "test"));

        ProjectDeployment deployment = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                                  found -> found.getState().getObserved().phase() != DeploymentStatusType.DEPLOYING);
        assertEquals(new DeploymentState(DeploymentStatusType.RUNNING, COMMIT), deployment.getState().getObserved());
        assertEquals(deployment.getState().getGeneration(), deployment.getState().getObservedGeneration());
        assertNull(deployment.getFailureMessage());
        assertEquals(run.getId(), deployment.getLastJobRunId());
    }

    @Test
    public void aDeployingProjectReportsTheFailureOfItsFailedRun() throws Exception {
        String projectId = "worker-project-run-failed";
        JobRun run = deploying(projectId);

        await(jobRuns.recordOutcome(run.getId(), ExecutionStatus.FAILED, "java.lang.IllegalStateException: the build failed", new Date(), "test"));

        ProjectDeployment deployment = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                                  found -> found.getState().getObserved().phase() != DeploymentStatusType.DEPLOYING);
        // no commit was live before the run, and none is after it
        assertEquals(new DeploymentState(DeploymentStatusType.FAILED, null), deployment.getState().getObserved());
        assertEquals("java.lang.IllegalStateException: the build failed", deployment.getFailureMessage());
        // the failed intent is answered, so it waits for the next push
        assertEquals(deployment.getState().getGeneration(), deployment.getState().getObservedGeneration());
        assertEquals(run.getId(), deployment.getLastJobRunId());
    }

    @Test
    public void aDeployingProjectWhoseRunEndedWithItsNodeIsDeployedByANewRun() throws Exception {
        String projectId = "worker-project-run-abandoned";
        JobRun abandoned = deploying(projectId);
        await(projects.createSync(project(projectId), TEST_ORG_ID));

        // what the membership watch of another node writes when the node executing the run leaves
        await(jobRuns.recordAbandoned(abandoned.getId(),
                                      new StatusCondition(StatusConditionType.SERVER_NODE_LEFT,
                                                          "Node " + RUN_NODE_ID + " left the cluster while the run was live",
                                                          new Date()),
                                      "cluster membership"));

        ProjectDeployment restarted = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                                 found -> !abandoned.getId().equals(found.getLastJobRunId()));
        assertFalse(abandoned.getId().equals(restarted.getLastJobRunId()), "the worker never started a new run");
        jobRunIds.add(restarted.getLastJobRunId());
        // the deployment names the run before the run is started, which is what records it
        JobRun next = awaitUntil(() -> jobRuns.findRun(restarted.getLastJobRunId()), found -> true);
        assertNotNull(next, "the run the deployment names was never recorded");
        assertEquals(new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, TEST_ORG_ID, projectId), next.getState().getParent());

        // no node is registered, so the new run fails, and its end reaches the deployment through the master
        ProjectDeployment failed = awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                                              found -> found.getState().getObserved().phase() == DeploymentStatusType.FAILED);
        assertEquals(DeploymentStatusType.FAILED, failed.getState().getObserved().phase());
        assertNotNull(failed.getFailureMessage());
        assertEquals(ExecutionStatus.FAILED, await(jobRuns.findRun(restarted.getLastJobRunId())).getStatus());
    }

    /**
     * A deployment the worker has started a run for, with no project behind it: the run executing as
     * the job service records it, made by the deployment, which names it and reports DEPLOYING for
     * the intent of {@link #COMMIT}, whose artifacts the run's sync has reported.
     */
    private JobRun deploying(String projectId) throws Exception {
        ProjectDeployment deployment = projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        JobRun run = new JobRun().setId(UUID.randomUUID().toString())
                                 .setName("project-deploy-" + projectId)
                                 .setOrganizationId(TEST_ORG_ID)
                                 .setApplicationId(TEST_APP_ID)
                                 .setProjectId(projectId)
                                 .setNodeId(RUN_NODE_ID)
                                 .setStarted(new Date());
        run.getState().setParent(new WatchedParent(WatchedType.PROJECT_DEPLOYMENT, TEST_ORG_ID, projectId));
        jobRunIds.add(run.getId());
        await(jobRuns.saveSync(run));
        await(projectDeployments.recordArtifacts(projectId, TEST_ORG_ID, new ProjectArtifacts(COMMIT, List.of(), List.of(), null), false));
        await(projectDeployments.recordJobRun(projectId, TEST_ORG_ID, run.getId()));
        await(projectDeployments.reportObserved(projectId, TEST_ORG_ID, new DeploymentState(DeploymentStatusType.DEPLOYING, null),
                                                deployment.getState().getGeneration(), "deploy job " + run.getId()));
        return run;
    }

    /**
     * A project with a node to deploy to, served by a stub vm-manager, and the artifacts of {@link #COMMIT}
     * with one microservice, {@code api}: everything the microservice worker needs to run a VM.
     */
    private void deployable(String projectId) throws Exception {
        deployable(projectId, 4096);
    }

    /** As {@link #deployable(String)}, on a node with the given memory. */
    private void deployable(String projectId, int nodeMemoryMb) throws Exception {
        startNode(nodeMemoryMb);
        deployableProject(projectId);
    }

    /** Registers the node {@link #NODE_ID} with the given memory, served by a stub vm-manager. */
    private void startNode(int memoryMb) throws Exception {
        vmManager = new StubVmManager(NODE_ID, nodeOrchestration, vertx, securityContext);
        vmManager.commitSha = COMMIT;
        await(serviceRegistry.register(NodeFixtures.vmManagerAddress(NODE_ID), VmManager.class, vmManager));
        registerNode(memoryMb);
    }

    /**
     * A project deployed to the node {@link #NODE_ID}, whether or not it is registered, with the
     * artifacts of {@link #COMMIT} and one microservice, {@code api}.
     */
    private void deployableProject(String projectId) throws Exception {
        projectIds.add(projectId);
        await(projects.createSync(project(projectId), TEST_ORG_ID));
        projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        await(projectDeployments.recordTarget(projectId, TEST_ORG_ID, new DeployTarget(NODE_ID, "/srv/" + projectId, null, null, null)));
        await(projectDeployments.recordArtifacts(projectId, TEST_ORG_ID,
                                                 new ProjectArtifacts(COMMIT, List.of(new MicroserviceArtifact("api", "services/api", "index.ts", List.of())), List.of(), null),
                                                 false));
    }

    /** A project whose push of {@link #NEXT_COMMIT} was refused because its node has no room for the sync VM. */
    private ProjectDeployment refusedForRoom(String projectId) throws Exception {
        // room for a microservice's VM, and not for the sync VM
        deployable(projectId, 768);
        // the project has no repository yet, so the run its record started has failed
        awaitRunEnded(projectId);
        withRepository(projectId);
        projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, NEXT_COMMIT));

        ProjectDeployment ret = awaitRunEnded(projectId);
        jobRunIds.add(ret.getLastJobRunId());
        assertEquals(DeploymentStatusType.FAILED, ret.getState().getObserved().phase());
        assertTrue(StatusConditions.has(ret.getState().getConditions(), StatusConditionType.NO_ROOM), ret.getFailureMessage());
        return ret;
    }

    private static WorkloadProcessEnd ended(int exitCode) {
        return new WorkloadProcessEnd(WorkloadProcessEndType.EXITED, exitCode, "error: the database refused the connection");
    }

    /** The mark for room among the conditions was set longer ago than a project waits for its own node. */
    private static void waitingSince(List<StatusCondition> conditions) {
        conditions.replaceAll(condition -> condition.type() == StatusConditionType.NO_ROOM
                ? new StatusCondition(condition.type(), condition.message(), fourMinutesAgo())
                : condition);
    }

    private static Date fourMinutesAgo() {
        return Date.from(Instant.now().minus(Duration.ofMinutes(4)));
    }

    /** The node registers, again when it already has, with the given memory. */
    private void registerNode(int memoryMb) throws Exception {
        registerNode(NODE_ID, memoryMb);
    }

    private void registerNode(String nodeId, int memoryMb) throws Exception {
        await(runAsNode(nodeId, () -> nodeOrchestration.registerNode(NodeFixtures.registration(nodeId, 4, memoryMb, 10240))));
    }

    /** A second node with room for a project, served by a stub vm-manager of its own. */
    private void otherNode() throws Exception {
        otherVmManager = new StubVmManager(OTHER_NODE_ID, nodeOrchestration, vertx, securityContext);
        otherVmManager.commitSha = COMMIT;
        await(serviceRegistry.register(NodeFixtures.vmManagerAddress(OTHER_NODE_ID), VmManager.class, otherVmManager));
        registerNode(OTHER_NODE_ID, 4096);
    }

    /** {@link #NODE_ID} was last heard half an hour ago, and its silence was noticed at the given time. */
    private void silentSince(Instant noticed) throws Exception {
        VmNode node = await(nodes.findById(NODE_ID));
        node.setLastSeen(Date.from(Instant.now().minus(Duration.ofMinutes(30))));
        node.getState().setConditions(new ArrayList<>(List.of(
                new StatusCondition(StatusConditionType.NODE_UNREACHABLE, "Node " + NODE_ID + " missed its heartbeat", Date.from(noticed)))));
        node.getState().setReconciled(false);
        await(nodes.saveSync(node));
        await(nodeWorker.reconcile(await(nodes.findById(NODE_ID))));
    }

    private void removeNode(String nodeId) throws Exception {
        await(serviceRegistry.unregister(NodeFixtures.vmManagerAddress(nodeId)));
        for (Workload workload : await(workloads.findAllForNode(nodeId, Pageable.create(0, 100, null))).getContent()) {
            await(workloads.deleteById(workload.getId()));
        }
        await(nodes.deleteByIdSync(nodeId));
        await(systemAlerts.clear(AlertType.PLACEMENT_REFUSED, nodeId));
    }

    /** Gives the project a repository, without which its deployment runs fail. */
    private void withRepository(String projectId) throws Exception {
        Project project = await(projects.findById(projectId, TEST_ORG_ID));
        project.setRepoHost(RepoHostType.GITEA);
        project.setRepoFullName("kinotic-test/" + projectId);
        await(projects.saveSync(project, TEST_ORG_ID));
    }

    private static Project project(String projectId) {
        Project project = new Project();
        project.setId(projectId);
        project.setOrganizationId(TEST_ORG_ID);
        project.setApplicationId(TEST_APP_ID);
        project.setName(projectId);
        return project;
    }

    /**
     * Records the artifacts of the given commit as its one microservice, {@code api}, allowed the given
     * hosts, and brings the node's checkout to it, as the commit's sync does.
     */
    private void recordApi(String projectId, String commitSha, List<String> allowedHosts) throws Exception {
        await(projectDeployments.recordArtifacts(projectId, TEST_ORG_ID,
                                                 new ProjectArtifacts(commitSha, List.of(new MicroserviceArtifact("api", "services/api", "index.ts", allowedHosts)), List.of(), null),
                                                 false));
        await(vmManager.load(commitSha));
    }

    /**
     * Waits for the master's worker to report the microservice deployed with a VM other than the given
     * one, and for that VM to be running.
     */
    private MicroserviceDeployment awaitDeployed(String id, String previousWorkloadId) throws Exception {
        MicroserviceDeployment named = awaitUntil(() -> microservices.findById(id),
                                                  deployment -> deployment.getState().getObserved() != null
                                                          && deployment.getState().getObserved().phase() == DeploymentStatusType.DEPLOYED
                                                          && deployment.getWorkloadId() != null
                                                          && !deployment.getWorkloadId().equals(previousWorkloadId));
        assertNotNull(named, "microservice " + id + " is gone");
        assertNotNull(named.getWorkloadId(), "the worker never deployed microservice " + id + ": " + describe(named));
        // a replacement is named on the deployment before its start, while the earlier answer still stands
        Workload running = awaitUntil(() -> workloads.findById(named.getWorkloadId()),
                                      workload -> workload.getStatus() == WorkloadStatus.RUNNING);
        assertNotNull(running, "workload " + named.getWorkloadId() + " of microservice " + id + " is gone");
        assertEquals(WorkloadStatus.RUNNING, running.getStatus(), "the VM of microservice " + id + " never started: " + describe(named));
        // a VM that runs is deployed only once its process is up
        return awaitPhase(id, DeploymentStatusType.DEPLOYED);
    }

    /** Waits for the master's worker to answer the given generation of the microservice's intent. */
    private MicroserviceDeployment awaitAnswered(String id, long generation) throws Exception {
        MicroserviceDeployment ret = awaitUntil(() -> microservices.findById(id),
                                                deployment -> deployment.getState().getObservedGeneration() >= generation);
        assertNotNull(ret, "microservice " + id + " is gone");
        assertTrue(ret.getState().getObservedGeneration() >= generation,
                   "the worker never answered generation " + generation + " of microservice " + id + ": " + describe(ret));
        return ret;
    }

    /** Waits for the project's worker to report how the run of its latest intent ended. */
    private ProjectDeployment awaitRunEnded(String projectId) throws Exception {
        return awaitUntil(() -> projectDeployments.findById(projectId, TEST_ORG_ID),
                          deployment -> deployment.getState().getObservedGeneration() >= deployment.getState().getGeneration()
                                  && deployment.getState().getObserved().phase() != DeploymentStatusType.DEPLOYING,
                          60_000);
    }

    private static String describe(MicroserviceDeployment deployment) {
        return "generation " + deployment.getState().getGeneration() + " observed " + deployment.getState().getObservedGeneration()
                + " as " + deployment.getState().getObserved() + ", workload " + deployment.getWorkloadId()
                + ", failure " + deployment.getFailureMessage();
    }

    /** The node reports the workload's run ended and when it starts the VM again. */
    private void reportRestarting(String workloadId, Integer exitCode, WorkloadFailure failure, long restartAt) throws Exception {
        await(runAsNode(NODE_ID, () -> nodeOrchestration.reportWorkloadStatus(List.of(new WorkloadStatusReport()
                .setWorkloadId(workloadId)
                .setStatus(WorkloadStatus.RESTARTING)
                .setExitCode(exitCode)
                .setFailure(failure)
                .setRestartAt(restartAt)
                .setUpdated(System.currentTimeMillis())))));
    }

    /** Waits for the master's worker to report the microservice in the given phase. */
    private MicroserviceDeployment awaitPhase(String id, DeploymentStatusType phase) throws Exception {
        MicroserviceDeployment ret = awaitUntil(() -> microservices.findById(id),
                                                found -> found.getState().getObserved() != null
                                                        && found.getState().getObserved().phase() == phase);
        assertEquals(phase, ret.getState().getObserved().phase(), describe(ret));
        return ret;
    }

    // The master ticks every two seconds; a deploy is a start on the stub node and a few writes
    private static <T> T awaitUntil(Supplier<Future<T>> read, Predicate<T> condition) throws Exception {
        return awaitUntil(read, condition, 30_000);
    }

    private static <T> T awaitUntil(Supplier<Future<T>> read, Predicate<T> condition, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        T ret = await(read.get());
        while ((ret == null || !condition.test(ret)) && System.currentTimeMillis() < deadline) {
            Thread.sleep(250);
            ret = await(read.get());
        }
        return ret;
    }

    private MicroserviceDeployment microservice(String projectId, String name, DeploymentState desired) throws Exception {
        // the id the deploy job gives it
        String id = TEST_ORG_ID + "--" + projectId + ":" + name;
        MicroserviceDeployment upsert = new MicroserviceDeployment().setId(id)
                                                                    .setOrganizationId(TEST_ORG_ID)
                                                                    .setApplicationId(TEST_APP_ID)
                                                                    .setProjectId(projectId)
                                                                    .setName(name)
                                                                    .setCreated(new Date())
                                                                    .setUpdated(new Date());
        microserviceIds.add(id);
        MicroserviceDeployment deployment = await(microservices.updateDesired(id, desired, upsert, "push of " + desired.commitSha()));
        assertNotNull(deployment);
        return deployment;
    }

    private UiDeployment ui(String projectId, String name, DeploymentState desired) throws Exception {
        String id = projectId + "-" + name;
        UiDeployment upsert = new UiDeployment().setId(id)
                                                .setOrganizationId(TEST_ORG_ID)
                                                .setApplicationId(TEST_APP_ID)
                                                .setProjectId(projectId)
                                                .setName(name)
                                                .setCreated(new Date())
                                                .setUpdated(new Date());
        uiIds.add(id);
        UiDeployment deployment = await(uis.updateDesired(id, desired, upsert, "push of " + desired.commitSha()));
        assertNotNull(deployment);
        return deployment;
    }

    private ProjectDeployment projectDeployment(String projectId, DeploymentState desired) throws Exception {
        ProjectDeployment upsert = new ProjectDeployment().setId(projectId)
                                                          .setOrganizationId(TEST_ORG_ID)
                                                          .setApplicationId(TEST_APP_ID)
                                                          .setCreated(new Date())
                                                          .setUpdated(new Date());
        projectIds.add(projectId);
        ProjectDeployment deployment = await(projectDeployments.updateDesired(projectId, TEST_ORG_ID, desired, upsert, "push of " + desired.commitSha()));
        assertNotNull(deployment);
        return deployment;
    }

    private static Workload endedWorkload(WatchedParent madeBy) {
        Workload workload = new Workload("worker-ended-" + suffix(), "alpine:latest");
        workload.setOrganizationId(TEST_ORG_ID);
        workload.setApplicationId(TEST_APP_ID);
        workload.setStatus(WorkloadStatus.STOPPED);
        workload.getState().setParent(madeBy);
        return workload;
    }

    /** Waits for the master to call the record's worker for its removal and the worker to delete it. */
    private static <T> void awaitGone(Supplier<Future<T>> read, String what) throws Exception {
        long deadline = System.currentTimeMillis() + 30_000;
        while (await(read.get()) != null && System.currentTimeMillis() < deadline) {
            Thread.sleep(250);
        }
        Assertions.assertNull(await(read.get()), what + " should have been finalized by its worker");
    }
}
