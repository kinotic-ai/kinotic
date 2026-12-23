package org.kinotic.test.support.kinotic;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.InspectContainerResponse;
import com.github.dockerjava.api.command.InspectVolumeResponse;
import com.github.dockerjava.api.exception.NotFoundException;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.api.model.Network;
import org.kinotic.test.support.ContainerHealthChecker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.ComposeContainer;

import java.io.File;
import java.util.List;

/**
 * Test configuration that starts the Kinotic stack (Elasticsearch, its test settings, kinotic-migration, OpenFGA
 * with its system store, and Loki) via Docker Compose using compose.kinotic-test.yml.
 */
@Component
public class KinoticTestComposeBoostrap {
    private static final Logger log = LoggerFactory.getLogger(KinoticTestComposeBoostrap.class);

    private static final int ELASTICSEARCH_PORT = 9200;
    private static final int LOKI_PORT = 3100;
    private static final int MIMIR_PORT = 9009;
    private static final String PROJECT_NAME = "kinotic-test";
    // the label compose puts on every container, volume and network of a project, valued with the project's name
    private static final String COMPOSE_PROJECT_LABEL = "com.docker.compose.project";

    private static volatile boolean containersReady = false;
    private static final Object containerLock = new Object();

    public static ComposeContainer COMPOSE_CONTAINER;

    static {
        log.info("KinoticTestConfiguration: Preparing Docker Compose...");

        File composeDir = resolveComposeDir();
        File mainCompose = new File(composeDir, "compose.kinotic-test.yml");

        COMPOSE_CONTAINER = new ComposeContainer(mainCompose)
                .withOptions("--project-name", PROJECT_NAME)
                // with the engine's caches on, a check answers from a cached result for up to ten seconds after a
                // grant or revoke, which every test that changes access would wait out
                .withEnv("OPENFGA_CHECK_QUERY_CACHE_ENABLED", "false")
                .withEnv("OPENFGA_CHECK_ITERATOR_CACHE_ENABLED", "false")
                .withEnv("OPENFGA_SHARED_ITERATOR_ENABLED", "false")
                .withEnv("OPENFGA_CACHE_CONTROLLER_ENABLED", "false");


        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down Kinotic Compose containers...");
            try {
                if (containersReady) {
                    COMPOSE_CONTAINER.close();
                }
            } catch (Exception e) {
                log.warn("Error during compose shutdown", e);
            }
        }));
    }

    private static File resolveComposeDir() {
        return new File("../deployment/docker-compose").getAbsoluteFile();
    }

    public static void startContainersSynchronously() {
        log.info("Starting Kinotic Docker Compose...");
        try {
            removeLeftovers();
            COMPOSE_CONTAINER.start();
            waitForContainersToBeReady();
        } catch (Exception e) {
            log.error("Failed to start Kinotic Compose", e);
            throw new RuntimeException("Failed to start Kinotic Compose", e);
        }
    }

    /**
     * Removes whatever a previous run of the project left behind, so the stack starts from empty state: a run
     * killed before its shutdown hook leaves the project's containers, networks and named volumes, and an up
     * over the Elasticsearch volume would serve the migration already applied to it and the directory entries
     * another build wrote.
     */
    private static void removeLeftovers() {
        DockerClient docker = DockerClientFactory.instance().client();
        List<String> project = List.of(COMPOSE_PROJECT_LABEL + "=" + PROJECT_NAME);
        for (Container container : docker.listContainersCmd().withShowAll(true).withLabelFilter(project).exec()) {
            log.info("Removing the container {} a previous run left behind", container.getNames()[0]);
            docker.removeContainerCmd(container.getId()).withForce(true).withRemoveVolumes(true).exec();
        }
        for (InspectVolumeResponse volume : docker.listVolumesCmd().withFilter("label", project).exec().getVolumes()) {
            log.info("Removing the volume {} a previous run left behind", volume.getName());
            docker.removeVolumeCmd(volume.getName()).exec();
        }
        for (Network network : docker.listNetworksCmd().withFilter("label", project).exec()) {
            log.info("Removing the network {} a previous run left behind", network.getName());
            docker.removeNetworkCmd(network.getId()).exec();
        }
    }

    private static void waitForContainersToBeReady() {
        try {
            String esHost = KinoticTestComposeBoostrap.getElasticsearchHost();
            int esPort = KinoticTestComposeBoostrap.getElasticsearchPort();
            boolean esReady = ContainerHealthChecker.waitForContainerHealth(
                "kinotic-elasticsearch",
                () -> ContainerHealthChecker.isElasticsearchHealthy(esHost, esPort),
                60, 2000
            );
            if (!esReady) {
                throw new RuntimeException("kinotic-elasticsearch failed to become ready");
            }

            waitForContainerToComplete("kinotic-elasticsearch-test-settings");
            waitForContainerToComplete("kinotic-migration");
            // the system store, which the authorization services look up by name and never create
            waitForContainerToComplete("openfga-init");

            boolean lokiReady = ContainerHealthChecker.waitForContainerHealth(
                "loki",
                () -> ContainerHealthChecker.isGrafanaBackendReady("127.0.0.1", LOKI_PORT),
                90, 2000
            );
            if (!lokiReady) {
                throw new RuntimeException("loki failed to become ready");
            }

            boolean mimirReady = ContainerHealthChecker.waitForContainerHealth(
                "mimir",
                () -> ContainerHealthChecker.isGrafanaBackendReady("127.0.0.1", MIMIR_PORT),
                90, 2000
            );
            if (!mimirReady) {
                throw new RuntimeException("mimir failed to become ready");
            }

            synchronized (containerLock) {
                containersReady = true;
                containerLock.notifyAll();
            }
            log.info("Kinotic Compose stack is ready");
        } catch (Exception e) {
            log.error("Failed waiting for containers", e);
            throw new RuntimeException("Failed waiting for Kinotic Compose", e);
        }
    }

    private static void waitForContainerToComplete(String containerName) {
        final long timeoutMs = 600_000L; // 10 minutes
        final long pollIntervalMs = 2_000L;

        log.info("Waiting for '{}' container to complete...", containerName);

        DockerClient dockerClient = DockerClientFactory.instance().client();
        long deadline = System.currentTimeMillis() + timeoutMs;

        while (System.currentTimeMillis() < deadline) {
            boolean stopped = false;
            Long exitCode = null;
            try {
                InspectContainerResponse inspect =
                    dockerClient.inspectContainerCmd(containerName).exec();

                InspectContainerResponse.ContainerState state = inspect.getState();
                if (state == null) {
                    log.debug("Container '{}' has no state yet, retrying...", containerName);
                } else if (Boolean.TRUE.equals(state.getRunning())) {
                    log.debug("Container '{}' is still running...", containerName);
                } else {
                    stopped = true;
                    exitCode = state.getExitCodeLong();
                }
            } catch (NotFoundException e) {
                log.debug("Container '{}' not found yet, retrying...", containerName);
            } catch (Exception e) {
                log.warn("Error while inspecting '{}' container: {}", containerName, e.getMessage());
            }

            // Decided outside the try: throwing inside it is caught by the catch-all above, which
            // turns a failed migration into a poll that runs until the deadline
            if (stopped) {
                if (exitCode != null && exitCode == 0) {
                    log.info("Container '{}' completed successfully", containerName);
                    return;
                }
                throw new RuntimeException(
                    containerName + " container exited with code " + exitCode);
            }

            try {
                Thread.sleep(pollIntervalMs);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(
                    "Interrupted while waiting for " + containerName + " container to complete", ie);
            }
        }

        throw new RuntimeException(
            "Timed out waiting for " + containerName + " container to complete");
    }

    public static void waitForContainersReady() {
        synchronized (containerLock) {
            while (!containersReady) {
                try {
                    containerLock.wait(30000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Interrupted waiting for Kinotic Compose", e);
                }
            }
        }
    }

    public static void ensureContainersReady() {
        if (!containersReady) {
            throw new IllegalStateException("Kinotic Compose is not ready. Call waitForContainersReady() first.");
        }
    }

    public static boolean areContainersRunning() {
        return containersReady;
    }

    public static boolean areContainersReady() {
        return containersReady;
    }

    public static String getElasticsearchHost() {
        return "127.0.0.1";
    }

    public static int getElasticsearchPort() {
        return ELASTICSEARCH_PORT;
    }

    public static String getLokiUrl() {
        return "http://127.0.0.1:" + LOKI_PORT;
    }

}
