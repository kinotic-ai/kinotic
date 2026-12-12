package org.kinotic.test.tests.core.application;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kinotic.management.api.config.GiteaProperties;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.ProjectRepoToken;
import org.kinotic.management.api.services.GiteaStorageService;
import org.kinotic.management.internal.api.services.gitea.DefaultGiteaStorageService;
import org.kinotic.management.internal.api.services.gitea.GiteaClient;
import org.kinotic.management.internal.api.services.gitea.GiteaProjectRepoService;
import org.kinotic.management.internal.api.services.github.client.CreatedRepository;
import org.springframework.util.unit.DataSize;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises {@link GiteaProjectRepoService} against a real Gitea, the image compose.gitea.yml runs: what deleting a
 * project's repository leaves behind, which the {@code project-delete} job relies on, and what a repository refuses
 * and still does while a move to another host copies it, and when an organization has used its storage. Skips when
 * Docker is unavailable.
 */
class GiteaProjectRepoServiceIntegrationTest {

    private static final String ADMIN_PASSWORD = "kinotic-gitea-admin";
    // Gitea as its own container reaches it, which is where it pushes a repository to in these tests
    private static final String GITEA_FROM_ITSELF = "http://localhost:3000";
    private static final DataSize STORAGE_LIMIT = DataSize.ofKilobytes(256);

    private static GenericContainer<?> gitea;
    private static Vertx vertx;
    private static GiteaClient giteaClient;
    private static GiteaProjectRepoService repoService;
    private static GiteaProperties giteaProperties;
    private static String giteaUrl;
    private static final HttpClient http = HttpClient.newHttpClient();

    @BeforeAll
    static void setup() {
        Assumptions.assumeTrue(DockerClientFactory.instance().isDockerAvailable(),
                               "Docker is required for the Gitea integration test");

        gitea = new GenericContainer<>(giteaImageFromCompose())
                .withExposedPorts(3000)
                .withEnv("GITEA__security__INSTALL_LOCK", "true")
                .withEnv("GITEA__server__DISABLE_SSH", "true")
                .withEnv("GITEA__service__DISABLE_REGISTRATION", "true")
                .withEnv("GITEA__service__REQUIRE_SIGNIN_VIEW", "true")
                .withEnv("GITEA__database__DB_TYPE", "sqlite3")
                // the repository a test pushes to is on this same Gitea, which a deployment's never is
                .withEnv("GITEA__migrations__ALLOW_LOCALNETWORKS", "true")
                .withCommand("/bin/sh", "-c",
                             "gitea -c \"$GITEA_APP_INI\" migrate"
                             + " && gitea -c \"$GITEA_APP_INI\" admin user create --admin --must-change-password=false"
                             + " --username kinotic_admin --password " + ADMIN_PASSWORD
                             + " --email kinotic_admin@kinotic.invalid"
                             + " && exec gitea -c \"$GITEA_APP_INI\" web")
                .waitingFor(Wait.forHttp("/api/healthz").forPort(3000)
                                .withStartupTimeout(Duration.ofMinutes(3)));
        gitea.start();

        giteaUrl = "http://" + gitea.getHost() + ":" + gitea.getMappedPort(3000);
        vertx = Vertx.vertx();
        giteaProperties = new GiteaProperties().setApiUrl(giteaUrl)
                                               .setWorkloadBaseUrl(giteaUrl)
                                               .setWebhookBaseUrl(giteaUrl)
                                               .setAdminPassword(ADMIN_PASSWORD)
                                               .setOrganizationStorageLimit(STORAGE_LIMIT);
        KinoticManagementApiProperties properties = new KinoticManagementApiProperties();
        properties.getManagementApi().setApiBaseUrl(giteaUrl);
        giteaClient = new GiteaClient(vertx, giteaProperties);
        giteaClient.start();
        repoService = new GiteaProjectRepoService(vertx, giteaClient, giteaProperties, properties);
    }

    @AfterAll
    static void tearDown() {
        if (giteaClient != null) {
            giteaClient.stop();
        }
        if (vertx != null) {
            vertx.close();
        }
        if (gitea != null) {
            gitea.stop();
        }
    }

    @Test
    void deletingAProjectsRepositoryDeletesItAndTheAccountsItIsReachedThrough() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        ProjectRepoToken read = await(repoService.issueReadToken(project));
        ProjectRepoToken write = await(repoService.issueWriteToken(project));
        assertEquals(200, fetchStatus(project, read.getToken()));
        assertEquals(200, fetchStatus(project, write.getToken()));
        long accountsBefore = repositoryAccounts();

        await(repoService.deleteRepository(project));

        assertEquals(404, adminStatus("/api/v1/repos/" + project.getRepoFullName()));
        // a token of a deleted account is no credential at all
        assertEquals(401, fetchStatus(project, read.getToken()));
        assertEquals(401, fetchStatus(project, write.getToken()));
        assertEquals(accountsBefore - 2, repositoryAccounts());

        // a run that deletes the project again finds nothing left and still succeeds
        await(repoService.deleteRepository(project));
    }

    @Test
    void aTokenReachesTheRepositoryOfItsProjectAlone() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        Project other = projectWithRepository("org-" + suffix());

        ProjectRepoToken write = await(repoService.issueWriteToken(project));

        assertEquals(200, fetchStatus(project, write.getToken()));
        assertEquals(404, fetchStatus(other, write.getToken()));
        // the token is for Git alone: Gitea's API tells it nothing of the server's organizations or accounts
        assertEquals(403, tokenStatus("/api/v1/orgs/" + other.getOrganizationId(), write.getToken()));
        assertEquals(403, tokenStatus("/api/v1/admin/users", write.getToken()));
    }

    @Test
    void aRepositoryThatRefusesPushesIsStillCopiedAndAcceptsPushesAgain() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        Project target = emptyRepository("org-" + suffix());
        ProjectRepoToken targetWrite = await(repoService.issueWriteToken(target));
        targetWrite.setCloneUrl(GITEA_FROM_ITSELF + "/" + target.getRepoFullName() + ".git");

        await(repoService.denyPushes(project));
        // a second move of the same repository finds it refusing pushes already
        await(repoService.denyPushes(project));

        assertThrows(ExecutionException.class, () -> await(commit(project, "refused.txt")));
        await(repoService.pushRepository(project, targetWrite));
        // read as Git advertises it: Gitea's own record of a repository it was pushed to settles later
        assertTrue(adminBody("/" + target.getRepoFullName() + ".git/info/refs?service=git-upload-pack").contains("refs/heads/main"));

        await(repoService.allowPushes(project));
        await(commit(project, "accepted.txt"));
        // what the push left on Gitea is the repository alone, with no trace of the password it pushed with
        assertEquals("[]", adminBody("/api/v1/repos/" + project.getRepoFullName() + "/push_mirrors").trim());
    }

    @Test
    void aPushThatTheOtherHostRefusesFailsAndLeavesNoCredentialBehind() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        Project target = emptyRepository("org-" + suffix());
        ProjectRepoToken refused = new ProjectRepoToken("not-a-token", null,
                                                        GITEA_FROM_ITSELF + "/" + target.getRepoFullName() + ".git", "main");

        assertThrows(ExecutionException.class, () -> await(repoService.pushRepository(project, refused)));

        assertTrue(await(giteaClient.isRepositoryEmpty(target.getRepoFullName())));
        assertEquals("[]", adminBody("/api/v1/repos/" + project.getRepoFullName() + "/push_mirrors").trim());
    }

    @Test
    void anOrganizationHasRoomUntilItsRepositoriesReachTheLimit() throws Exception {
        GiteaStorageService storageService = new DefaultGiteaStorageService(giteaClient, giteaProperties);
        Project project = projectWithRepository("org-" + suffix());
        assertTrue(await(storageService.hasRoom(project.getOrganizationId())));
        assertTrue(await(storageService.hasRoom("org-" + suffix())), "an organization Gitea does not know has room");

        byte[] incompressible = new byte[2 * (int) STORAGE_LIMIT.toBytes()];
        new SecureRandom().nextBytes(incompressible);
        JsonObject file = new JsonObject().put("operation", "create")
                                          .put("path", "large.bin")
                                          .put("content", Base64.getEncoder().encodeToString(incompressible));
        await(giteaClient.changeFiles(project.getRepoFullName(), "main", "Add large.bin", new JsonArray().add(file)));

        // Gitea measures a repository after the commit that grew it
        boolean hasRoom = true;
        for (int attempt = 0; attempt < 60 && hasRoom; attempt++) {
            Thread.sleep(500);
            hasRoom = await(storageService.hasRoom(project.getOrganizationId()));
        }
        assertFalse(hasRoom);
    }

    /** A project of a new organization whose repository holds one commit. */
    private static Project projectWithRepository(String organizationId) throws Exception {
        Project ret = emptyRepository(organizationId);
        await(commit(ret, "first.txt"));
        return ret;
    }

    private static Project emptyRepository(String organizationId) throws Exception {
        await(giteaClient.ensureOrganization(organizationId));
        CreatedRepository repository = await(giteaClient.createRepository(organizationId, "main", null, true));
        Project ret = new Project();
        ret.setId(organizationId + ".app.main");
        ret.setOrganizationId(organizationId);
        ret.setRepoFullName(repository.fullName());
        ret.setRepoDefaultBranch("main");
        return ret;
    }

    private static Future<Void> commit(Project project, String path) {
        JsonObject file = new JsonObject().put("operation", "create")
                                          .put("path", path)
                                          .put("content", Base64.getEncoder().encodeToString(path.getBytes(StandardCharsets.UTF_8)));
        return giteaClient.changeFiles(project.getRepoFullName(), "main", "Add " + path, new JsonArray().add(file));
    }

    /** The status Gitea answers a fetch of the project's repository with, made with {@code token} as Git presents it. */
    private static int fetchStatus(Project project, String token) throws Exception {
        return status("/" + project.getRepoFullName() + ".git/info/refs?service=git-upload-pack",
                      basic(GiteaProperties.GIT_TOKEN_USERNAME, token));
    }

    private static int tokenStatus(String path, String token) throws Exception {
        return status(path, "token " + token);
    }

    private static int adminStatus(String path) throws Exception {
        return status(path, basic("kinotic_admin", ADMIN_PASSWORD));
    }

    private static String adminBody(String path) throws Exception {
        return send(path, basic("kinotic_admin", ADMIN_PASSWORD)).body();
    }

    /** How many accounts Gitea holds for repositories, each named {@code kr-} or {@code kw-} and a digest. */
    private static long repositoryAccounts() throws Exception {
        return await(giteaClient.findAllUsernames()).stream()
                                                    .filter(name -> name.startsWith("kr-") || name.startsWith("kw-"))
                                                    .count();
    }

    private static int status(String path, String authorization) throws Exception {
        return send(path, authorization).statusCode();
    }

    private static HttpResponse<String> send(String path, String authorization) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(giteaUrl + path))
                                         .header("Authorization", authorization)
                                         .GET()
                                         .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String basic(String username, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    private static <T> T await(Future<T> future) throws Exception {
        return future.toCompletionStage().toCompletableFuture().get(2, TimeUnit.MINUTES);
    }

    private static String suffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static DockerImageName giteaImageFromCompose() {
        Path compose = Path.of("../deployment/docker-compose/compose.gitea.yml");
        try {
            Matcher matcher = Pattern.compile("image:\\s*(gitea/gitea:[\\w.-]+)")
                                     .matcher(Files.readString(compose));
            if (!matcher.find()) {
                throw new IllegalStateException("No gitea/gitea image declared in " + compose);
            }
            return DockerImageName.parse(matcher.group(1));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + compose, e);
        }
    }

}
