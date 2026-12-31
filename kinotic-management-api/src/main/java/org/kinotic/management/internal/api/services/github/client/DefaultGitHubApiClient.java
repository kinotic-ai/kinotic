package org.kinotic.management.internal.api.services.github.client;

import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.HttpRequest;
import io.vertx.ext.web.client.HttpResponse;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import io.vertx.ext.web.codec.BodyCodec;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.management.api.model.github.GitHubToken;
import org.apache.commons.lang3.Validate;
import org.kinotic.management.api.model.git.GitCommit;
import org.kinotic.management.internal.api.model.GitFileChange;
import org.kinotic.management.internal.api.model.GitTree;
import org.kinotic.management.internal.api.services.RepoTreePath;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * Vert.x WebClient backed implementation of {@link GitHubApiClient}. Builds
 * authenticated requests (App JWT for install-token mint, install token for
 * everything else), parses responses into typed records, and backs the token
 * cache contract with an in-process Caffeine {@link AsyncLoadingCache}. Mirrors
 * the structure of {@code DefaultElasticVertxClient} in kinotic-persistence.
 */
@Slf4j
@Component
public class DefaultGitHubApiClient implements GitHubApiClient {

    private static final String ACCEPT = "application/vnd.github+json";
    // answers a file's content itself, in place of a JSON description of the file
    private static final String ACCEPT_RAW = "application/vnd.github.raw+json";
    private static final String ACCEPT_DIFF = "application/vnd.github.diff";
    private static final String API_HOST = "api.github.com";
    private static final int API_PORT = 443;
    private static final String API_VERSION = "2022-11-28";
    private static final String API_VERSION_HEADER = "X-GitHub-Api-Version";
    /**
     * Never return a token with less than this much life remaining; evict and reload
     * first. 10 minutes is comfortably above the slowest expected clone of a
     * multi-GB repo.
     */
    private static final Duration MIN_RETURNED_TOKEN_LIFETIME = Duration.ofMinutes(10);
    /** User-authorization token exchange lives on github.com, not api.github.com. */
    private static final String OAUTH_HOST = "github.com";
    // GitHub's archive host, which serves a public repo's tarball outside the REST API's anonymous rate limit
    private static final String ARCHIVE_HOST = "codeload.github.com";
    private static final String USER_AGENT = "kinotic-platform";
    /** GitHub's per_page maximum for the /user/installations collection. */
    private static final int USER_INSTALLATIONS_PAGE_SIZE = 100;
    /** The largest compressed archive a template repository is read from. */
    private static final int MAX_TARBALL_BYTES = 64 * 1024 * 1024;
    /**
     * Entry lifetime derived from the token GitHub actually issued rather than from an
     * assumption about its lifetime, so an entry is gone by the time it drops below
     * {@link #MIN_RETURNED_TOKEN_LIFETIME} and the loader mints a replacement.
     */
    private static final Expiry<TokenKey, GitHubToken> TOKEN_EXPIRY = new Expiry<>() {
        @Override
        public long expireAfterCreate(TokenKey key, GitHubToken token, long currentTime) {
            Duration usableLife = Duration.between(Instant.now().plus(MIN_RETURNED_TOKEN_LIFETIME),
                                                   token.getExpiresAt());
            return Math.max(0, usableLife.toNanos());
        }

        @Override
        public long expireAfterUpdate(TokenKey key, GitHubToken token, long currentTime, long currentDuration) {
            return expireAfterCreate(key, token, currentTime);
        }

        @Override
        public long expireAfterRead(TokenKey key, GitHubToken token, long currentTime, long currentDuration) {
            return currentDuration;
        }
    };
    private final GitHubAppJwtFactory jwtFactory;
    private final Vertx vertx;
    private AsyncLoadingCache<TokenKey, GitHubToken> tokenCache;
    private WebClient webClient;

    public DefaultGitHubApiClient(Vertx vertx, GitHubAppJwtFactory jwtFactory) {
        this.vertx = vertx;
        this.jwtFactory = jwtFactory;
    }

    @PostConstruct
    public void start() {
        this.webClient = WebClient.create(vertx, new WebClientOptions()
                .setSsl(true)
                .setUserAgent(USER_AGENT)
                // github.com's token endpoint answers with a ~9 KB Content-Security-Policy header, past Vert.x's 8 KB default
                .setMaxHeaderSize(32 * 1024));
        this.tokenCache = Caffeine.newBuilder()
                                  .expireAfter(TOKEN_EXPIRY)
                                  .maximumSize(10_000)
                                  .buildAsync((TokenKey key, Executor _) ->
                                                      mintToken(key.installationId(), key.repoId(), key.permissions())
                                                              .toCompletionStage()
                                                              .toCompletableFuture());
    }

    @PreDestroy
    public void stop() {
        if (webClient != null) {
            webClient.close();
        }
    }

    @Override
    public Future<String> createBlob(String installationToken,
                                     String repoFullName,
                                     byte[] content) {
        JsonObject body = new JsonObject()
                .put("content", Base64.getEncoder().encodeToString(content))
                .put("encoding", "base64");
        return tokenAuthedPost("/repos/" + repoFullName + "/git/blobs", installationToken, body)
                .compose(resp -> {
                    if (resp.statusCode() == 201) {
                        return Future.succeededFuture(resp.bodyAsJsonObject().getString("sha"));
                    }
                    return Future.failedFuture(httpError("createBlob", resp));
                });
    }

    @Override
    public Future<String> commitFiles(String installationToken,
                                      String repoFullName,
                                      String branch,
                                      String parentSha,
                                      String message,
                                      List<GitFileChange> files) {
        String repo = "/repos/" + repoFullName;
        return getJson("commitFiles", repo + "/git/commits/" + parentSha, installationToken)
                .map(commit -> commit.getJsonObject("tree").getString("sha"))
                .compose(baseTree -> getJson("commitFiles", repo + "/git/trees/" + baseTree + "?recursive=1", installationToken)
                        .compose(base -> tokenAuthedPost(repo + "/git/trees", installationToken,
                                                         new JsonObject().put("base_tree", baseTree)
                                                                         .put("tree", changedEntries(files, base)))))
                .compose(resp -> resp.statusCode() == 201
                        ? Future.succeededFuture(resp.bodyAsJsonObject().getString("sha"))
                        : Future.<String>failedFuture(httpError("commitFiles", resp)))
                .compose(tree -> tokenAuthedPost(repo + "/git/commits", installationToken,
                                                 new JsonObject().put("message", message)
                                                                 .put("tree", tree)
                                                                 .put("parents", new JsonArray().add(parentSha))))
                .compose(resp -> resp.statusCode() == 201
                        ? Future.succeededFuture(resp.bodyAsJsonObject().getString("sha"))
                        : Future.<String>failedFuture(httpError("commitFiles", resp)))
                // not forced, so a branch whose head is no longer the parent refuses the commit
                .compose(commit -> updateRef(installationToken, repoFullName, "heads/" + branch, commit, false)
                        .recover(e -> Future.failedFuture(new IllegalStateException(
                                "The branch " + branch + " changed since its files were read; read them again", e)))
                        .map(commit));
    }

    @Override
    public Future<String> findHead(String installationToken, String repoFullName, String branch) {
        return getJson("findHead", "/repos/" + repoFullName + "/git/ref/" + RepoTreePath.toUrlPath("heads/" + branch), installationToken)
                .map(head -> head.getJsonObject("object").getString("sha"));
    }

    @Override
    public Future<List<GitCommit>> findCommits(String installationToken, String repoFullName, String branch, int limit) {
        String commits = "/repos/" + repoFullName + "/commits";
        String uri = commits + "?sha=" + URLEncoder.encode(branch, StandardCharsets.UTF_8) + "&per_page=" + limit;
        return request(HttpMethod.GET, uri, installationToken)
                .send()
                .compose(resp -> resp.statusCode() == 200
                        ? Future.succeededFuture(resp.bodyAsJsonArray())
                        : Future.<JsonArray>failedFuture(httpError("findCommits", resp)))
                .compose(listed -> {
                    // GitHub names the files a commit changed only when the commit is read by itself
                    List<Future<GitCommit>> read = listed.stream()
                            .map(JsonObject.class::cast)
                            .map(commit -> getJson("findCommits", commits + "/" + commit.getString("sha"), installationToken)
                                    .map(GitCommit::of))
                            .toList();
                    return Future.all(read).map(done -> read.stream().map(Future::result).toList());
                });
    }

    @Override
    public Future<String> findCommitDiff(String installationToken, String repoFullName, String commitSha) {
        String uri = "/repos/" + repoFullName + "/commits/" + URLEncoder.encode(commitSha, StandardCharsets.UTF_8);
        return request(HttpMethod.GET, uri, installationToken)
                .putHeader(HttpHeaders.ACCEPT.toString(), ACCEPT_DIFF)
                .send()
                .compose(resp -> resp.statusCode() == 200
                        ? Future.succeededFuture(resp.bodyAsString())
                        : Future.<String>failedFuture(httpError("findCommitDiff", resp)));
    }

    // the entries that change the base tree into one holding the files: an existing file keeps its mode, and a file
    // to delete is an entry with a null sha, which GitHub accepts only for a path the base tree holds
    private static JsonArray changedEntries(List<GitFileChange> files, JsonObject baseTree) {
        Validate.validState(!baseTree.getBoolean("truncated", false),
                            "The repository holds more files than GitHub lists, so a commit cannot tell the files it replaces");
        Map<String, String> modes = new HashMap<>();
        baseTree.getJsonArray("tree", new JsonArray()).stream()
                .map(JsonObject.class::cast)
                .filter(entry -> "blob".equals(entry.getString("type")))
                .forEach(entry -> modes.put(entry.getString("path"), entry.getString("mode")));
        JsonArray ret = new JsonArray();
        for (GitFileChange file : files) {
            String path = RepoTreePath.toRepoPath(file.path());
            JsonObject entry = new JsonObject().put("path", path)
                                               .put("mode", modes.getOrDefault(path, TreeEntry.MODE_FILE))
                                               .put("type", "blob");
            if (file.content() != null) {
                RepoTreePath.requireWritable(path, modes.get(path));
                ret.add(entry.put("content", file.content()));
            } else if (modes.containsKey(path)) {
                ret.add(entry.putNull("sha"));
            }
        }
        return ret;
    }

    private Future<JsonObject> getJson(String op, String uri, String token) {
        return request(HttpMethod.GET, uri, token)
                .send()
                .compose(resp -> resp.statusCode() == 200
                        ? Future.succeededFuture(resp.bodyAsJsonObject())
                        : Future.<JsonObject>failedFuture(httpError(op, resp)));
    }

    @Override
    public Future<String> createCommit(String installationToken,
                                       String repoFullName,
                                       String message,
                                       String treeSha) {
        // No "parents" key: GitHub creates a root commit.
        JsonObject body = new JsonObject()
                .put("message", message)
                .put("tree", treeSha);
        return tokenAuthedPost("/repos/" + repoFullName + "/git/commits", installationToken, body)
                .compose(resp -> {
                    if (resp.statusCode() == 201) {
                        return Future.succeededFuture(resp.bodyAsJsonObject().getString("sha"));
                    }
                    return Future.failedFuture(httpError("createCommit", resp));
                });
    }

    @Override
    public Future<Void> createRef(String installationToken,
                                  String repoFullName,
                                  String refName,
                                  String sha) {
        JsonObject body = new JsonObject().put("ref", refName).put("sha", sha);
        return tokenAuthedPost("/repos/" + repoFullName + "/git/refs", installationToken, body)
                .compose(resp -> {
                    int code = resp.statusCode();
                    if (code == 201) return Future.succeededFuture();
                    if (code == 422) {
                        String respBody = resp.bodyAsString();
                        if (respBody != null && respBody.contains("Reference already exists")) {
                            return Future.succeededFuture();
                        }
                    }
                    return Future.failedFuture(httpError("createRef", resp));
                });
    }

    @Override
    public Future<CreatedRepository> createRepoFromTemplate(String installationToken,
                                                            String templateFullName,
                                                            String owner,
                                                            String name,
                                                            String description,
                                                            boolean isPrivate) {
        JsonObject body = new JsonObject()
                .put("owner", owner)
                .put("name", name)
                .put("include_all_branches", false)
                .put("private", isPrivate);
        if (description != null && !description.isBlank()) {
            body.put("description", description);
        }
        return tokenAuthedPost("/repos/" + templateFullName + "/generate", installationToken, body)
                .compose(resp -> {
                    if (resp.statusCode() == 201) {
                        JsonObject json = resp.bodyAsJsonObject();
                        return Future.succeededFuture(new CreatedRepository(
                                json.getLong("id"),
                                json.getString("full_name"),
                                json.getString("default_branch")));
                    }
                    if (resp.statusCode() == 422) {
                        String respBody = resp.bodyAsString();
                        if (respBody != null && respBody.contains("Name already exists on this account")) {
                            return Future.failedFuture(new AlreadyExistsException(
                                    "A repository named '" + name + "' already exists in the GitHub account '" + owner
                                    + "'. Choose another name, or rename or delete that repository on GitHub."));
                        }
                    }
                    return Future.failedFuture(httpError("createRepoFromTemplate", resp));
                });
    }

    @Override
    public Future<String> createTree(String installationToken,
                                     String repoFullName,
                                     List<TreeEntry> entries) {
        JsonArray tree = new JsonArray();
        for (TreeEntry entry : entries) {
            JsonObject node = new JsonObject()
                    .put("path", entry.path())
                    .put("mode", entry.mode())
                    .put("type", "blob");
            if (entry.content() != null) {
                node.put("content", entry.content());
            } else {
                node.put("sha", entry.sha());
            }
            tree.add(node);
        }
        JsonObject body = new JsonObject().put("tree", tree);
        return tokenAuthedPost("/repos/" + repoFullName + "/git/trees", installationToken, body)
                .compose(resp -> {
                    if (resp.statusCode() == 201) {
                        return Future.succeededFuture(resp.bodyAsJsonObject().getString("sha"));
                    }
                    return Future.failedFuture(httpError("createTree", resp));
                });
    }

    @Override
    public Future<Buffer> downloadTarball(String installationToken,
                                          String repoFullName,
                                          String ref) {
        // The tarball endpoint 302s to codeload.github.com; followRedirects
        // handles the hop.
        return downloadBounded("downloadTarball",
                               request(HttpMethod.GET, "/repos/" + repoFullName + "/tarball/" + ref, installationToken)
                                       .followRedirects(true));
    }

    @Override
    public Future<Buffer> downloadPublicTarball(String repoFullName) {
        return downloadBounded("downloadPublicTarball",
                               webClient.get(API_PORT, ARCHIVE_HOST, "/" + repoFullName + "/tar.gz/HEAD").ssl(true));
    }

    @Override
    public Future<String> findFile(String installationToken,
                                   String repoFullName,
                                   String ref,
                                   String path) {
        String uri = "/repos/" + repoFullName + "/contents/" + RepoTreePath.toUrlPath(path)
                     + "?ref=" + URLEncoder.encode(ref, StandardCharsets.UTF_8);
        return request(HttpMethod.GET, uri, installationToken)
                .putHeader(HttpHeaders.ACCEPT.toString(), ACCEPT_RAW)
                .send()
                .compose(resp -> {
                    Future<String> ret;
                    if (resp.statusCode() == 200) {
                        ret = Future.succeededFuture(resp.bodyAsString());
                    } else if (resp.statusCode() == 404) {
                        ret = Future.succeededFuture(null);
                    } else {
                        ret = Future.failedFuture(httpError("findFile", resp));
                    }
                    return ret;
                });
    }

    @Override
    public Future<GitTree> findFiles(String installationToken,
                                      String repoFullName,
                                      String ref) {
        String uri = "/repos/" + repoFullName + "/git/trees/" + URLEncoder.encode(ref, StandardCharsets.UTF_8) + "?recursive=1";
        return request(HttpMethod.GET, uri, installationToken)
                .send()
                .compose(resp -> {
                    Future<GitTree> ret;
                    if (resp.statusCode() == 200) {
                        JsonObject tree = resp.bodyAsJsonObject();
                        List<String> paths = tree.getJsonArray("tree", new JsonArray()).stream()
                                                 .map(JsonObject.class::cast)
                                                 .filter(entry -> "blob".equals(entry.getString("type")))
                                                 .map(entry -> entry.getString("path"))
                                                 .toList();
                        ret = Future.succeededFuture(new GitTree(paths, tree.getBoolean("truncated", false)));
                    } else {
                        ret = Future.failedFuture(httpError("findFiles", resp));
                    }
                    return ret;
                });
    }

    // A template repository's archive is small and is held whole in memory, so the body is bounded as it streams in:
    // a larger archive fails the download before the rest of it is read
    private static Future<Buffer> downloadBounded(String op, HttpRequest<Buffer> request) {
        BoundedBody body = new BoundedBody(MAX_TARBALL_BYTES);
        return request.as(BodyCodec.pipe(body, true))
                      .send()
                      .recover(err -> Future.failedFuture(body.exceeded()
                              ? new GitHubApiException(op + " failed: the archive exceeds " + MAX_TARBALL_BYTES + " bytes")
                              : err))
                      .compose(resp -> resp.statusCode() == 200
                              ? Future.succeededFuture(body.content())
                              : Future.failedFuture(new GitHubApiException(op + " failed: HTTP " + resp.statusCode()
                                                                           + " — " + body.content().toString())));
    }

    @Override
    public Future<String> exchangeUserAccessCode(String clientId, String clientSecret, String code) {
        JsonObject body = new JsonObject()
                .put("client_id", clientId)
                .put("client_secret", clientSecret)
                .put("code", code);
        return webClient.post(API_PORT, OAUTH_HOST, "/login/oauth/access_token")
                        .ssl(true)
                        .putHeader(HttpHeaders.ACCEPT.toString(), "application/json")
                        .sendJsonObject(body)
                        .compose(resp -> {
                            if (resp.statusCode() != 200) {
                                return Future.failedFuture(httpError("exchangeUserAccessCode", resp));
                            }
                            JsonObject json = resp.bodyAsJsonObject();
                            // github.com reports exchange failures (e.g. bad_verification_code)
                            // as a 200 with an "error" body, not a non-2xx status
                            String error = json.getString("error");
                            Future<String> ret;
                            if (error != null) {
                                ret = Future.failedFuture(new GitHubApiException(
                                        "exchangeUserAccessCode failed: " + error));
                            } else {
                                ret = Future.succeededFuture(json.getString("access_token"));
                            }
                            return ret;
                        });
    }

    @Override
    public Future<List<InstallationDetails>> listUserInstallations(String userAccessToken) {
        return fetchUserInstallationsPage(userAccessToken, 1, new ArrayList<>());
    }

    private Future<List<InstallationDetails>> fetchUserInstallationsPage(String userAccessToken,
                                                                         int page,
                                                                         List<InstallationDetails> collected) {
        return request(HttpMethod.GET,
                       "/user/installations?per_page=" + USER_INSTALLATIONS_PAGE_SIZE + "&page=" + page,
                       userAccessToken)
                        .send()
                        .compose(resp -> {
                            if (resp.statusCode() != 200) {
                                return Future.failedFuture(httpError("listUserInstallations", resp));
                            }
                            JsonArray installations = resp.bodyAsJsonObject()
                                                          .getJsonArray("installations", new JsonArray());
                            for (int i = 0; i < installations.size(); i++) {
                                JsonObject entry = installations.getJsonObject(i);
                                JsonObject account = entry.getJsonObject("account");
                                collected.add(new InstallationDetails(
                                        entry.getLong("id"),
                                        entry.getLong("app_id"),
                                        account != null ? account.getString("login") : null,
                                        account != null ? account.getString("type") : null));
                            }
                            Future<List<InstallationDetails>> ret;
                            if (installations.size() < USER_INSTALLATIONS_PAGE_SIZE) {
                                ret = Future.succeededFuture(collected);
                            } else {
                                ret = fetchUserInstallationsPage(userAccessToken, page + 1, collected);
                            }
                            return ret;
                        });
    }

    @Override
    public Future<String> getAppOwnerLogin() {
        return request(HttpMethod.GET, "/app", jwtFactory.getAppJwt())
                .send()
                .compose(resp -> resp.statusCode() == 200
                        ? Future.succeededFuture(resp.bodyAsJsonObject().getJsonObject("owner").getString("login"))
                        : Future.failedFuture(httpError("getAppOwnerLogin", resp)));
    }

    @Override
    public Future<String> getAuthenticatedLogin(String userAccessToken) {
        return request(HttpMethod.GET, "/user", userAccessToken)
                .send()
                .compose(resp -> resp.statusCode() == 200
                        ? Future.succeededFuture(resp.bodyAsJsonObject().getString("login"))
                        : Future.failedFuture(httpError("getAuthenticatedLogin", resp)));
    }

    @Override
    public Future<Boolean> isOrganizationOwner(String userAccessToken, String organizationLogin) {
        // GET /user/memberships/orgs/{org} answers 404 for a user who is not a member, and an owner's
        // membership is role "admin" in state "active"; a pending invitation is not a membership yet
        return request(HttpMethod.GET, "/user/memberships/orgs/" + organizationLogin, userAccessToken)
                .send()
                .compose(resp -> {
                    Future<Boolean> ret;
                    if (resp.statusCode() == 200) {
                        JsonObject membership = resp.bodyAsJsonObject();
                        ret = Future.succeededFuture("active".equals(membership.getString("state"))
                                                             && "admin".equals(membership.getString("role")));
                    } else if (resp.statusCode() == 404) {
                        ret = Future.succeededFuture(false);
                    } else {
                        ret = Future.failedFuture(httpError("isOrganizationOwner", resp));
                    }
                    return ret;
                });
    }

    @Override
    public Future<GitHubToken> getToken(long installationId,
                                        Long repoId,
                                        Map<String, String> permissions) {
        return Future.fromCompletionStage(tokenCache.get(new TokenKey(installationId, repoId, permissions)),
                                          vertx.getOrCreateContext());
    }

    private GitHubApiException httpError(String op, HttpResponse<Buffer> resp) {
        String body = resp.bodyAsString();
        return new GitHubApiException(op + " failed: HTTP " + resp.statusCode()
                                              + (body != null ? " — " + body : ""));
    }

    /**
     * Builds a request to the GitHub REST API carrying the standard Accept, API-version
     * and bearer headers. {@code bearer} is an App JWT for the App and install-token endpoints,
     * an installation token for repo operations, and a user access token for the
     * user-installations lookup.
     */
    private HttpRequest<Buffer> request(HttpMethod method, String path, String bearer) {
        return webClient.request(method, API_PORT, API_HOST, path)
                        .ssl(true)
                        .putHeader(HttpHeaders.AUTHORIZATION.toString(), "Bearer " + bearer)
                        .putHeader(HttpHeaders.ACCEPT.toString(), ACCEPT)
                        .putHeader(API_VERSION_HEADER, API_VERSION);
    }

    private Future<GitHubToken> mintToken(long installationId,
                                          Long repoId,
                                          Map<String, String> permissions) {
        JsonObject body = new JsonObject();
        if (repoId != null) {
            body.put("repository_ids", new JsonArray().add(repoId));
        }
        if (permissions != null && !permissions.isEmpty()) {
            JsonObject perms = new JsonObject();
            permissions.forEach(perms::put);
            body.put("permissions", perms);
        }
        return request(HttpMethod.POST, "/app/installations/" + installationId + "/access_tokens",
                       jwtFactory.getAppJwt())
                .sendJsonObject(body)
                .compose(resp -> {
                    if (resp.statusCode() / 100 != 2) {
                        return Future.failedFuture(httpError("mintToken", resp));
                    }
                    JsonObject json = resp.bodyAsJsonObject();
                    return Future.succeededFuture(new GitHubToken(
                            json.getString("token"),
                            Instant.parse(json.getString("expires_at"))));
                });
    }

    @Override
    public Future<Void> updateRef(String installationToken,
                                  String repoFullName,
                                  String refName,
                                  String sha,
                                  boolean force) {
        JsonObject body = new JsonObject().put("sha", sha).put("force", force);
        return request(HttpMethod.PATCH, "/repos/" + repoFullName + "/git/refs/" + refName, installationToken)
                        .sendJsonObject(body)
                        .compose(resp -> {
                            if (resp.statusCode() == 200) {
                                return Future.succeededFuture();
                            }
                            return Future.failedFuture(httpError("updateRef", resp));
                        });
    }

    private Future<HttpResponse<Buffer>> tokenAuthedPost(String path, String token, JsonObject body) {
        return request(HttpMethod.POST, path, token).sendJsonObject(body);
    }

    /**
     * Token-cache key. Permissions ride as a {@code Map.of(...)} immutable map so that
     * {@link GitHubApiClient#READ_CONTENTS} and {@code Map.of("contents","read")}
     * collide on the same cache slot.
     */
    private record TokenKey(long installationId, Long repoId, Map<String, String> permissions) {
    }
}
