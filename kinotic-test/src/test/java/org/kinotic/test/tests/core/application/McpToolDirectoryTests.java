package org.kinotic.test.tests.core.application;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.kinotic.core.api.crud.CursorPageable;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.directory.McpToolDefinition;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.core.api.directory.ServiceDirectoryStrategy;
import org.kinotic.core.api.event.CRI;
import org.kinotic.core.api.event.EventBusService;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.test.support.kinotic.KinoticTestBase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.util.List;

/**
 * Verifies the MCP-exposed platform services land in the service directory when the full stack boots: schema
 * generation, tool minting, the Elasticsearch upsert, and the liveness marking all have to succeed for a tool
 * to appear in a listing.
 */
@SpringBootTest
public class McpToolDirectoryTests extends KinoticTestBase {

    private static final String PROJECT_SERVICE = "management-api~org.kinotic.management.api.services.ProjectService";
    private static final String APPLICATION_SERVICE = "management-api~org.kinotic.management.api.services.ApplicationService";
    private static final String MICROSERVICE_DEPLOYMENT_SERVICE = "management-api~org.kinotic.management.api.services.deployment.MicroserviceDeploymentService";
    private static final String REPO_CREDENTIAL_SERVICE = "management-api~org.kinotic.management.api.services.github.ProjectRepoCredentialService";
    private static final String JOB_MONITORING_SERVICE = "management-api~org.kinotic.management.api.services.JobMonitoringService";
    private static final String LOG_SERVICE = "management-api~org.kinotic.management.api.services.telemetry.LogService";

    private static final String FIND_PROJECTS_BY_REPO = KinoticUtil.mcpToolName(PROJECT_SERVICE, "findByRepoFullName");
    private static final String GET_LOGIN_METHODS = KinoticUtil.mcpToolName(APPLICATION_SERVICE, "getLoginMethods");
    private static final String COUNT_APPLICATIONS = KinoticUtil.mcpToolName(APPLICATION_SERVICE, "count");
    // a service in a sub-package publishes in the zone its own package-info declares
    private static final String FIND_MICROSERVICE_DEPLOYMENTS = KinoticUtil.mcpToolName(MICROSERVICE_DEPLOYMENT_SERVICE, "findAllForProject");
    private static final String ISSUE_WRITE_TOKEN = KinoticUtil.mcpToolName(REPO_CREDENTIAL_SERVICE, "issueWriteToken");
    // each node publishes its own instance of JobMonitoringService, scoped by its node id
    private static final String FIND_JOB_RUN = KinoticUtil.mcpToolName(JOB_MONITORING_SERVICE, "findJobRun");
    private static final String WATCH_JOB_RUN = KinoticUtil.mcpToolName(JOB_MONITORING_SERVICE, "watch");
    private static final String FIND_WORKLOAD_LOG = KinoticUtil.mcpToolName(LOG_SERVICE, "findWorkloadLog");

    @Autowired
    private ServiceDirectory serviceDirectory;

    @Autowired
    private EventBusService eventBusService;

    @Autowired
    private ServiceDirectoryStrategy directoryStrategy;

    @Test
    public void mcpExposedServicesArePublishedAndListed() throws Exception {
        // the directory publishes on ApplicationReadyEvent and liveness flips entries online one at a
        // time, so the poll must wait for every expected tool before asserting anything
        List<String> expected = List.of(FIND_PROJECTS_BY_REPO, GET_LOGIN_METHODS, FIND_MICROSERVICE_DEPLOYMENTS, COUNT_APPLICATIONS,
                                      ISSUE_WRITE_TOKEN, FIND_JOB_RUN, FIND_WORKLOAD_LOG);
        CursorPageable pageable = Pageable.create(null, 1000, Sort.by("id"));
        List<McpToolDefinition> tools = List.of();
        List<String> names = List.of();
        long deadline = System.currentTimeMillis() + 30_000;
        while (System.currentTimeMillis() < deadline && !names.containsAll(expected)) {
            tools = serviceDirectory.findMcpToolsCallableBy(null, null, pageable)
                                    .await()
                                    .getTools();
            names = tools.stream().map(McpToolDefinition::getName).toList();
            if (!names.containsAll(expected)) {
                Thread.sleep(1000);
            }
        }

        Assertions.assertTrue(names.containsAll(expected),
                              "timed out waiting for " + expected + " in the directory listing, got: " + names
                                      + "; entries: " + entries() + "; active addresses: " + activeAddresses());

        // the description leads with the tool's title, then the Javadoc of ApplicationService's own count
        McpToolDefinition countApplications = tools.stream()
                                                   .filter(tool -> tool.getName().equals(COUNT_APPLICATIONS))
                                                   .findFirst()
                                                   .orElseThrow();
        Assertions.assertEquals("Application Service Count: Returns the number of applications the caller may see: those the caller may "
                                + "read, and those containing a project or an entity definition the caller may read.",
                                countApplications.getDescription());

        // a tool call names no instance, so a scoped service's tool is addressed where any instance answers;
        // a listing leaves the address out, so the tool is resolved as a call resolves it
        McpToolDefinition findJobRun = serviceDirectory.findMcpToolByName(FIND_JOB_RUN, null, null).await();
        Assertions.assertFalse(CRI.create(findJobRun.getCri()).hasScope(), findJobRun.getCri());
        // a function only the instance running the job can answer stays off the listing
        Assertions.assertFalse(names.contains(WATCH_JOB_RUN));

        // the tools that diagnose a failed deployment are served as safe to call unattended
        for (String readOnly : List.of(FIND_JOB_RUN, FIND_WORKLOAD_LOG)) {
            McpToolDefinition tool = tools.stream().filter(t -> t.getName().equals(readOnly)).findFirst().orElseThrow();
            Assertions.assertTrue(tool.getAnnotations().isReadOnlyHint(), tool.getTitle() + " " + tool.getAnnotations());
        }
    }

    @Test
    public void livenessObservedBeforeTheLastVerificationIsDeclined() throws Exception {
        // the reconcile stamps every entry with the time of its snapshot
        serviceDirectory.reconcileLiveness().await();
        ServiceDirectoryEntry verified = entry(PROJECT_SERVICE);
        Assertions.assertTrue(verified.isOnline(), describe(verified));

        // an offline observation a node made before the snapshot, landing after it: the node whose
        // services stopped, answered by the node whose services started
        directoryStrategy.setOnline(PROJECT_SERVICE, false, Instant.ofEpochMilli(verified.getLivenessVerifiedAt() - 1)).await();
        Assertions.assertTrue(entry(PROJECT_SERVICE).isOnline(), "the earlier observation is not the last word");

        // an observation made after the snapshot is
        directoryStrategy.setOnline(PROJECT_SERVICE, false, Instant.now()).await();
        Assertions.assertFalse(entry(PROJECT_SERVICE).isOnline());
        serviceDirectory.reconcileLiveness().await();
        Assertions.assertTrue(entry(PROJECT_SERVICE).isOnline(), "the cluster's registrations are the latest word");
    }

    private ServiceDirectoryEntry entry(String id) throws Exception {
        return serviceDirectory.findEntriesScopedTo(null, null, Pageable.create(0, 100, Sort.by("id")))
                               .await()
                               .getContent()
                               .stream()
                               .filter(entry -> id.equals(entry.getId()))
                               .findFirst()
                               .orElseThrow(() -> new AssertionError("no directory entry " + id));
    }

    // The listing shows only online entries with tools, so the failure message says which entries exist,
    // whether each is online, and which service addresses have a listener, to tell a publish that never
    // happened from an entry liveness never marked
    private List<String> entries() throws Exception {
        return serviceDirectory.findEntriesScopedTo(null, null, Pageable.create(0, 100, Sort.by("id")))
                               .await()
                               .getContent()
                               .stream()
                               .map(McpToolDirectoryTests::describe)
                               .toList();
    }

    private static String describe(ServiceDirectoryEntry entry) {
        return entry.getId() + "{online=" + entry.isOnline()
                + ", tools=" + (entry.getMcpTools() == null ? 0 : entry.getMcpTools().size())
                + ", lastStatusChange=" + entry.getLastStatusChange()
                + ", livenessVerifiedAt=" + entry.getLivenessVerifiedAt() + "}";
    }

    private List<String> activeAddresses() throws Exception {
        return eventBusService.activeServiceAddresses().await().stream().sorted().toList();
    }

}
