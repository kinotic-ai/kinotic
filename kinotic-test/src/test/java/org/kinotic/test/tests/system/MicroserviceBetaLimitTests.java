package org.kinotic.test.tests.system;

import io.vertx.core.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.ServiceRegistry;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.services.security.ParticipantIdentityService;
import org.kinotic.grind.api.repositories.JobRunRepository;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.model.deployment.DeploymentState;
import org.kinotic.management.api.model.deployment.DeploymentStatusType;
import org.kinotic.management.api.model.deployment.MicroserviceArtifact;
import org.kinotic.management.api.model.deployment.MicroserviceDeployment;
import org.kinotic.management.api.model.deployment.ProjectArtifacts;
import org.kinotic.management.api.model.deployment.ProjectDeployment;
import org.kinotic.management.api.model.workload.Workload;
import org.kinotic.management.api.model.workload.WorkloadStatus;
import org.kinotic.management.api.repositories.MicroserviceDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectDeploymentRepository;
import org.kinotic.management.api.repositories.ProjectRepository;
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
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The beta limit of one microservice per application, as a deploy run reports it. The run is the one the project
 * worker starts, on a stub node whose sync ends at once; a project on Gitea gives it a repository token without
 * a Gitea to reach.
 */
@SpringBootTest(properties = {"kinotic.managementApi.betaLimits.maxMicroservicesPerApplication=1",
                              "kinotic.managementApi.gitea.apiUrl=http://localhost:1",
                              "kinotic.managementApi.gitea.workloadGitBaseUrl=http://localhost:1/git",
                              "kinotic.managementApi.gitea.webhookBaseUrl=http://localhost:1",
                              "kinotic.managementApi.gitea.adminPassword=unused"})
public class MicroserviceBetaLimitTests extends KinoticTestBase {

    private static final String COMMIT = "0123456789abcdef0123456789abcdef01234567";
    private static final String NODE_ID = "beta-limit-node";

    @Autowired
    private MicroserviceDeploymentRepository microservices;

    @Autowired
    private ProjectDeploymentRepository projectDeployments;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private VmNodeOrchestrationService nodeOrchestration;

    @Autowired
    private VmNodeRepository nodes;

    @Autowired
    private WorkloadRepository workloads;

    @Autowired
    private JobRunRepository jobRuns;

    @Autowired
    private ParticipantIdentityService identities;

    @Autowired
    private ServiceRegistry serviceRegistry;

    private final String applicationId = "beta-limit-app-" + suffix();
    private final String projectId = applicationId + "-main";
    private final String otherProjectId = applicationId + "-other";

    @BeforeEach
    public void registerNode() throws Exception {
        await(runAsNode(NODE_ID, () -> nodeOrchestration.registerNode(NodeFixtures.registration(NODE_ID, 4, 4096, 10240))));
        StubVmManager vmManager = new StubVmManager();
        vmManager.onStart = _ -> {
            vmManager.completeRun(WorkloadStatus.STOPPED, 0);
            return Future.succeededFuture();
        };
        await(serviceRegistry.register(NodeFixtures.vmManagerAddress(NODE_ID), VmManager.class, vmManager));
    }

    @AfterEach
    public void removeCreatedRecords() throws Exception {
        ProjectDeployment deployment = await(projectDeployments.findById(projectId, TEST_ORG_ID));
        if (deployment != null) {
            await(projectDeployments.deleteByIdSync(projectId, TEST_ORG_ID));
            if (deployment.getLastJobRunId() != null) {
                await(jobRuns.deleteByIdSync(deployment.getLastJobRunId()));
            }
            if (deployment.getSyncMachineIdentityId() != null) {
                await(runAsOrganization(() -> identities.deleteById(deployment.getSyncMachineIdentityId())));
            }
        }
        await(projects.deleteByIdSync(projectId, TEST_ORG_ID));
        for (MicroserviceDeployment microservice : await(microservices.findAllForApplication(applicationId, TEST_ORG_ID))) {
            await(microservices.deleteByIdSync(microservice.getId()));
        }
        await(serviceRegistry.unregister(NodeFixtures.vmManagerAddress(NODE_ID)));
        for (Workload workload : await(workloads.findAllForNode(NODE_ID, Pageable.create(0, 100, null))).getContent()) {
            await(workloads.deleteById(workload.getId()));
        }
        await(nodes.deleteByIdSync(NODE_ID));
    }

    @Test
    public void aMicroserviceOfAnotherProjectIsCountedWithoutBeingNamed() throws Exception {
        String id = otherProjectId + "-payroll";
        MicroserviceDeployment running = new MicroserviceDeployment().setId(id)
                                                                     .setOrganizationId(TEST_ORG_ID)
                                                                     .setApplicationId(applicationId)
                                                                     .setProjectId(otherProjectId)
                                                                     .setName("payroll")
                                                                     .setCreated(new Date())
                                                                     .setUpdated(new Date());
        await(microservices.updateDesired(id, new DeploymentState(DeploymentStatusType.DEPLOYED, COMMIT), running, "push"));

        String failure = failureDeploying("worker");

        assertTrue(failure.contains("at most 1 microservice, and deploying this commit would give it 2: worker in this commit,"
                                            + " and 1 microservice in another project of this application."), failure);
        assertTrue(failure.contains("into a microservice the application already runs"), failure);
        assertFalse(failure.contains("payroll") || failure.contains(otherProjectId), failure);
    }

    @Test
    public void aCommitWithTooManyMicroservicesIsToldToCombineThem() throws Exception {
        String failure = failureDeploying("api", "worker");

        assertTrue(failure.contains("would give it 2: api, worker in this commit. Put the services of this commit into 1 microservice under"), failure);
    }

    /** Deploys a commit with the given microservices and answers the failure its project then reports. */
    private String failureDeploying(String... names) throws Exception {
        Project project = new Project();
        project.setId(projectId);
        project.setOrganizationId(TEST_ORG_ID);
        project.setApplicationId(applicationId);
        project.setName(projectId);
        project.setRepoHost(RepoHostType.GITEA);
        project.setRepoFullName(TEST_ORG_ID + "/" + projectId);
        project.setRepoDefaultBranch("main");
        await(projects.createSync(project, TEST_ORG_ID));
        ProjectDeployment upsert = new ProjectDeployment().setId(projectId)
                                                          .setOrganizationId(TEST_ORG_ID)
                                                          .setApplicationId(applicationId)
                                                          .setNodeId(NODE_ID)
                                                          .setHostDir("/srv/" + projectId)
                                                          .setArtifacts(new ProjectArtifacts(COMMIT, Stream.of(names).map(name -> new MicroserviceArtifact(name, "packages/microservices/" + name, "index.ts", List.of())).toList(), List.of(), null))
                                                          .setCreated(new Date())
                                                          .setUpdated(new Date());
        await(projectDeployments.updateDesired(projectId, TEST_ORG_ID, new DeploymentState(DeploymentStatusType.RUNNING, COMMIT), upsert, "push of " + COMMIT));

        ProjectDeployment deployment = await(projectDeployments.findById(projectId, TEST_ORG_ID));
        // the master calls the project's worker within seconds, and again once the run it started has ended
        long deadline = System.currentTimeMillis() + 60_000;
        // the observed phase is written after the failure message, so a deployment that reports FAILED has both
        while (!hasFailed(deployment) && System.currentTimeMillis() < deadline) {
            Thread.sleep(250);
            deployment = await(projectDeployments.findById(projectId, TEST_ORG_ID));
        }
        assertTrue(hasFailed(deployment), "The deployment did not fail within a minute");
        return deployment.getFailureMessage();
    }

    private static boolean hasFailed(ProjectDeployment deployment) {
        DeploymentState observed = deployment.getState().getObserved();
        return observed != null && observed.phase() == DeploymentStatusType.FAILED;
    }
}
