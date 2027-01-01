package org.kinotic.test.tests.system;

import org.kinotic.system.api.services.SystemAlertService;
import org.kinotic.system.api.model.workload.VmNodeRegistration;
import org.kinotic.domain.api.model.security.participant.DefaultSystemParticipant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.core.api.exceptions.AuthorizationException;
import io.vertx.core.Future;
import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.ServiceRegistry;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.Requeue;
import org.kinotic.domain.api.model.StatusCondition;
import org.kinotic.domain.api.model.StatusConditionType;
import org.kinotic.domain.api.model.StatusConditions;
import org.kinotic.domain.api.services.Reconciler;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.PlacementRefusedAlert;
import org.kinotic.management.api.repositories.SystemAlertRepository;
import org.kinotic.management.api.model.alert.PlacementRequest;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadFailure;
import org.kinotic.management.api.model.workload.WorkloadFailureType;
import org.kinotic.management.api.model.workload.WorkloadRun;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.system.api.config.KinoticSystemApiProperties;
import org.kinotic.system.api.model.workload.VmNode;
import org.kinotic.system.api.model.workload.VmNodeState;
import org.kinotic.system.api.model.workload.VmNodeStatusType;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.system.api.services.workload.WorkloadOrchestrationService;
import org.kinotic.system.api.model.workload.WorkloadStatusReport;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.system.NodeFixtures;
import org.kinotic.test.support.system.StubVmManager;
import org.kinotic.test.support.system.VmManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Workload orchestration end to end: the real orchestration services, the scripted writes against
 * Elasticsearch, and a stand-in node agent at each node's address, which the server nudges over the
 * platform's RPC and which reads its assigned workloads and reports on them as its node's machine. A
 * test runs the node's pass itself where it asserts what follows it, as the node's heartbeat does.
 * The node's worker is called directly where the test asserts its answer, as the reconcile master
 * calls it; where the outcome is a deletion, the master running in this context is left to finalize
 * it and the test waits for the record to go.
 */
@SpringBootTest
public class WorkloadOrchestrationTests extends KinoticTestBase {

    private static final String NODE_ID = "node-1";
    private static final String OTHER_NODE_ID = "node-2";
    private static final String WORKLOAD_INDEX = "kinotic_workload";
    private static final VmNodeState ONLINE = new VmNodeState(VmNodeStatusType.ONLINE);
    private static final VmNodeState DRAINING = new VmNodeState(VmNodeStatusType.DRAINING);
    private static final long DEFAULT_HEARTBEAT_TIMEOUT_SECONDS = 90;

    @Autowired
    private WorkloadOrchestrationService orchestration;

    @Autowired
    private VmNodeOrchestrationService nodeOrchestration;

    @Autowired
    private Reconciler<VmNode> nodeWorker;

    @Autowired
    private ElasticsearchAsyncClient elasticsearch;

    @Autowired
    private WorkloadRepository workloads;

    @Autowired
    private VmNodeRepository nodes;

    @Autowired
    private ServiceRegistry serviceRegistry;

    @Autowired
    private KinoticSystemApiProperties properties;

    @Autowired
    private SystemAlertService systemAlerts;

    @Autowired
    private SystemAlertRepository systemAlertRepository;

    private final Map<String, StubVmManager> vmManagers = new HashMap<>();
    private StubVmManager vmManager;

    @BeforeEach
    public void setUp() throws Exception {
        registered(NODE_ID, 4, 4096, 10240);
        vmManager = vmManager(NODE_ID);
    }

    @AfterEach
    public void tearDown() throws Exception {
        properties.getSystemApi().getVmNode().setHeartbeatTimeoutSeconds(DEFAULT_HEARTBEAT_TIMEOUT_SECONDS);
        for (String nodeId : List.copyOf(vmManagers.keySet())) {
            unregisterVmManager(nodeId);
        }
        for (String nodeId : List.of(NODE_ID, OTHER_NODE_ID)) {
            for (Workload workload : await(workloads.findAllForNode(nodeId, Pageable.create(0, 500, null))).getContent()) {
                await(workloads.deleteById(workload.getId()));
            }
            if (await(nodes.findById(nodeId)) != null) {
                await(nodes.deleteByIdSync(nodeId));
            }
        }
        await(workloads.syncIndex());
        for (String nodeId : Arrays.asList(null, NODE_ID, OTHER_NODE_ID)) {
            await(systemAlertRepository.clear(AlertType.PLACEMENT_REFUSED, nodeId));
        }
    }

    @Test
    public void refusedPlacementRaisesASystemAlertUntilItsRoomIsThere() throws Exception {
        assertThrows(Exception.class, () -> call(() -> orchestration.deployWorkload(newWorkload().setCpus(64))));
        Alert noRoom = awaitPlacementAlert(null, true);
        assertNotNull(noRoom, "a workload no node has room for should raise the alert about no node");
        assertTrue(noRoom.getReason().contains("test-workload"), noRoom.getReason());
        assertNull(noRoom.getOrganizationId());
        assertEquals(64, assertInstanceOf(PlacementRefusedAlert.class, noRoom).getPlacementRequest().getCpus());

        assertThrows(Exception.class, () -> call(() -> orchestration.deployWorkload(newWorkload().setNodeId(NODE_ID).setCpus(64))));
        Alert nodeFull = awaitPlacementAlert(NODE_ID, true);
        assertNotNull(nodeFull, "a workload its node has no room for should raise the alert about the node");

        long unacknowledged = await(systemAlerts.countUnacknowledged());
        await(systemAlerts.acknowledge(nodeFull.getId()));
        assertEquals(unacknowledged - 1, await(systemAlerts.countUnacknowledged()));

        // refused again, the node's alert stays the one a system user acknowledged
        assertThrows(Exception.class, () -> call(() -> orchestration.deployWorkload(newWorkload().setNodeId(NODE_ID).setCpus(64))));
        assertTrue(awaitPlacementAlert(NODE_ID, true).isAcknowledged());

        // a smaller workload fits, and the room the refused one asked for is still not there
        call(() -> orchestration.deployWorkload(newWorkload()));
        assertNotNull(awaitPlacementAlert(null, true), "the alert about no node should last while no node has the room");
        assertNotNull(awaitPlacementAlert(NODE_ID, true), "the node's alert should last while it lacks the room");

        // a different workload refused there is a new problem to look at
        assertThrows(Exception.class, () -> call(() -> orchestration.deployWorkload(newWorkload().setNodeId(NODE_ID).setCpus(32))));
        PlacementRefusedAlert changed = awaitPlacementRequest(NODE_ID, 32);
        assertEquals(32, changed.getPlacementRequest().getCpus(), "the alert should hold the room last refused");
        assertFalse(changed.isAcknowledged());

        registered(NODE_ID, 128, 4096, 10240);
        assertNull(awaitPlacementAlert(null, false), "the alert about no node should clear once a node has the room");
        assertNull(awaitPlacementAlert(NODE_ID, false), "the node's alert should clear once it has the room");
    }

    @Test
    public void deregisteringANodeClearsItsPlacementAlert() throws Exception {
        assertThrows(Exception.class, () -> call(() -> orchestration.deployWorkload(newWorkload().setNodeId(NODE_ID).setCpus(64))));
        assertNotNull(awaitPlacementAlert(NODE_ID, true));

        await(runAsNode(NODE_ID, () -> nodeOrchestration.deregisterNode(NODE_ID)));

        assertNull(awaitPlacementAlert(NODE_ID, false), "an alert about a node that is gone should go with it");
    }

    @Test
    public void unreachableVmManagerMarksItsNodeUnreachableAtOnce() throws Exception {
        unregisterVmManager(NODE_ID);

        Workload deployed = call(() -> orchestration.deployWorkload(newWorkload()));

        assertEquals(WorkloadStatus.STARTING, deployed.getStatus(), "the workload is recorded for the node to start");
        assertTrue(awaitNodeUnreachable(true));
        assertFalse(node().getState().isReconciled(), "nothing is placed on it");
    }

    @Test
    public void markingUnreachableLeavesLastSeenAlone() throws Exception {
        unregisterVmManager(NODE_ID);
        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of())));
        Date heartbeatAt = node().getLastSeen();

        call(() -> orchestration.deployWorkload(newWorkload()));

        assertTrue(awaitNodeUnreachable(true));
        assertEquals(heartbeatAt, node().getLastSeen());
    }

    @Test
    public void registeringANewNodeStampsLastSeenAndMakesItPlaceable() throws Exception {
        Date before = new Date();

        VmNode registered = registered(OTHER_NODE_ID, 4, 4096, 10240);

        assertFalse(await(nodes.findById(OTHER_NODE_ID)).getLastSeen().before(before));
        assertEquals(ONLINE, registered.getState().getDesired());
        assertEquals(ONLINE, registered.getState().getObserved());
        assertTrue(registered.getState().isReconciled());
    }

    @Test
    public void registrationEndsTheNodesSilence() throws Exception {
        markedUnreachableBySilence();

        registered(NODE_ID, 4, 4096, 10240);

        assertFalse(nodeUnreachable());
        assertTrue(node().getState().isReconciled());
    }

    @Test
    public void reRegisteringANodeStampsLastSeen() throws Exception {
        silentFor(Duration.ofSeconds(10));
        Date before = new Date();

        registered(NODE_ID, 4, 4096, 10240);

        assertFalse(node().getLastSeen().before(before));
    }

    @Test
    public void ordinaryStartFailureDoesNotVerifyTheNode() throws Exception {
        vmManager.failStartWith = new WorkloadFailure(WorkloadFailureType.START_REFUSED, "node exploded");

        Workload deployed = deployAndPass(newWorkload());
        assertEquals(WorkloadStatus.FAILED, workload(deployed.getId()).getStatus());

        // a mark from a verification would land on the context after the call returned
        Thread.sleep(1000);
        assertFalse(nodeUnreachable());
        assertTrue(node().getState().isReconciled());
    }

    @Test
    public void heartbeatBringsAnUnreachableNodeBack() throws Exception {
        unregisterVmManager(NODE_ID);
        call(() -> orchestration.deployWorkload(newWorkload()));
        assertTrue(awaitNodeUnreachable(true));

        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of())));

        assertFalse(nodeUnreachable());
        assertTrue(node().getState().isReconciled());
    }

    @Test
    public void heartbeatWithProblemsDrainsTheNodeUntilItReportsNone() throws Exception {
        VmNode draining = await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of("disk limits unenforced", "metadata endpoint open"))));

        assertEquals(DRAINING, draining.getState().getObserved());
        assertEquals("disk limits unenforced; metadata endpoint open", draining.getHealthMessage());
        assertFalse(draining.getState().isReconciled(), "nothing more is placed on it");

        VmNode fit = await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of())));

        assertEquals(ONLINE, fit.getState().getObserved());
        assertNull(fit.getHealthMessage());
        assertTrue(fit.getState().isReconciled());
    }

    @Test
    public void silentNodeIsMarkedUnreachableWhateverItReportedLast() throws Exception {
        properties.getSystemApi().getVmNode().setHeartbeatTimeoutSeconds(1);
        Workload deployed = deployAndPass(newWorkload());
        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of("telemetry shipping lost"))));
        silentFor(Duration.ofSeconds(10));

        Requeue requeue = await(nodeWorker.reconcile(node()));

        assertTrue(nodeUnreachable());
        assertEquals(DRAINING, node().getState().getObserved(), "the node's last word stands beside the mark");
        // the run may still be live on the far side of the partition: the record keeps its status and its room
        assertTrue(unreachable(deployed.getId()));
        assertEquals(WorkloadStatus.RUNNING, workload(deployed.getId()).getStatus());
        assertEquals(3, node().getFreeCpus());
        assertEquals(Duration.ofSeconds(1), requeue.after(), "looked at again after another timeout");
    }

    @Test
    public void silentNodeAlreadyMarkedKeepsItsMark() throws Exception {
        Workload deployed = markedUnreachableBySilence();
        Date since = nodeUnreachableSince();
        properties.getSystemApi().getVmNode().setHeartbeatTimeoutSeconds(1);

        Requeue requeue = await(nodeWorker.reconcile(node()));

        assertEquals(since, nodeUnreachableSince(), "the first inference is what matters");
        assertEquals(1, node().getState().getConditions().size());
        assertTrue(unreachable(deployed.getId()));
        assertEquals(Duration.ofSeconds(1), requeue.after());
    }

    @Test
    public void nodeMarkFromAReadAHeartbeatOvertookIsDeclined() throws Exception {
        silentFor(Duration.ofSeconds(10));
        VmNode asRead = node();
        // the worker read the node silent; its heartbeat landed before the worker's mark, and that
        // heartbeat's own read found no mark to clear
        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of())));

        assertFalse(await(nodes.setCondition(asRead, unreachableCondition(), "heartbeat timeout")));

        assertFalse(nodeUnreachable(), "a node just heard is not marked");
        assertTrue(await(nodes.setCondition(node(), unreachableCondition(), "heartbeat timeout")), "the mark from a current read applies");
        assertTrue(nodeUnreachable());
    }

    @Test
    public void capacityRebuildFromAReadAReservationOvertookIsDeclined() throws Exception {
        VmNode asRead = node();
        // a deploy took room between the registration's reads and its write
        assertTrue(await(nodes.reserveSync(NODE_ID, newWorkload(), new PlacementRequest())));
        VmNode inventory = new VmNode(NODE_ID, NODE_ID, "host-" + NODE_ID)
                .setTotalCpus(8).setTotalMemoryMb(4096).setTotalDiskMb(10240)
                .setFreeCpus(8).setFreeMemoryMb(4096).setFreeDiskMb(10240)
                .setWorkloadDataDir("/var/lib/kinotic/" + NODE_ID);

        assertFalse(await(nodes.recordInventorySync(inventory, asRead)));

        assertEquals(4, node().getTotalCpus(), "the rebuild from the overtaken read wrote nothing");
        assertEquals(3, node().getFreeCpus(), "the room the deploy took is still its");
        assertTrue(await(nodes.recordInventorySync(inventory, node())), "the rebuild from a current read applies");
        assertEquals(8, node().getTotalCpus());
        assertEquals(8, node().getFreeCpus());
    }

    @Test
    public void nodeHeardWithinTheTimeoutIsLookedAtAgainWhenItsHeartbeatWouldBeOverdue() throws Exception {
        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of())));

        Requeue requeue = await(nodeWorker.reconcile(node()));

        assertFalse(nodeUnreachable());
        assertTrue(requeue.after().toMillis() > 80_000 && requeue.after().toMillis() <= 90_000, requeue.toString());
    }

    @Test
    public void silentNodeMarksItsStoppingWorkloadUnreachable() throws Exception {
        properties.getSystemApi().getVmNode().setHeartbeatTimeoutSeconds(1);
        // a stop the node has not carried out yet leaves the record STOPPING
        Workload deployed = deployAndPass(newWorkload());
        vmManager.holdStops = true;
        call(() -> orchestration.stopWorkload(deployed.getId()));
        silentFor(Duration.ofSeconds(10));

        await(nodeWorker.reconcile(node()));

        assertTrue(nodeUnreachable());
        assertTrue(unreachable(deployed.getId()));
        assertEquals(WorkloadStatus.STOPPING, workload(deployed.getId()).getStatus());
    }

    @Test
    public void reportFromANodeHeardAgainOutranksTheSilence() throws Exception {
        Workload deployed = markedUnreachableBySilence();

        // the node's clock says the run started long before the server inferred the silence
        reportAt(deployed.getId(), WorkloadStatus.RUNNING, null, System.currentTimeMillis() - 60_000);

        Workload stored = workload(deployed.getId());
        assertFalse(StatusConditions.has(stored.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE));
        assertEquals(WorkloadStatus.RUNNING, stored.getStatus());
        assertEquals(3, node().getFreeCpus(), "the room was never released");
    }

    @Test
    public void reportOfAnEndedRunFromANodeHeardAgainReleasesItsRoom() throws Exception {
        Workload deployed = markedUnreachableBySilence();

        reportAt(deployed.getId(), WorkloadStatus.STOPPED, 0, System.currentTimeMillis() - 60_000);

        Workload stored = workload(deployed.getId());
        assertFalse(StatusConditions.has(stored.getState().getConditions(), StatusConditionType.NODE_UNREACHABLE));
        assertEquals(WorkloadStatus.STOPPED, stored.getStatus());
        assertEquals(0, stored.getExitCode());
        assertEquals(4, node().getFreeCpus());
    }

    @Test
    public void aStopIsIntentTheNodeCarriesOut() throws Exception {
        Workload deployed = deployAndPass(newWorkload());

        vmManager.holdStops = true;
        call(() -> orchestration.stopWorkload(deployed.getId()));

        assertEquals(WorkloadStatus.STOPPING, workload(deployed.getId()).getStatus());
        assertEquals(3, node().getFreeCpus(), "the VM holds its room until the node has stopped it");

        vmManager.holdStops = false;
        await(vmManager.pass());

        assertEquals(List.of(deployed.getId()), vmManager.stopped);
        assertEquals(WorkloadStatus.STOPPED, workload(deployed.getId()).getStatus());
        assertEquals(4, node().getFreeCpus());
    }

    @Test
    public void aReportOfAnyStatusButAnEndLeavesAStopInPlace() throws Exception {
        Workload deployed = deployAndPass(newWorkload());
        vmManager.holdStops = true;
        call(() -> orchestration.stopWorkload(deployed.getId()));

        // the node took a snapshot, or scheduled a restart, before it read the stop
        report(deployed.getId(), WorkloadStatus.RUNNING, null);
        await(runAsNode(NODE_ID, () -> nodeOrchestration.reportWorkloadStatus(List.of(
                statusReport(deployed.getId(), WorkloadStatus.RESTARTING, null, System.currentTimeMillis() + 1000)
                        .setRestartAt(System.currentTimeMillis() + 10_000)))));

        assertEquals(WorkloadStatus.STOPPING, workload(deployed.getId()).getStatus());
    }

    @Test
    public void staleReportOfAnEarlierStateIsIgnored() throws Exception {
        Workload deployed = deployAndPass(newWorkload());
        call(() -> orchestration.stopWorkload(deployed.getId()));
        await(vmManager.pass());
        assertEquals(WorkloadStatus.STOPPED, workload(deployed.getId()).getStatus());

        // a snapshot the node took before it processed the stop, whatever its clock says
        reportAt(deployed.getId(), WorkloadStatus.RUNNING, null, System.currentTimeMillis() + 60_000);

        assertEquals(WorkloadStatus.STOPPED, workload(deployed.getId()).getStatus());
        assertEquals(4, node().getFreeCpus());
    }

    @Test
    public void runUpdateWrittenFromAReadTheEndOvertookIsDeclined() throws Exception {
        Workload deployed = call(() -> orchestration.deployWorkload(newWorkload()));
        report(deployed.getId(), WorkloadStatus.STOPPED, 0);
        assertEquals(4, node().getFreeCpus());

        // the writes a stop and a node's report make from a read that showed the run open, landing
        // after the end: each is declined in the shard operation that would have applied it
        assertFalse(await(workloads.updateRunSync(deployed.getId(), WorkloadRun.of(WorkloadStatus.STOPPING), "stopWorkload")));
        assertFalse(await(workloads.updateRunSync(deployed.getId(), WorkloadRun.of(WorkloadStatus.RUNNING), "node " + NODE_ID)));

        Workload stored = workload(deployed.getId());
        assertEquals(WorkloadStatus.STOPPED, stored.getStatus());
        assertEquals(0, stored.getExitCode());
        // the node's own end of it, or a stop, returns nothing again
        report(deployed.getId(), WorkloadStatus.STOPPED, 0);
        call(() -> orchestration.stopWorkload(deployed.getId()));
        assertEquals(4, node().getFreeCpus());
    }

    @Test
    public void deregisteringAnUnreachableNodeRecordsItsOpenRunsFailed() throws Exception {
        Workload deployed = markedUnreachableBySilence();

        // the removal is intent; the node's worker, called by the master, carries it out
        await(runAsNode(NODE_ID, () -> nodeOrchestration.deregisterNode(NODE_ID)));

        awaitNodeGone(NODE_ID);
        Workload ended = workload(deployed.getId());
        assertEquals(WorkloadStatus.FAILED, ended.getStatus());
        assertEquals(WorkloadFailureType.NODE_LOST, ended.getFailure().type(), "the run ended with its node, not on its own");
        assertNull(ended.getExitCode());
        assertFalse(unreachable(deployed.getId()), "the run has ended, so what it belongs to starts another");
    }

    @Test
    public void aReportOfARunAlreadyEndedReturnsNoRoom() throws Exception {
        Workload deployed = markedUnreachableBySilence();
        await(runAsNode(NODE_ID, () -> nodeOrchestration.deregisterNode(NODE_ID)));
        awaitNodeGone(NODE_ID);
        assertEquals(WorkloadStatus.FAILED, workload(deployed.getId()).getStatus());

        // the node comes back, takes another run, then reports the end it saw of the first
        registered(NODE_ID, 4, 4096, 10240);
        call(() -> orchestration.deployWorkload(newWorkload()));
        assertEquals(3, node().getFreeCpus());

        report(deployed.getId(), WorkloadStatus.STOPPED, 137);

        assertEquals(WorkloadStatus.FAILED, workload(deployed.getId()).getStatus(), "the deregistration settled the run");
        assertEquals(3, node().getFreeCpus(), "room the deregistration took is not returned again");
    }

    @Test
    public void deregisteringAReachableIdleNodeIsFinalizedByItsWorker() throws Exception {
        await(runAsNode(NODE_ID, () -> nodeOrchestration.deregisterNode(NODE_ID)));

        awaitNodeGone(NODE_ID);
    }

    @Test
    public void deregisteringAReachableNodeWithRunningWorkloadsIsRefused() throws Exception {
        call(() -> orchestration.deployWorkload(newWorkload()));

        assertThrows(Exception.class, () -> await(runAsNode(NODE_ID, () -> nodeOrchestration.deregisterNode(NODE_ID))));

        assertNull(node().getState().getDeletionRequested());
        assertTrue(node().getState().isReconciled());
    }

    @Test
    public void deregisteringAnUnknownNodeFails() {
        assertThrows(Exception.class, () -> call(() -> nodeOrchestration.deregisterNode("ghost")));
    }

    @Test
    public void detachedDeployReturnsTheRecordAndItsNodeStartsIt() throws Exception {
        Workload deployed = call(() -> orchestration.deployWorkload(newWorkload()));

        assertEquals(WorkloadStatus.STARTING, deployed.getStatus());
        assertEquals(NODE_ID, deployed.getNodeId());

        await(vmManager.pass());

        assertEquals(List.of(deployed.getId()), vmManager.started);
        assertEquals(WorkloadStatus.RUNNING, workload(deployed.getId()).getStatus());
    }

    @Test
    public void foregroundDeployCompletesAtRunEnd() throws Exception {
        Future<Workload> run = runAsOrganization(() -> orchestration.deployWorkload(newForegroundWorkload()));
        Workload started = awaitStarted(vmManager);
        assertFalse(run.isComplete());
        assertEquals(WorkloadStatus.RUNNING, workload(started.getId()).getStatus());

        await(vmManager.completeRun(WorkloadStatus.STOPPED, 0));

        Workload finished = await(run);
        assertEquals(WorkloadStatus.STOPPED, finished.getStatus());
        assertEquals(0, finished.getExitCode());
        assertEquals(4, node().getFreeCpus());
        assertEquals(10240, node().getFreeDiskMb());
        // the server holds the outcome, so the node's next pass removes the VM
        await(vmManager.pass());
        assertEquals(List.of(started.getId()), vmManager.removed);
        assertEquals(WorkloadStatus.STOPPED, workload(finished.getId()).getStatus(), "the record outlives the run");
    }

    @Test
    public void foregroundRunThatFailsReleasesItsRoom() throws Exception {
        Future<Workload> run = runAsOrganization(() -> orchestration.deployWorkload(newForegroundWorkload()));
        awaitStarted(vmManager);

        await(vmManager.completeRun(WorkloadStatus.FAILED, 137));

        Workload finished = await(run);
        assertEquals(WorkloadStatus.FAILED, finished.getStatus());
        assertEquals(137, workload(finished.getId()).getExitCode());
        assertEquals(4, node().getFreeCpus());
        assertEquals(10240, node().getFreeDiskMb());
    }

    @Test
    public void foregroundDeployOutlivesReadsOfItsRunThatFail() throws Exception {
        Future<Workload> run = runAsOrganization(() -> orchestration.deployWorkload(newForegroundWorkload()));
        awaitStarted(vmManager);

        // every read of a closed index fails, and the run is read each second
        elasticsearch.indices().close(c -> c.index(WORKLOAD_INDEX)).get();
        try {
            Thread.sleep(3_000);
            assertFalse(run.isComplete(), "the node still runs the workload: " + run.cause());
        } finally {
            elasticsearch.indices().open(o -> o.index(WORKLOAD_INDEX)).get();
        }

        await(vmManager.completeRun(WorkloadStatus.STOPPED, 0));
        assertEquals(WorkloadStatus.STOPPED, await(run).getStatus());
    }

    @Test
    public void foregroundDeployWhoseNodeStopsAnsweringFailsAndAsksForAStop() throws Exception {
        properties.getSystemApi().getVmNode().setHeartbeatTimeoutSeconds(1);
        Future<Workload> run = runAsOrganization(() -> orchestration.deployWorkload(newForegroundWorkload()));
        Workload started = awaitStarted(vmManager);
        vmManager.holdStops = true;
        silentFor(Duration.ofSeconds(10));

        await(nodeWorker.reconcile(node()));
        properties.getSystemApi().getVmNode().setHeartbeatTimeoutSeconds(DEFAULT_HEARTBEAT_TIMEOUT_SECONDS);

        assertThrows(Exception.class, () -> await(run));
        assertEquals(WorkloadStatus.STOPPING, workload(started.getId()).getStatus(), "nothing waits on the run any more");
    }

    @Test
    public void aRestartReportedByTheNodeKeepsTheRoomAndOutranksTheRunItReplaces() throws Exception {
        Workload deployed = deployAndPass(newWorkload());
        long restartAt = System.currentTimeMillis() + 10_000;

        await(runAsNode(NODE_ID, () -> nodeOrchestration.reportWorkloadStatus(List.of(
                statusReport(deployed.getId(), WorkloadStatus.RESTARTING, 1, System.currentTimeMillis() + 1000)
                        .setFailure(new WorkloadFailure(WorkloadFailureType.EXITED, null))
                        .setRestartAt(restartAt)))));

        Workload restarting = workload(deployed.getId());
        assertEquals(WorkloadStatus.RESTARTING, restarting.getStatus());
        assertEquals(restartAt, restarting.getRestartAt().getTime());
        assertEquals(WorkloadFailureType.EXITED, restarting.getFailure().type());
        assertEquals(1, restarting.getExitCode());
        assertEquals(3, node().getFreeCpus(), "a restart keeps the workload's room");

        // the next run reports under the next restart count, and a late report of the run it replaced is declined
        await(runAsNode(NODE_ID, () -> nodeOrchestration.reportWorkloadStatus(List.of(
                statusReport(deployed.getId(), WorkloadStatus.RUNNING, null, System.currentTimeMillis()).setRestartCount(1)))));
        report(deployed.getId(), WorkloadStatus.FAILED, 1);

        Workload running = workload(deployed.getId());
        assertEquals(WorkloadStatus.RUNNING, running.getStatus());
        assertEquals(1, running.getRestartCount());
        assertNull(running.getRestartAt());
        assertNull(running.getExitCode(), "a later run carries no exit code of the run it replaced");
        assertNull(running.getFailure(), "a later run carries no failure of the run it replaced");
        assertEquals(3, node().getFreeCpus());
    }

    @Test
    public void detachedExitCodeArrivesViaStatusReport() throws Exception {
        Workload deployed = call(() -> orchestration.deployWorkload(newWorkload()));

        report(deployed.getId(), WorkloadStatus.STOPPED, 0);

        Workload stored = workload(deployed.getId());
        assertEquals(WorkloadStatus.STOPPED, stored.getStatus());
        assertEquals(0, stored.getExitCode());
    }

    @Test
    public void workloadThatFailsToStartRecordsWhyAndReleasesItsRoom() throws Exception {
        vmManager.failStartWith = new WorkloadFailure(WorkloadFailureType.IMAGE_PULL, "image not found");

        Future<Workload> run = runAsOrganization(() -> orchestration.deployWorkload(newForegroundWorkload()));
        awaitStarted(vmManager);

        Workload stored = await(run);
        assertEquals(WorkloadStatus.FAILED, stored.getStatus());
        assertEquals(4, node().getFreeCpus());
        assertEquals(10240, node().getFreeDiskMb());
        assertEquals(vmManager.failStartWith, stored.getFailure(), "the record keeps the node's account of the failure");
    }

    @Test
    public void pinnedDeployLandsOnRequestedNode() throws Exception {
        registered(OTHER_NODE_ID, 4, 4096, 10240);
        StubVmManager other = vmManager(OTHER_NODE_ID);

        Workload deployed = call(() -> orchestration.deployWorkload(newWorkload().setNodeId(OTHER_NODE_ID)));
        await(other.pass());
        await(vmManager.pass());

        VmNode target = await(nodes.findById(OTHER_NODE_ID));
        assertEquals(OTHER_NODE_ID, deployed.getNodeId());
        assertEquals(OTHER_NODE_ID, other.lastStarted.getNodeId());
        assertNull(vmManager.lastStarted);
        assertEquals(4 - deployed.getCpus(), target.getFreeCpus());
        assertEquals(4096 - deployed.getMemoryMb(), target.getFreeMemoryMb());
        assertEquals(10240 - deployed.getDiskSizeMb(), target.getFreeDiskMb());
    }

    @Test
    public void pinnedDeployFailsWhenNodeUnknown() throws Exception {
        assertThrows(Exception.class, () -> call(() -> orchestration.deployWorkload(newWorkload().setNodeId("ghost"))));

        assertNull(vmManager.lastStarted);
        assertTrue(await(workloads.findAllForNode("ghost", Pageable.create(0, 10, null))).getContent().isEmpty());
    }

    @Test
    public void pinnedDeployFailsWhenNodeNotTakingWorkloads() throws Exception {
        VmNode other = registered(OTHER_NODE_ID, 4, 4096, 10240);
        await(nodes.reportObserved(OTHER_NODE_ID, DRAINING, other.getState().getGeneration(), "test"));

        assertThrows(Exception.class, () -> call(() -> orchestration.deployWorkload(newWorkload().setNodeId(OTHER_NODE_ID))));

        assertNull(vmManager.lastStarted);
    }

    @Test
    public void concurrentDeploysCannotOverAllocateANode() throws Exception {
        // room for exactly one of the two workloads; the placement returns the same node to both
        registered(NODE_ID, 1, 4096, 10240);

        Future<Workload> first = runAsOrganization(() -> orchestration.deployWorkload(newWorkload().setCpus(1)));
        Future<Workload> second = runAsOrganization(() -> orchestration.deployWorkload(newWorkload().setCpus(1)));
        Future.join(first, second).toCompletionStage().toCompletableFuture().handle((v, t) -> null).get(30, TimeUnit.SECONDS);

        assertTrue(first.succeeded() != second.succeeded(), "exactly one deploy may hold the node's last vCPU");
        assertEquals(0, node().getFreeCpus());
        await(vmManager.pass());
        assertEquals(1, vmManager.started.size());
    }

    @Test
    public void concurrentDeploysLeaveTheRoomTheNodeIsToKeep() throws Exception {
        registered(NODE_ID, 2, 4096, 10240);
        PlacementRequest kept = new PlacementRequest().setCpus(1);

        // each finds room when it is asked for, and two of them take all there is beside the room to keep
        List<Future<Workload>> deploys = IntStream.range(0, 4)
                .mapToObj(i -> runAsOrganization(() -> orchestration.deployWorkloadKeepingRoom(newWorkload().setCpus(0.5).setNodeId(NODE_ID), kept)))
                .toList();
        Future.join(deploys).toCompletionStage().toCompletableFuture().handle((v, t) -> null).get(30, TimeUnit.SECONDS);

        assertEquals(2, deploys.stream().filter(Future::succeeded).count());
        assertEquals(1, node().getFreeCpus(), "the room to keep is still free");
    }

    @Test
    public void reservationDeclinesANodeThatLeftItsDesiredStateSinceItWasPicked() throws Exception {
        // placement read the node taking workloads; it reported a problem before the reservation was written
        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of("disk limits unenforced"))));

        assertFalse(await(nodes.reserveSync(NODE_ID, newWorkload(), new PlacementRequest())));
        assertEquals(4, node().getFreeCpus(), "a node not in its desired state grants no room");

        await(runAsNode(NODE_ID, () -> nodeOrchestration.heartbeat(List.of())));

        assertTrue(await(nodes.reserveSync(NODE_ID, newWorkload(), new PlacementRequest())));
        assertEquals(3, node().getFreeCpus());
    }

    @Test
    public void deleteRefusesAnOpenRun() throws Exception {
        Workload deployed = call(() -> orchestration.deployWorkload(newWorkload()));

        assertThrows(Exception.class, () -> call(() -> orchestration.deleteWorkload(deployed.getId())));

        assertNotNull(workload(deployed.getId()));
    }

    @Test
    public void deletingABatchWithAnOpenRunDeletesNothing() throws Exception {
        Workload ended = deployAndPass(newWorkload());
        call(() -> orchestration.stopWorkload(ended.getId()));
        Workload running = deployAndPass(newWorkload());
        assertEquals(WorkloadStatus.STOPPED, workload(ended.getId()).getStatus());

        assertThrows(Exception.class, () -> call(() -> orchestration.deleteWorkloads(List.of(ended.getId(), running.getId()))));

        assertNotNull(workload(ended.getId()));
        assertNotNull(workload(running.getId()));
    }

    @Test
    public void stoppedRunReturnsItsRoomOnce() throws Exception {
        Workload deployed = deployAndPass(newWorkload().setCpus(0.5));
        assertEquals(3.5, node().getFreeCpus());

        call(() -> orchestration.stopWorkload(deployed.getId()));
        await(vmManager.pass());

        VmNode node = node();
        assertEquals(4, node.getFreeCpus());
        assertEquals(4096, node.getFreeMemoryMb());
        assertEquals(10240, node.getFreeDiskMb());
        assertEquals(WorkloadStatus.STOPPED, workload(deployed.getId()).getStatus());

        // the node's report of the same end again, and a later stop, return nothing twice
        report(deployed.getId(), WorkloadStatus.STOPPED, 0);
        call(() -> orchestration.stopWorkload(deployed.getId()));
        assertEquals(4, node().getFreeCpus());
        assertEquals(0, workload(deployed.getId()).getExitCode());
        assertEquals(WorkloadStatus.STOPPED, workload(deployed.getId()).getStatus(), "the record outlives the run");
    }

    @Test
    public void statusReportOfAnEndedRunReturnsItsRoom() throws Exception {
        Workload deployed = call(() -> orchestration.deployWorkload(newWorkload().setCpus(2)));
        assertEquals(2, node().getFreeCpus());

        report(deployed.getId(), WorkloadStatus.FAILED, 137);

        assertEquals(4, node().getFreeCpus());
        assertEquals(4096, node().getFreeMemoryMb());
        assertEquals(10240, node().getFreeDiskMb());
        assertEquals(137, workload(deployed.getId()).getExitCode());
    }

    @Test
    public void registrationRebuildsFreeCapacityFromTheWorkloadRecords() throws Exception {
        Workload running = deployAndPass(newWorkload().setCpus(1));
        Workload ended = deployAndPass(newWorkload().setCpus(1));
        call(() -> orchestration.stopWorkload(ended.getId()));
        await(vmManager.pass());
        // the node comes back with more CPU, and a leak the counters do not know about
        VmNode leaked = node();
        leaked.setFreeCpus(0);
        await(nodes.saveSync(leaked));

        VmNode registered = registered(NODE_ID, 8, 4096, 10240);

        assertEquals(8 - running.getCpus(), registered.getFreeCpus());
        assertEquals(4096 - running.getMemoryMb(), registered.getFreeMemoryMb());
        assertEquals(10240 - running.getDiskSizeMb(), registered.getFreeDiskMb(), "an ended run holds nothing");
    }

    @Test
    public void pinnedDeployFailsWhenNodeLacksCapacity() throws Exception {
        registered(OTHER_NODE_ID, 1, 4096, 10240);
        StubVmManager other = vmManager(OTHER_NODE_ID);

        assertThrows(Exception.class, () -> call(() -> orchestration.deployWorkload(newWorkload().setNodeId(OTHER_NODE_ID).setCpus(2))));

        await(other.pass());
        assertNull(other.lastStarted);
    }

    @Test
    public void secretsReachTheNodeOfTheWorkloadAloneAndTheRecordHoldsTheirNames() throws Exception {
        registered(OTHER_NODE_ID, 4, 4096, 10240);
        StubVmManager other = vmManager(OTHER_NODE_ID);

        Workload deployed = deployAndPass(newWorkload().setNodeId(NODE_ID)
                                                       .setEnvironment(new LinkedHashMap<>(Map.of("LOG_LEVEL", "debug")))
                                                       .setSecrets(new LinkedHashMap<>(Map.of("GIT_TOKEN", "secret"))));

        assertEquals(Map.of("GIT_TOKEN", "secret"), vmManager.startedWith.get(deployed.getId()));
        assertTrue(other.heldSecrets.isEmpty(), "another node is handed nothing of it");
        // plain environment entries persist verbatim; of a secret the record keeps the name
        Workload stored = workload(deployed.getId());
        assertEquals("debug", stored.getEnvironment().get("LOG_LEVEL"));
        assertEquals(Map.of("GIT_TOKEN", Workload.REDACTED_SECRET_VALUE), stored.getSecrets());
        assertEquals(Map.of("GIT_TOKEN", Workload.REDACTED_SECRET_VALUE), deployed.getSecrets());
    }

    @Test
    public void aDeployWhoseNodeDoesNotTakeItsSecretsFailsAndAssignsNothing() throws Exception {
        VmNode before = node();
        vmManager.refuseSecrets = true;

        assertThrows(Exception.class, () -> call(() -> orchestration.deployWorkload(
                newWorkload().setSecrets(new LinkedHashMap<>(Map.of("GIT_TOKEN", "secret"))))));

        assertEquals(0, await(workloads.findAllForNode(NODE_ID, Pageable.create(0, 10, null))).getContent().size());
        assertEquals(before.getFreeCpus(), node().getFreeCpus(), "the room reserved for it is handed back");
        assertEquals(before.getFreeMemoryMb(), node().getFreeMemoryMb());
    }

    @Test
    public void aDetachedWorkloadWhoseNodeLostItsSecretsEndsLostWithItsNode() throws Exception {
        Workload deployed = deployAndPass(newWorkload().setSecrets(new LinkedHashMap<>(Map.of("GIT_TOKEN", "secret"))));
        VmNode running = node();

        // the node's host restarts, which takes its VMs and the memory its secrets were kept in
        vmManager.held.clear();
        vmManager.heldSecrets.clear();
        await(vmManager.pass());

        Workload ended = workload(deployed.getId());
        assertEquals(WorkloadStatus.FAILED, ended.getStatus());
        assertEquals(WorkloadFailureType.NODE_LOST, ended.getFailure().type());
        assertEquals(1, vmManager.started.size(), "a workload without its secrets is not started again");
        assertEquals(running.getFreeCpus() + deployed.getCpus(), node().getFreeCpus(), "its room is released");
    }

    @Test
    public void aNodeIsAssignedItsOwnOpenWorkloadsAlone() throws Exception {
        registered(OTHER_NODE_ID, 4, 4096, 10240);
        Workload open = deployAndPass(newWorkload().setNodeId(NODE_ID));
        Workload ended = deployAndPass(newWorkload().setNodeId(NODE_ID));
        report(ended.getId(), WorkloadStatus.STOPPED, 0);
        Workload elsewhere = call(() -> orchestration.deployWorkload(newWorkload().setNodeId(OTHER_NODE_ID)));

        List<String> assigned = await(runAsNode(NODE_ID, nodeOrchestration::findAssignedWorkloads)).stream().map(Workload::getId).toList();

        assertEquals(List.of(open.getId()), assigned);
        assertFalse(assigned.contains(elsewhere.getId()));
    }

    @Test
    public void onlyASystemMachineRegistersAndSpeaksAsItsOwnNode() throws Exception {
        VmNodeRegistration registration = NodeFixtures.registration("impostor", 4, 4096, 10240);
        DefaultSystemParticipant systemUser = new DefaultSystemParticipant(
                "system-user-" + suffix(),
                Map.of(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, ParticipantConstants.PARTICIPANT_TYPE_USER), List.of());

        assertInstanceOf(AuthorizationException.class,
                         assertThrows(Exception.class, () -> await(runAsOrganization(() -> nodeOrchestration.registerNode(registration)))).getCause());
        assertInstanceOf(AuthorizationException.class,
                         assertThrows(Exception.class, () -> await(runAs(systemUser, () -> nodeOrchestration.registerNode(registration)))).getCause());
        assertInstanceOf(AuthorizationException.class,
                         assertThrows(Exception.class, () -> await(runAs(systemUser, () -> nodeOrchestration.heartbeat(List.of())))).getCause());

        // a machine's heartbeat is its own node's: another machine's leaves this node's lastSeen as it was
        Date before = node().getLastSeen();
        assertThrows(Exception.class, () -> await(runAsNode("never-registered-" + suffix(), () -> nodeOrchestration.heartbeat(List.of()))));
        assertEquals(before, node().getLastSeen());
    }

    /** Registers the node the way a vm-manager does at startup, taking workloads and heard just now. */
    private VmNode registered(String nodeId, int cpus, int memoryMb, int diskMb) throws Exception {
        return await(runAsNode(nodeId, () -> nodeOrchestration.registerNode(NodeFixtures.registration(nodeId, cpus, memoryMb, diskMb))));
    }

    /** Serves a stand-in vm-manager at the node's address, the one the platform's proxy sends to. */
    private StubVmManager vmManager(String nodeId) throws Exception {
        StubVmManager stub = new StubVmManager(nodeId, nodeOrchestration, vertx, securityContext);
        await(serviceRegistry.register(NodeFixtures.vmManagerAddress(nodeId), VmManager.class, stub));
        vmManagers.put(nodeId, stub);
        return stub;
    }

    private void unregisterVmManager(String nodeId) throws Exception {
        if (vmManagers.remove(nodeId) != null) {
            await(serviceRegistry.unregister(NodeFixtures.vmManagerAddress(nodeId)));
        }
    }

    /** The proxy sends as the participant on the calling context, so every orchestration call is made as one. */
    private <T> T call(Supplier<Future<T>> operation) throws Exception {
        return await(runAsOrganization(operation));
    }

    /** Waits for the system's placement alert about the node, or about no node when null, to be there or gone. */
    private Alert awaitPlacementAlert(String nodeId, boolean expected) throws Exception {
        long deadline = System.currentTimeMillis() + 10_000;
        Alert found = placementAlert(nodeId);
        while ((found != null) != expected && System.currentTimeMillis() < deadline) {
            Thread.sleep(100);
            found = placementAlert(nodeId);
        }
        return found;
    }

    // an alert's write is searchable after the index's next refresh, so the changed alert is waited for
    private PlacementRefusedAlert awaitPlacementRequest(String nodeId, double cpus) throws Exception {
        long deadline = System.currentTimeMillis() + 10_000;
        PlacementRefusedAlert found = assertInstanceOf(PlacementRefusedAlert.class, placementAlert(nodeId));
        while (found.getPlacementRequest().getCpus() != cpus && System.currentTimeMillis() < deadline) {
            Thread.sleep(100);
            found = assertInstanceOf(PlacementRefusedAlert.class, placementAlert(nodeId));
        }
        return found;
    }

    private Alert placementAlert(String nodeId) throws Exception {
        return await(systemAlerts.findAll(Pageable.create(0, 100, null))).getContent().stream()
                                                                          .filter(alert -> alert.getType() == AlertType.PLACEMENT_REFUSED
                                                                                  && Objects.equals(alert.getSubjectId(), nodeId))
                                                                          .findFirst()
                                                                          .orElse(null);
    }

    private VmNode node() throws Exception {
        return await(nodes.findById(NODE_ID));
    }

    private Workload workload(String workloadId) throws Exception {
        return await(workloads.findById(workloadId));
    }

    /** Backdates the node's last heartbeat, as a node that fell silent that long ago stands. */
    private void silentFor(Duration silence) throws Exception {
        VmNode node = node();
        node.setLastSeen(new Date(System.currentTimeMillis() - silence.toMillis()));
        await(nodes.saveSync(node));
    }

    /**
     * Returns whether {@link #NODE_ID} carries NODE_UNREACHABLE once that is {@code expected}, or whatever
     * it is when the wait runs out. The mark made by verifyNode's continuation lands on the Vertx context
     * after the call the test awaited returned.
     */
    private boolean awaitNodeUnreachable(boolean expected) throws Exception {
        long deadline = System.currentTimeMillis() + 10_000;
        while (nodeUnreachable() != expected && System.currentTimeMillis() < deadline) {
            Thread.sleep(100);
        }
        return nodeUnreachable();
    }

    /** Waits for the master to call the node's worker for its deletion and the worker to delete the record. */
    private void awaitNodeGone(String nodeId) throws Exception {
        long deadline = System.currentTimeMillis() + 30_000;
        while (await(nodes.findById(nodeId)) != null && System.currentTimeMillis() < deadline) {
            Thread.sleep(250);
        }
        assertNull(await(nodes.findById(nodeId)), "the node's worker should have deleted " + nodeId);
    }

    private boolean nodeUnreachable() throws Exception {
        return StatusConditions.has(node().getState().getConditions(), StatusConditionType.NODE_UNREACHABLE);
    }

    private static StatusCondition unreachableCondition() {
        return new StatusCondition(StatusConditionType.NODE_UNREACHABLE, "Node " + NODE_ID + " missed its heartbeat", new Date());
    }

    private Date nodeUnreachableSince() throws Exception {
        return StatusConditions.find(node().getState().getConditions(), StatusConditionType.NODE_UNREACHABLE)
                               .map(StatusCondition::since)
                               .orElse(null);
    }

    private boolean unreachable(String workloadId) throws Exception {
        return StatusConditions.has(workload(workloadId).getState().getConditions(), StatusConditionType.NODE_UNREACHABLE);
    }

    /**
     * Deploys a workload and calls the node's worker with the heartbeat overdue, as the master does,
     * returning the workload once the worker has marked it unreachable. The default heartbeat standard
     * is back in force on return: the master keeps calling the worker for the node, and by the
     * one-second standard a node is silent again before its own registration has finished writing.
     */
    private Workload markedUnreachableBySilence() throws Exception {
        properties.getSystemApi().getVmNode().setHeartbeatTimeoutSeconds(1);
        Workload deployed = deployAndPass(newWorkload());
        silentFor(Duration.ofSeconds(10));

        await(nodeWorker.reconcile(node()));
        properties.getSystemApi().getVmNode().setHeartbeatTimeoutSeconds(DEFAULT_HEARTBEAT_TIMEOUT_SECONDS);

        assertTrue(nodeUnreachable());
        assertTrue(unreachable(deployed.getId()));
        return deployed;
    }

    /** Deploys a detached workload and runs its node's pass, as the node's nudge or heartbeat does. */
    private Workload deployAndPass(Workload workload) throws Exception {
        Workload deployed = call(() -> orchestration.deployWorkload(workload));
        await(vmManager.pass());
        return deployed;
    }

    /**
     * Runs the node's passes until it has started a workload, as its nudges do while a foreground
     * deploy waits, and returns the workload it started.
     */
    private Workload awaitStarted(StubVmManager stub) throws Exception {
        long deadline = System.currentTimeMillis() + 10_000;
        // at least one pass, which waits for the report of a start a nudge made before this was called
        await(stub.pass());
        while (stub.lastStarted == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(100);
            await(stub.pass());
        }
        assertNotNull(stub.lastStarted, "the node was never assigned the workload");
        return stub.lastStarted;
    }

    private static Workload newWorkload() {
        return new Workload("test-workload", "alpine:latest");
    }

    private static Workload newForegroundWorkload() {
        return newWorkload().setDetached(false);
    }

    /**
     * The node pushes a status report, stamped ahead of the record's last save so the report applies
     * even when both happen within the same millisecond.
     */
    private void report(String workloadId, WorkloadStatus status, Integer exitCode) throws Exception {
        reportAt(workloadId, status, exitCode, System.currentTimeMillis() + 1000);
    }

    /** The node pushes a status report stamped by its own clock. */
    private void reportAt(String workloadId, WorkloadStatus status, Integer exitCode, long updated) throws Exception {
        await(runAsNode(NODE_ID, () -> nodeOrchestration.reportWorkloadStatus(List.of(statusReport(workloadId, status, exitCode, updated)))));
    }

    private static WorkloadStatusReport statusReport(String workloadId, WorkloadStatus status, Integer exitCode, long updated) {
        return new WorkloadStatusReport().setWorkloadId(workloadId)
                                         .setStatus(status)
                                         .setExitCode(exitCode)
                                         .setUpdated(updated);
    }
}
