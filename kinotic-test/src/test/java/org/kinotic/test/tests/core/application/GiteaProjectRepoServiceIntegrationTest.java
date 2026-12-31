package org.kinotic.test.tests.core.application;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import java.util.List;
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
import org.kinotic.core.api.crud.Page;
import org.kinotic.management.api.model.ProjectRepoToken;
import org.kinotic.management.api.model.git.GitCommit;
import org.kinotic.management.api.model.git.GitEntry;
import org.kinotic.management.api.model.git.GitEntryType;
import org.kinotic.management.api.model.git.GitFile;
import org.kinotic.management.api.model.git.GitRef;
import org.kinotic.management.api.model.git.GitRefType;
import org.kinotic.management.api.services.ProjectCodeService;
import org.kinotic.management.api.services.GiteaStorageService;
import org.kinotic.management.internal.api.model.GitFileChange;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises {@link GiteaProjectRepoService} against a real Gitea, the image compose.gitea.yml runs: what the tokens it
 * issues grant, what the credential a granted request is forwarded with reaches, what deleting a project's
 * repository leaves behind, which the {@code project-delete} job relies on, what a repository refuses and still does
 * while a move to another host copies it, and when an organization has used its storage; and what
 * {@link GiteaClient} reads of a repository's code. Skips when Docker is unavailable.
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
                                               .setWorkloadGitBaseUrl(giteaUrl)
                                               .setWebhookBaseUrl(giteaUrl)
                                               .setAdminPassword(ADMIN_PASSWORD)
                                               .setOrganizationStorageLimit(STORAGE_LIMIT);
        KinoticManagementApiProperties properties = new KinoticManagementApiProperties();
        properties.getManagementApi().setApiBaseUrl(giteaUrl);
        giteaClient = new GiteaClient(vertx, giteaProperties);
        giteaClient.start();
        repoService = new GiteaProjectRepoService(giteaClient, giteaProperties, properties);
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
    void deletingAProjectsRepositoryDeletesIt() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        assertEquals(200, fetchStatus(project));

        await(repoService.deleteRepository(project));

        assertEquals(404, fetchStatus(project));
        // a run that deletes the project again finds nothing left and still succeeds
        await(repoService.deleteRepository(project));
    }

    @Test
    void theFilesOfAProjectsRepositoryAreListedReadAndCommitted() throws Exception {
        Project project = projectWithRepository("org-" + suffix());

        String first = await(repoService.findHead(project));
        assertEquals(List.of("first.txt"), await(repoService.findFiles(project, first)).paths());
        assertEquals("first.txt", await(repoService.findFile(project, first, "first.txt")));
        assertNull(await(repoService.findFile(project, first, "absent.txt")));

        String changed = await(repoService.commitFiles(project, first, "Change the files", List.of(
                new GitFileChange("first.txt", "changed"),
                new GitFileChange("src/new file.txt", "new"),
                new GitFileChange("absent.txt", null))));

        assertEquals(changed, await(repoService.findHead(project)));
        GitCommit latest = await(repoService.findCommits(project, 1)).getFirst();
        assertEquals(changed, latest.getSha());
        assertEquals("Change the files", latest.getMessage().strip());
        assertTrue(latest.getChanges().stream().anyMatch(change -> change.endsWith(" first.txt")), latest.getChanges().toString());
        assertEquals(List.of(changed, first), await(repoService.findCommits(project, 2)).stream().map(GitCommit::getSha).toList());
        String diff = await(repoService.findCommitDiff(project, changed));
        assertTrue(diff.contains("+changed") && diff.contains("src/new file.txt"), diff);
        assertEquals(List.of("first.txt", "src/new file.txt"), await(repoService.findFiles(project, changed)).paths().stream().sorted().toList());
        assertEquals("changed", await(repoService.findFile(project, changed, "first.txt")));
        assertEquals("new", await(repoService.findFile(project, changed, "src/new file.txt")));
        // a commit still lists and reads the files as they were
        assertEquals(List.of("first.txt"), await(repoService.findFiles(project, first)).paths());
        assertEquals("first.txt", await(repoService.findFile(project, first, "first.txt")));

        // a change made to a file as it was before someone else changed it is refused
        assertThrows(Exception.class, () -> await(repoService.commitFiles(project, first, "Change a stale file", List.of(
                new GitFileChange("first.txt", "stale")))));
        assertEquals("changed", await(repoService.findFile(project, await(repoService.findHead(project)), "first.txt")));

        String deleted = await(repoService.commitFiles(project, changed, "Delete a file", List.of(new GitFileChange("first.txt", null))));

        assertEquals(List.of("src/new file.txt"), await(repoService.findFiles(project, deleted)).paths());
        // a path that leaves the repository reaches nothing, whichever repository it names
        assertThrows(IllegalArgumentException.class, () -> repoService.findFile(project, changed, "../../other/main/raw/first.txt"));
    }

    @Test
    void aTokenGrantsItsAccessToTheRepositoryOfItsProjectAlone() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        Project other = projectWithRepository("org-" + suffix());

        String read = await(repoService.issueReadToken(project)).getToken();
        String write = await(repoService.issueWriteToken(project)).getToken();

        assertTrue(repoService.permits(read, project.getRepoFullName(), false));
        assertFalse(repoService.permits(read, project.getRepoFullName(), true));
        assertTrue(repoService.permits(write, project.getRepoFullName(), false));
        assertTrue(repoService.permits(write, project.getRepoFullName(), true));
        assertFalse(repoService.permits(write, other.getRepoFullName(), false));
        assertFalse(repoService.permits(write, other.getRepoFullName(), true));
        // names that hold the repository's, or that Gitea reads as it or as something of it
        String name = project.getRepoFullName();
        assertFalse(repoService.permits(write, name + ".wiki", false));
        assertFalse(repoService.permits(write, name + "-2", false));
        assertFalse(repoService.permits(write, "x" + name, false));
        assertFalse(repoService.permits(write, name.substring(0, name.length() - 1), false));
        assertFalse(repoService.permits(write, name.toUpperCase(), false));
        assertFalse(repoService.permits(write, name.replace("/", "/../" + project.getOrganizationId() + "/"), false));
    }

    @Test
    void aTokenThatWasNotIssuedGrantsNothing() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        Project other = projectWithRepository("org-" + suffix());
        String read = await(repoService.issueReadToken(project)).getToken();
        String write = await(repoService.issueWriteToken(other)).getToken();
        String readClaims = read.substring(0, read.lastIndexOf('.'));
        String writeSignature = write.substring(write.lastIndexOf('.'));

        // the claims of one token under the signature of another
        assertFalse(repoService.permits(readClaims + writeSignature, project.getRepoFullName(), false));
        assertFalse(repoService.permits(readClaims, project.getRepoFullName(), false));
        assertFalse(repoService.permits("not a token", project.getRepoFullName(), false));
        assertFalse(repoService.permits("", project.getRepoFullName(), false));
        // a token another deployment issued, which signs with another secret
        GiteaProperties elsewhere = new GiteaProperties().setAdminPassword("another-password").setWorkloadGitBaseUrl(giteaUrl);
        String foreign = await(new GiteaProjectRepoService(giteaClient, elsewhere, new KinoticManagementApiProperties())
                                       .issueReadToken(project)).getToken();
        assertFalse(repoService.permits(foreign, project.getRepoFullName(), false));
    }

    @Test
    void aRepositoryThatRefusesPushesIsStillCopiedAndAcceptsPushesAgain() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        Project target = emptyRepository("org-" + suffix());
        // Gitea reads a token of an account as its Git password, as GitHub does
        ProjectRepoToken targetWrite = new ProjectRepoToken(await(repoService.findGiteaAuthorization()).substring("token ".length()), null,
                                                            GITEA_FROM_ITSELF + "/" + target.getRepoFullName() + ".git", "main");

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

    @Test
    void aRepositoryIsReadAtItsBranchesTagsAndCommits() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        String name = project.getRepoFullName();
        post("/api/v1/repos/" + name + "/tags", new JsonObject().put("tag_name", "v1").put("target", "main"));
        post("/api/v1/repos/" + name + "/branches",
             new JsonObject().put("new_branch_name", "feature/next").put("old_branch_name", "main"));
        byte[] large = new byte[(int) ProjectCodeService.MAX_FILE_SIZE + 1];
        Arrays.fill(large, (byte) 'a');
        await(giteaClient.changeFiles(name, "feature/next", "Add sources", new JsonArray()
                .add(file("src/a dir/ü#?+.ts", "const x = 1\n".getBytes(StandardCharsets.UTF_8)))
                .add(file("src/logo.bin", new byte[]{'a', 0, 'b'}))
                .add(file("src/large.txt", large))
                .add(file("src/large.bin", new byte[large.length]))
                .add(file("zebra.txt", "z".getBytes(StandardCharsets.UTF_8)))));

        List<GitRef> refs = await(giteaClient.findRefs(name));
        assertEquals(List.of("feature/next", "main", "v1"), refs.stream().map(GitRef::getName).toList());
        assertEquals(List.of(GitRefType.BRANCH, GitRefType.BRANCH, GitRefType.TAG),
                     refs.stream().map(GitRef::getType).toList());
        String tagged = refs.get(2).getCommitSha();
        assertEquals(refs.get(1).getCommitSha(), tagged);
        assertNotEquals(refs.get(0).getCommitSha(), tagged);

        // the tag and the commit it names hold what main did when it was tagged
        assertEquals(List.of("first.txt"), names(await(giteaClient.findEntries(name, "v1", ""))));
        assertEquals(List.of("first.txt"), names(await(giteaClient.findEntries(name, tagged, ""))));
        List<GitEntry> root = await(giteaClient.findEntries(name, "feature/next", ""));
        assertEquals(List.of("src", "first.txt", "zebra.txt"), names(root));
        assertEquals(GitEntryType.DIRECTORY, root.get(0).getType());
        assertEquals(GitEntryType.FILE, root.get(1).getType());
        assertEquals(List.of("a dir", "large.bin", "large.txt", "logo.bin"), names(await(giteaClient.findEntries(name, "feature/next", "src"))));
        GitEntry nested = await(giteaClient.findEntries(name, "feature/next", "src/a dir")).get(0);
        assertEquals("src/a dir/ü#?+.ts", nested.getPath());
        assertEquals(12, nested.getSize());

        GitFile text = await(giteaClient.findFile(name, "feature/next", nested.getPath()));
        assertEquals("const x = 1\n", text.getContent());
        assertFalse(text.isBinary());
        assertEquals(12, text.getSize());
        GitFile binary = await(giteaClient.findFile(name, "feature/next", "src/logo.bin"));
        assertTrue(binary.isBinary());
        assertNull(binary.getContent());
        GitFile largeBinary = await(giteaClient.findFile(name, "feature/next", "src/large.bin"));
        assertTrue(largeBinary.isBinary());
        assertNull(largeBinary.getContent());
        GitFile tooLarge = await(giteaClient.findFile(name, "feature/next", "src/large.txt"));
        assertFalse(tooLarge.isBinary());
        assertNull(tooLarge.getContent());
        assertEquals(large.length, tooLarge.getSize());

        // what the ref does not hold
        assertNull(await(giteaClient.findFile(name, "main", "zebra.txt")));
        assertTrue(await(giteaClient.findEntries(name, "main", "src")).isEmpty());
        assertTrue(await(giteaClient.findEntries(name, "no-such-ref", "")).isEmpty());
        // a path that names the other sort of entry, and one that leaves the repository
        assertThrows(ExecutionException.class, () -> await(giteaClient.findEntries(name, "main", "first.txt")));
        assertThrows(ExecutionException.class, () -> await(giteaClient.findFile(name, "feature/next", "src")));
        assertThrows(IllegalArgumentException.class, () -> giteaClient.findFile(name, "main", "../main/first.txt"));
        assertThrows(IllegalArgumentException.class, () -> giteaClient.findEntries(name, "main", "src//a"));

        Page<GitCommit> newest = await(giteaClient.findCommits(name, "feature/next", "", 0, 1));
        assertEquals(2, newest.getTotalElements());
        assertEquals(1, newest.getContent().size());
        assertEquals("Add sources", newest.getContent().get(0).getMessage().trim());
        assertEquals(refs.get(0).getCommitSha(), newest.getContent().get(0).getSha());
        assertEquals("kinotic_admin", newest.getContent().get(0).getAuthorName());
        assertNotNull(newest.getContent().get(0).getAuthored());
        Page<GitCommit> older = await(giteaClient.findCommits(name, "feature/next", "", 1, 1));
        assertEquals(tagged, older.getContent().get(0).getSha());
        // only the first commit changed first.txt, and main has only that commit
        assertEquals(List.of(tagged), await(giteaClient.findCommits(name, "feature/next", "first.txt", 0, 10))
                .getContent().stream().map(GitCommit::getSha).toList());
        assertEquals(1, await(giteaClient.findCommits(name, "main", "", 0, 10)).getTotalElements());
    }

    @Test
    void commitsArePagedInTheSizeAskedForWithAndWithoutAPath() throws Exception {
        Project project = emptyRepository("org-" + suffix());
        String name = project.getRepoFullName();
        // more commits than one of Gitea's own pages holds, each adding a file to the same directory
        int count = 2 * ProjectCodeService.MAX_COMMIT_PAGE_SIZE + 5;
        for (int i = 1; i <= count; i++) {
            await(commit(project, "dir/file-" + i));
        }

        for (String path : List.of("", "dir")) {
            for (int pageSize : List.of(20, ProjectCodeService.MAX_COMMIT_PAGE_SIZE)) {
                List<String> messages = new ArrayList<>();
                Page<GitCommit> page;
                int pageNumber = 0;
                do {
                    page = await(giteaClient.findCommits(name, "main", path, pageNumber++, pageSize));
                    assertEquals(count, page.getTotalElements());
                    assertTrue(page.getContent().size() <= pageSize);
                    page.getContent().forEach(each -> messages.add(each.getMessage().trim()));
                } while (!page.getContent().isEmpty());
                // every commit once, newest first, whatever the page size
                List<String> expected = new ArrayList<>();
                for (int i = count; i >= 1; i--) {
                    expected.add("Add dir/file-" + i);
                }
                assertEquals(expected, messages);
            }
        }
        assertThrows(IllegalArgumentException.class,
                     () -> giteaClient.findCommits(name, "main", "", 0, ProjectCodeService.MAX_COMMIT_PAGE_SIZE + 1));
    }

    @Test
    void aRepositoryWithNoCommitHasNothingToRead() throws Exception {
        Project project = emptyRepository("org-" + suffix());
        String name = project.getRepoFullName();

        assertTrue(await(giteaClient.findRefs(name)).isEmpty());
        assertTrue(await(giteaClient.findEntries(name, "main", "")).isEmpty());
        assertNull(await(giteaClient.findFile(name, "main", "first.txt")));
        Page<GitCommit> commits = await(giteaClient.findCommits(name, "main", "", 0, 10));
        assertTrue(commits.getContent().isEmpty());
        assertEquals(0, commits.getTotalElements());
    }

    @Test
    void aPushWebhookWhoseUrlChangedIsReplacedNotDuplicated() throws Exception {
        Project project = projectWithRepository("org-" + suffix());
        String address = "http://kinotic-server-management:58503/api/github/webhook";
        await(giteaClient.ensurePushWebhook(project.getRepoFullName(), address, "secret"));
        await(giteaClient.ensurePushWebhook(project.getRepoFullName(), address + "?key=new", "secret"));
        await(giteaClient.ensurePushWebhook(project.getRepoFullName(), address + "?key=new", "secret"));

        JsonArray hooks = new JsonArray(adminBody("/api/v1/repos/" + project.getRepoFullName() + "/hooks"));
        assertEquals(1, hooks.size());
        assertEquals(address + "?key=new", hooks.getJsonObject(0).getJsonObject("config").getString("url"));
        assertEquals(new JsonArray().add("push"), hooks.getJsonObject(0).getJsonArray("events"));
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

    private static Future<String> commit(Project project, String path) {
        JsonObject file = new JsonObject().put("operation", "create")
                                          .put("path", path)
                                          .put("content", Base64.getEncoder().encodeToString(path.getBytes(StandardCharsets.UTF_8)));
        return giteaClient.changeFiles(project.getRepoFullName(), "main", "Add " + path, new JsonArray().add(file));
    }

    private static JsonObject file(String path, byte[] content) {
        return new JsonObject().put("operation", "create")
                               .put("path", path)
                               .put("content", Base64.getEncoder().encodeToString(content));
    }

    private static List<String> names(List<GitEntry> entries) {
        return entries.stream().map(GitEntry::getName).toList();
    }

    /** Asks Gitea, as its administrator, to create what {@code body} describes at {@code path}. */
    private static void post(String path, JsonObject body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(giteaUrl + path))
                                         .header("Authorization", basic("kinotic_admin", ADMIN_PASSWORD))
                                         .header("Content-Type", "application/json")
                                         .POST(HttpRequest.BodyPublishers.ofString(body.encode()))
                                         .build();
        assertEquals(201, http.send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    /** The status Gitea answers a fetch of the project's repository with, forwarded as a granted request is. */
    private static int fetchStatus(Project project) throws Exception {
        return status("/" + project.getRepoFullName() + ".git/info/refs?service=git-upload-pack",
                      await(repoService.findGiteaAuthorization()));
    }

    private static String adminBody(String path) throws Exception {
        return send(path, basic("kinotic_admin", ADMIN_PASSWORD)).body();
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
