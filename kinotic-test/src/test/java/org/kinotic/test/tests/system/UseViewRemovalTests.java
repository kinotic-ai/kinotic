package org.kinotic.test.tests.system;

import io.vertx.core.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.ServiceRegistry;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.WatchedParent;
import org.kinotic.domain.api.model.WatchedType;
import org.kinotic.domain.api.model.use.UseView;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.UseViewRepository;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.management.api.model.deployment.DeploymentState;
import org.kinotic.management.api.model.deployment.DeploymentStatusType;
import org.kinotic.management.api.model.deployment.UiDeployment;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.repositories.UiDeploymentRepository;
import org.kinotic.management.api.repositories.WorkloadRepository;
import org.kinotic.system.api.services.workload.VmNodeOrchestrationService;
import org.kinotic.system.internal.api.repositories.VmNodeRepository;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.kinotic.test.support.system.NodeFixtures;
import org.kinotic.test.support.system.StubVmManager;
import org.kinotic.test.support.system.VmManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The removal of a user's view by the worker the reconcile master calls for it: what it deletes from the sites of the
 * application, when, and what becomes of the view's record. The node is a stub, so the tests assert the workloads
 * the node is sent; what a removal workload deletes is covered by the workload runner's own tests.
 */
@SpringBootTest(properties = {"kinotic.systemApi.uiDeployment.siteStorage=AZURITE",
                              "kinotic.systemApi.uiDeployment.sitesStorageEndpoint=http://127.0.0.1:10000/devstoreaccount1"})
public class UseViewRemovalTests extends KinoticTestBase {

    private static final String NODE_ID = "view-removal-node";
    private static final String SITES_URL = "http://127.0.0.1:10000/devstoreaccount1/sites/";

    @Autowired
    private UseViewRepository views;

    @Autowired
    private UiDeploymentRepository uis;

    @Autowired
    private ApplicationRepository applications;

    @Autowired
    private WorkloadRepository workloads;

    @Autowired
    private JobRunRepository jobRuns;

    @Autowired
    private VmNodeOrchestrationService nodeOrchestration;

    @Autowired
    private VmNodeRepository nodes;

    @Autowired
    private ServiceRegistry serviceRegistry;

    private final List<String> removalUrls = new CopyOnWriteArrayList<>();
    private final String applicationId = "view-removal-" + suffix();
    private final String viewId = "view-" + suffix();
    private final List<String> siteIds = List.of("orders-" + suffix(), "admin-" + suffix());
    private StubVmManager vmManager;

    @BeforeEach
    public void createSitesAndNode() throws Exception {
        for (String siteId : siteIds) {
            // an orphaned UI keeps its site, and its worker leaves it alone
            await(uis.updateDesired(siteId, new DeploymentState(DeploymentStatusType.ORPHANED, "commit"),
                                    new UiDeployment().setId(siteId)
                                                      .setOrganizationId(TEST_ORG_ID)
                                                      .setApplicationId(applicationId)
                                                      .setProjectId("project-" + applicationId)
                                                      .setName(siteId)
                                                      .setCreated(new Date())
                                                      .setUpdated(new Date()),
                                    "test"));
        }
        vmManager = new StubVmManager(NODE_ID, nodeOrchestration, vertx, securityContext);
        await(runAsNode(NODE_ID, () -> nodeOrchestration.registerNode(NodeFixtures.registration(NODE_ID, 4, 4096, 10240))));
        await(serviceRegistry.register(NodeFixtures.vmManagerAddress(NODE_ID), VmManager.class, vmManager));
    }

    @AfterEach
    public void removeCreatedRecords() throws Exception {
        UseView view = await(views.findById(viewId));
        if (view != null) {
            await(views.deleteByIdSync(viewId));
        }
        await(serviceRegistry.unregister(NodeFixtures.vmManagerAddress(NODE_ID)));
        for (Workload workload : await(workloads.findAllForNode(NODE_ID, Pageable.create(0, 100, null))).getContent()) {
            await(workloads.deleteById(workload.getId()));
        }
        await(nodes.deleteByIdSync(NODE_ID));
        for (String siteId : siteIds) {
            await(uis.deleteByIdSync(siteId));
        }
        if (await(applications.findById(applicationId, TEST_ORG_ID)) != null) {
            await(applications.deleteByIdSync(applicationId, TEST_ORG_ID));
        }
    }

    @Test
    public void aDeletedViewTakesItsBundlesInEverySiteOfTheApplicationWithIt() throws Exception {
        endRemovalsWith(0);
        String jobRunId = buildFailed();

        await(views.requestDeletion(viewId, "test"));

        assertNull(awaitUntil(() -> views.findById(viewId), found -> found == null));
        assertEquals(expectedFolders(), removedFolders());
        assertEquals(2, removalUrls.size());
        assertTrue(removalUrls.stream().allMatch(url -> url.contains("sp=dl&")), "a removal may only list and delete");
        assertEquals(0, await(workloads.findEndedFor(new WatchedParent(WatchedType.USE_VIEW, TEST_ORG_ID, viewId),
                                                     Pageable.create(0, 10, null))).getContent().size(),
                     "the view's workloads carry its source and go with it");
        await(jobRuns.deleteByIdSync(jobRunId));
    }

    @Test
    public void aViewDeletedWhileItBuildsIsRemovedOnceTheBuildHasEnded() throws Exception {
        endRemovalsWith(0);
        String jobRunId = building();

        await(views.requestDeletion(viewId, "test"));

        // longer than the master takes to call the worker for the deletion
        Thread.sleep(6_000);
        assertNotNull(await(views.findById(viewId)), "the build could still store its bundle");
        assertTrue(removalUrls.isEmpty());

        vmManager.completeRun(WorkloadStatus.STOPPED, 0);

        assertNull(awaitUntil(() -> views.findById(viewId), found -> found == null));
        assertEquals(expectedFolders(), removedFolders());
        await(jobRuns.deleteByIdSync(jobRunId));
    }

    @Test
    public void aRemovalThatFailsIsRetriedAndKeepsTheViewUntilItSucceeds() throws Exception {
        endRemovalsWith(1);
        String jobRunId = buildFailed();

        await(views.requestDeletion(viewId, "test"));

        awaitUntil(() -> Future.succeededFuture(removalUrls.size()), size -> size > 0);
        assertNotNull(await(views.findById(viewId)), "the record names the folder that is still to be deleted");
        endRemovalsWith(0);

        assertNull(awaitUntil(() -> views.findById(viewId), found -> found == null));
        assertEquals(expectedFolders(), removedFolders());
        await(jobRuns.deleteByIdSync(jobRunId));
    }

    private void endRemovalsWith(int exitCode) {
        vmManager.onStart = workload -> {
            // the record the node reads names the secret; its value is what the node was handed for the start
            String removalUrl = vmManager.startedWith.get(workload.getId()).get("KINOTIC_UI_REMOVAL_URL");
            Future<Void> ret;
            if (removalUrl != null) {
                removalUrls.add(removalUrl);
                ret = vmManager.completeRun(exitCode == 0 ? WorkloadStatus.STOPPED : WorkloadStatus.FAILED, exitCode);
            } else {
                ret = Future.succeededFuture();
            }
            return ret;
        };
    }

    /** Saves the view's first version and waits for its build to reach the node, which holds it open. */
    private String building() throws Exception {
        // the build stores its bundle in the primary UI's site
        await(applications.saveSync(new Application(applicationId, "Views").setId(applicationId)
                                                                           .setOrganizationId(TEST_ORG_ID)
                                                                           .setPrimaryUiId("orders"),
                                    TEST_ORG_ID));
        await(views.saveVersion(view(), "test"));
        awaitUntil(() -> Future.succeededFuture(vmManager.lastStarted), started -> started != null);
        assertEquals(List.of("bun", "src/build-view.ts"), vmManager.lastStarted.getEntrypoint());
        return await(views.findById(viewId)).getLastJobRunId();
    }

    /** Saves the view's first version and waits for its build to fail, for want of an application to build it for. */
    private String buildFailed() throws Exception {
        await(views.saveVersion(view(), "test"));
        UseView failed = awaitUntil(() -> views.findById(viewId), found -> found != null && found.getFailure() != null);
        return failed.getLastJobRunId();
    }

    private UseView view() {
        return new UseView().setId(viewId)
                            .setOrganizationId(TEST_ORG_ID)
                            .setApplicationId(applicationId)
                            .setOwnerId("owner")
                            .setName("Open orders")
                            .setSource("export function mount() {}")
                            .setCreated(new Date())
                            .setUpdated(new Date());
    }

    /** The view's folder, which holds every version, in the site of each UI of the application. */
    private Set<String> expectedFolders() {
        return siteIds.stream()
                      .map(siteId -> SITES_URL + siteId + ".apps.localhost/_kinotic/views/owner/" + viewId)
                      .collect(Collectors.toSet());
    }

    private Set<String> removedFolders() {
        return removalUrls.stream().map(url -> url.substring(0, url.indexOf('?'))).collect(Collectors.toSet());
    }

    private static <T> T awaitUntil(Supplier<Future<T>> read, Predicate<T> condition) throws Exception {
        long deadline = System.currentTimeMillis() + 30_000;
        T ret = await(read.get());
        while (!condition.test(ret) && System.currentTimeMillis() < deadline) {
            Thread.sleep(250);
            ret = await(read.get());
        }
        return ret;
    }
}
