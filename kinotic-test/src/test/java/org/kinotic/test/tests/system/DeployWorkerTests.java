package org.kinotic.test.tests.system;

import io.vertx.core.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.kinotic.core.api.ServiceRegistry;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.Requeue;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.repositories.ServiceDirectoryEntryRepository;
import org.kinotic.domain.api.services.OrganizationService;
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
 * does with a restart, and what the project worker reports once its deployment run has ended. A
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
    private OrganizationService organizationService;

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
    public void aDeactivatedOrganizationsMicroserviceIsSuspendedUntilItIsReactivated() throws Exception {
        Organization organization = await(organizationService.create(new Organization().setName("worker-deactivated-" + suffix())));
        await(organizationService.deactivate(organization.getId()));
        String id = "worker-deactivated-api-" + suffix();
        microserviceIds.add(id);
        DeploymentState desired = new DeploymentState(DeploymentStatusType.RUNNING, COMMIT);
        MicroserviceDeployment deployment = await(microservices.updateDesired(id, desired,
                                                                              new MicroserviceDeployment().setId(id)
                                                                                                          .setOrganizationId(organization.getId())
                                                                                                          .setApplicationId(TEST_APP_ID)
                                                                                                          .setProjectId("worker-deactivated")
                                                                                                          .setName("api")
                                                                                                          .setCreated(new Date())
                                                                                                          .setUpdated(new Date()),
                                                                              "push of " + COMMIT));

        assertEquals(Requeue.NONE, await(microserviceWorker.reconcile(deployment)));
        MicroserviceDeployment suspended = await(microservices.findById(id));
        assertEquals(DeploymentStatusType.SUSPENDED, suspended.getState().getObserved().phase());

        await(organizationService.reactivate(organization.getId()));
        await(microserviceWorker.reconcile(await(microservices.findById(id))));
        MicroserviceDeployment reactivated = await(microservices.findById(id));
        assertEquals(DeploymentStatusType.FAILED, reactivated.getState().getObserved().phase(), "deploying again, to a project never deployed");
        assertTrue(reactivated.getFailureMessage().contains("no deployment target"), reactivated.getFailureMessage());
    }

    @Test
    public void aRemovedMicroserviceWhoseVmWillNotStopHasItDestroyed() throws Exception {
        String projectId = "worker-removed-refused";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String running = awaitDeployed(deployment.getId(), null).getWorkloadId();
        vmManager.failStopWith = new IllegalStateException("the VM did not shut down");

        await(microservices.requestDeletion(deployment.getId(), "removeMicroservice"));

        awaitGone(() -> microservices.findById(deployment.getId()), "microservice deployment " + deployment.getId());
        assertEquals(List.of(running), vmManager.destroyed);
        assertNull(await(workloads.findById(running)), "the destroyed run goes with the deployment");
    }

    @Test
    public void aMicroserviceOnANodeThatIsGoneIsRemoved() throws Exception {
        String projectId = "worker-removed-node-gone";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        awaitDeployed(deployment.getId(), null);
        await(serviceRegistry.unregister(NodeFixtures.vmManagerAddress(NODE_ID)));

        await(microservices.requestDeletion(deployment.getId(), "removeMicroservice"));

        awaitGone(() -> microservices.findById(deployment.getId()), "microservice deployment " + deployment.getId());
        await(serviceRegistry.register(NodeFixtures.vmManagerAddress(NODE_ID), VmManager.class, vmManager));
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
                                    .onSuccess(v -> vmManager.completeRun(WorkloadStatus.STOPPED, 0));
        String added = TEST_ORG_ID + "--" + projectId + ":billing";
        microserviceIds.add(added);
        vmManager.failStopWith = new IllegalStateException("the VM did not shut down");
        vmManager.failDestroyWith = new IllegalStateException("the VM could not be destroyed");

        projectDeployment(projectId, new DeploymentState(DeploymentStatusType.RUNNING, NEXT_COMMIT));

        awaitDeployed(added, null);
        assertNotNull(await(microservices.findById(dropped.getId())), "a removal its node refuses holds up no other microservice");
        vmManager.failStopWith = null;
        vmManager.failDestroyWith = null;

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

        // the stop ends the run, its end brings the worker back, and a run that ended without failing is
        // replaced with no backoff
        MicroserviceDeployment replaced = awaitDeployed(deployment.getId(), firstRun);
        assertEquals(2, vmManager.started.size(), "a fresh VM took the place of the one stopped");
        assertNull(replaced.getRestartAt(), "a stop is not a failure, so nothing waits");
        assertEquals(WorkloadStatus.STOPPED, await(workloads.findById(firstRun)).getStatus());
        assertEquals(WorkloadStatus.RUNNING, await(workloads.findById(replaced.getWorkloadId())).getStatus());
        assertEquals(4 - ProjectWorkloadSizes.RUNTIME_CPUS, await(nodes.findById(NODE_ID)).getFreeCpus(), "one VM's room is held");
    }

    @Test
    public void aMicroserviceWhoseVmCouldNotBeStartedIsStartedAgainAfterAWait() throws Exception {
        String projectId = "worker-start-refused";
        deployable(projectId);
        vmManager.failStartWith = new IllegalStateException("this node cannot pin a name to what it resolves to");
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        MicroserviceDeployment failed = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                   found -> found.getRestartAt() != null);
        assertEquals(DeploymentStatusType.FAILED, failed.getState().getObserved().phase(), describe(failed));
        assertTrue(failed.getFailureMessage().contains("cannot pin a name"), failed.getFailureMessage());
        long wait = failed.getRestartAt().getTime() - System.currentTimeMillis();
        assertTrue(wait > 20_000 && wait <= 30_000, "a refused start waits before the next, waited " + wait + "ms");

        // the refused run's end calls the worker at once, and the wait holds against it
        Thread.sleep(3_000);
        WatchedParent parent = new WatchedParent(WatchedType.MICROSERVICE_DEPLOYMENT, TEST_ORG_ID, deployment.getId());
        assertEquals(1L, await(workloads.countFailedFor(parent, 0L)), "a refused start is tried once per wait");

        vmManager.failStartWith = null;
        MicroserviceDeployment deployed = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                     found -> found.getState().getObserved().phase() == DeploymentStatusType.DEPLOYED,
                                                     60_000);
        assertEquals(DeploymentStatusType.DEPLOYED, deployed.getState().getObserved().phase(),
                     "the start refused earlier is tried again with no push or restart: " + describe(deployed));
        assertEquals(1, vmManager.started.size());
        assertNull(deployed.getFailureMessage());
        assertNull(deployed.getRestartAt());
    }

    @Test
    public void aNewMicroserviceWaitsForRoomBesideTwoDeploymentsAndARestartedOneUsesIt() throws Exception {
        String projectId = "worker-microservice-no-room";
        // room for the microservice, and not for two sync VMs beside it
        deployable(projectId, 2048);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        MicroserviceDeployment refused = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                    found -> found.getRestartAt() != null);
        assertEquals(DeploymentStatusType.FAILED, refused.getState().getObserved().phase(), describe(refused));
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
        registerNode(2048);
        vmManager = new StubVmManager();
        await(serviceRegistry.register(NodeFixtures.vmManagerAddress(NODE_ID), VmManager.class, vmManager));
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
        assertTrue(refused.getFailureMessage().contains("deployed again once there is room"), refused.getFailureMessage());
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
        assertFalse(otherVmManager.started.values().iterator().next().isDetached(), "nothing starts from the new checkout before its sync");
        assertEquals(WorkloadStatus.FAILED, await(workloads.findById(lost)).getStatus());

        // the node comes back with the VM it was running
        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of())));
        await(runAsNode(NODE_ID, () -> nodeOrchestration.reportWorkloadStatus(List.of(
                new WorkloadStatusReport().setWorkloadId(lost).setStatus(WorkloadStatus.RUNNING).setUpdated(System.currentTimeMillis())))));

        awaitUntil(() -> Future.succeededFuture(vmManager.destroyed), destroyed -> !destroyed.isEmpty());
        assertEquals(List.of(lost), vmManager.destroyed, "the microservice runs on another node now");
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
    public void aMicroserviceThatEndsEveryTimeWaitsAnHourOrForANewCommit() throws Exception {
        String projectId = "worker-crash-loop";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String crashed = awaitDeployed(deployment.getId(), null).getWorkloadId();

        // what the runner's supervisor exits with once it gives up on the microservice
        reportFailed(crashed, 70);

        MicroserviceDeployment failed = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                   found -> found.getRestartAt() != null);
        assertEquals(DeploymentStatusType.FAILED, failed.getState().getObserved().phase(), describe(failed));
        assertTrue(failed.getFailureMessage().contains("ends every time"), failed.getFailureMessage());
        long wait = failed.getRestartAt().getTime() - System.currentTimeMillis();
        assertTrue(wait > 3_500_000 && wait <= 3_600_000, "it is tried again in an hour, waits " + wait + "ms");
        assertNotNull(await(alerts.findById(AlertRepository.alertId(AlertType.MICROSERVICE_FAILING, deployment.getId()), TEST_ORG_ID)));

        recordApi(projectId, NEXT_COMMIT, List.of());
        microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, NEXT_COMMIT));

        MicroserviceDeployment fixed = awaitDeployed(deployment.getId(), crashed);
        assertEquals(NEXT_COMMIT, fixed.getState().getObserved().commitSha());
        assertNull(fixed.getFailureMessage());
        assertNull(fixed.getRestartAt());
        assertEquals(2, vmManager.started.size());
    }

    @Test
    public void deletingTheFailedRunKeepsAMicroserviceThatEndsEveryTimeWaiting() throws Exception {
        String projectId = "worker-crash-loop-swept";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String crashed = awaitDeployed(deployment.getId(), null).getWorkloadId();
        reportFailed(crashed, 70);
        awaitUntil(() -> microservices.findById(deployment.getId()), found -> found.getRestartAt() != null);

        await(workloads.deleteByIdSync(crashed));

        MicroserviceDeployment waiting = await(microservices.findById(deployment.getId()));
        assertNotEquals(Requeue.NONE, await(microserviceWorker.reconcile(waiting)), "the worker comes back when the wait ends");
        assertEquals(1, vmManager.started.size(), "the wait outlives the run that caused it");

        await(microservices.recordRestartWait(deployment.getId(), waiting.getFailureMessage(), new Date(System.currentTimeMillis() - 1000)));
        // a write to the record has the master call the worker, which the end of the hour does otherwise
        await(microservices.setCondition(deployment.getId(), new StatusCondition(StatusConditionType.NO_ROOM, "test", new Date()), "test"));

        awaitDeployed(deployment.getId(), crashed);
        assertEquals(2, vmManager.started.size(), "the same commit is tried again once the hour is over");
    }

    @Test
    public void aNewCommitIsNotBlamedForTheLateReportOfTheOldOnesEnd() throws Exception {
        String projectId = "worker-crash-loop-late";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String crashed = awaitDeployed(deployment.getId(), null).getWorkloadId();

        // the VM has given up on the old commit, but its record still says it runs when the new one is asked for
        recordApi(projectId, NEXT_COMMIT, List.of());
        microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, NEXT_COMMIT));
        awaitAnswered(deployment.getId(), 2);
        reportFailed(crashed, 70);

        MicroserviceDeployment waiting = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                    found -> found.getRestartAt() != null);
        long wait = waiting.getRestartAt().getTime() - System.currentTimeMillis();
        assertTrue(wait <= 30_000, "the new commit gets a VM of its own after the shortest wait, waits " + wait + "ms");
        assertEquals(DeploymentStatusType.DEPLOYED, waiting.getState().getObserved().phase(), describe(waiting));
    }

    @Test
    public void aMicroserviceThatEndsAfterALaterDeploymentFailedIsReportedFailed() throws Exception {
        String projectId = "worker-partial-deploy";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String running = awaitDeployed(deployment.getId(), null).getWorkloadId();

        // the run of the next commit reloaded the VM and failed before it asked for the microservice
        recordApi(projectId, NEXT_COMMIT, List.of());
        ProjectDeployment project = await(projectDeployments.find(projectId, TEST_ORG_ID));
        await(projectDeployments.reportObserved(projectId, TEST_ORG_ID, new DeploymentState(DeploymentStatusType.FAILED, COMMIT),
                                                project.getState().getGeneration(), "test"));
        reportFailed(running, 70);

        MicroserviceDeployment failed = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                   found -> found.getState().getObserved().phase() == DeploymentStatusType.FAILED);
        assertEquals(DeploymentStatusType.FAILED, failed.getState().getObserved().phase(), describe(failed));
        assertTrue(failed.getFailureMessage().contains("last deployment failed"), failed.getFailureMessage());
        assertNotNull(await(alerts.findById(AlertRepository.alertId(AlertType.MICROSERVICE_FAILING, deployment.getId()), TEST_ORG_ID)));
    }

    @Test
    public void aMicroserviceWhoseVmWasKilledIsStartedAgainAfterAWait() throws Exception {
        String projectId = "worker-vm-killed";
        deployable(projectId);
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));
        String killed = awaitDeployed(deployment.getId(), null).getWorkloadId();

        reportFailed(killed, 137);

        MicroserviceDeployment waiting = awaitUntil(() -> microservices.findById(deployment.getId()),
                                                    found -> found.getRestartAt() != null);
        assertNotNull(waiting.getRestartAt(), "a VM that failed by itself waits to be started again: " + describe(waiting));
        assertTrue(waiting.getFailureMessage().contains("exited with code 137"), waiting.getFailureMessage());
    }

    @Test
    public void aMicroserviceVmMayReachTheHostsItDeclares() throws Exception {
        String projectId = "worker-egress";
        deployable(projectId);
        recordApi(projectId, COMMIT, List.of("api.stripe.com"));
        MicroserviceDeployment deployment = microservice(projectId, "api", new DeploymentState(DeploymentStatusType.RUNNING, COMMIT));

        MicroserviceDeployment deployed = awaitDeployed(deployment.getId(), null);

        assertEquals(List.of("api.stripe.com"), deployed.getAllowedHosts());
        Workload started = vmManager.started.get(deployed.getWorkloadId());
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
                     vmManager.started.get(replaced.getWorkloadId()).getNetwork().getPublicHosts());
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
    public void aDeactivatedOrganizationsSiteIsSuspendedUntilItIsReactivated() throws Exception {
        Organization organization = await(organizationService.create(new Organization().setName("worker-ui-deactivated-" + suffix())));
        await(organizationService.deactivate(organization.getId()));
        String id = "worker-ui-deactivated-site-" + suffix();
        uiIds.add(id);
        DeploymentState orphaned = new DeploymentState(DeploymentStatusType.ORPHANED, COMMIT);
        UiDeployment deployment = await(uis.updateDesired(id, orphaned,
                                                          new UiDeployment().setId(id)
                                                                            .setOrganizationId(organization.getId())
                                                                            .setApplicationId(TEST_APP_ID)
                                                                            .setProjectId("worker-ui-deactivated")
                                                                            .setName("site")
                                                                            .setCreated(new Date())
                                                                            .setUpdated(new Date()),
                                                          "push of " + COMMIT));

        assertEquals(Requeue.NONE, await(uiWorker.reconcile(deployment)));
        UiDeployment suspended = await(uis.findById(id));
        assertEquals(new DeploymentState(DeploymentStatusType.SUSPENDED, null), suspended.getState().getObserved());

        await(organizationService.reactivate(organization.getId()));
        await(uis.renewDesired(id, "organization reactivated"));
        assertEquals(Requeue.NONE, await(uiWorker.reconcile(await(uis.findById(id)))));
        assertEquals(orphaned, await(uis.findById(id)).getState().getObserved(), "served again, as the commit left it");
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
        registerNode(nodeMemoryMb);
        vmManager = new StubVmManager();
        await(serviceRegistry.register(NodeFixtures.vmManagerAddress(NODE_ID), VmManager.class, vmManager));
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

    /** The node registers, again when it already has, with the given memory. */
    private void registerNode(int memoryMb) throws Exception {
        registerNode(NODE_ID, memoryMb);
    }

    private void registerNode(String nodeId, int memoryMb) throws Exception {
        await(runAsNode(nodeId, () -> nodeOrchestration.registerNode(NodeFixtures.registration(nodeId, 4, memoryMb, 10240))));
    }

    /** A second node with room for a project, served by a stub vm-manager of its own. */
    private void otherNode() throws Exception {
        otherVmManager = new StubVmManager();
        await(serviceRegistry.register(NodeFixtures.vmManagerAddress(OTHER_NODE_ID), VmManager.class, otherVmManager));
        registerNode(OTHER_NODE_ID, 4096);
    }

    /** {@link #NODE_ID} was last heard half an hour ago, and its silence was noticed at the given time. */
    private void silentSince(Instant noticed) throws Exception {
        VmNode node = await(nodes.findById(NODE_ID));
        node.setLastSeen(Date.from(Instant.now().minus(Duration.ofMinutes(30))));
        node.getState().setConditions(new ArrayList<>(List.of(
                new StatusCondition(StatusConditionType.NODE_UNREACHABLE, "Node " + NODE_ID + " missed its heartbeat", Date.from(noticed)))));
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

    /** The node reports that the workload's run failed with the given exit code. */
    private void reportFailed(String workloadId, int exitCode) throws Exception {
        WorkloadStatusReport report = new WorkloadStatusReport().setWorkloadId(workloadId)
                                                                .setStatus(WorkloadStatus.FAILED)
                                                                .setExitCode(exitCode)
                                                                .setUpdated(System.currentTimeMillis() + 1000);
        await(runAsNode(NODE_ID, () -> nodeOrchestration.reportWorkloadStatus(List.of(report))));
    }

    /** Records the artifacts of the given commit as its one microservice, {@code api}, allowed the given hosts. */
    private void recordApi(String projectId, String commitSha, List<String> allowedHosts) throws Exception {
        await(projectDeployments.recordArtifacts(projectId, TEST_ORG_ID,
                                                 new ProjectArtifacts(commitSha, List.of(new MicroserviceArtifact("api", "services/api", "index.ts", allowedHosts)), List.of(), null),
                                                 false));
    }

    /** Waits for the master's worker to report the microservice deployed with a VM other than the given one. */
    private MicroserviceDeployment awaitDeployed(String id, String previousWorkloadId) throws Exception {
        MicroserviceDeployment ret = awaitUntil(() -> microservices.findById(id),
                                                deployment -> deployment.getState().getObserved() != null
                                                        && deployment.getState().getObserved().phase() == DeploymentStatusType.DEPLOYED
                                                        && deployment.getWorkloadId() != null
                                                        && !deployment.getWorkloadId().equals(previousWorkloadId));
        assertNotNull(ret, "microservice " + id + " is gone");
        assertNotNull(ret.getWorkloadId(), "the worker never deployed microservice " + id + ": " + describe(ret));
        return ret;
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
