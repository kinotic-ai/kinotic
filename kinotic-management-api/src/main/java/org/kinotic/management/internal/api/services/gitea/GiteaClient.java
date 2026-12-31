package org.kinotic.management.internal.api.services.gitea;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.HttpRequest;
import io.vertx.ext.web.client.HttpResponse;
import io.vertx.ext.web.client.WebClient;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.management.api.config.GiteaProperties;
import org.kinotic.management.internal.api.model.GitCommit;
import org.kinotic.management.internal.api.model.GitFile;
import org.kinotic.management.internal.api.model.GitTree;
import org.kinotic.management.internal.api.services.RepoTreePath;
import org.kinotic.management.internal.api.services.github.client.CreatedRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The calls the system makes to the Gitea server projects' repositories are hosted on
 * ({@code kinotic.managementApi.gitea}), through its {@code /api/v1} API as the {@code kinotic_admin} administrator.
 * Each {@code ensure} call succeeds when the thing already exists, so a repeated or retried call is harmless.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty("kinotic.managementApi.gitea.apiUrl")
public class GiteaClient {

    // The administrator every deployment's Gitea is created with
    private static final String ADMIN_USERNAME = "kinotic_admin";
    // An account with a password nobody holds and access to nothing
    private static final String NO_ONE_USERNAME = "kinotic_no_one";
    private static final String DEFAULT_BRANCH = "main";
    private static final String TOKEN_NAME_PREFIX = "kinotic-";
    // Gitea's scope for every part of its API
    private static final String ADMIN_TOKEN_SCOPE = "all";
    private static final Duration ADMIN_TOKEN_LIFETIME = Duration.ofHours(1);
    private static final String ADMIN_TOKENS_URI = "/users/" + ADMIN_USERNAME + "/tokens";
    // The glob that names every branch, nested ones included, and the one that names every tag
    private static final String ALL_BRANCHES = "**";
    private static final String ALL_TAGS = "*";
    private static final int REPOSITORY_PAGE_SIZE = 50;
    // the most pages of a tree that are read, each of as many entries as Gitea is set to answer with
    private static final int MAX_TREE_PAGES = 50;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Vertx vertx;
    private final GiteaProperties giteaProperties;
    private WebClient webClient;
    private volatile String adminToken;
    private volatile long adminTokenRefreshAt;
    // The creation of the next administrator token while one is under way, guarded by this
    private Future<String> adminTokenCreation;

    @PostConstruct
    public void start() {
        Validate.notBlank(giteaProperties.getWorkloadGitBaseUrl(), "kinotic.managementApi.gitea.workloadGitBaseUrl is required with apiUrl");
        Validate.notBlank(giteaProperties.getWebhookBaseUrl(), "kinotic.managementApi.gitea.webhookBaseUrl is required with apiUrl");
        Validate.notBlank(giteaProperties.getAdminPassword(), "kinotic.managementApi.gitea.adminPassword is required with apiUrl");
        webClient = WebClient.create(vertx);
    }

    @PreDestroy
    public void stop() {
        if (webClient != null) {
            webClient.close();
        }
    }

    /** Creates the organization {@code name}, private, when it doesn't exist. */
    public Future<Void> ensureOrganization(String name) {
        JsonObject body = new JsonObject().put("username", name).put("visibility", "private");
        return send(HttpMethod.POST, "/orgs", body).compose(created -> {
            Future<Void> ret;
            if (created.statusCode() == 422) {
                // Gitea answers 422 for an organization that exists and for a name it refuses, so the lookup decides
                ret = send(HttpMethod.GET, "/orgs/" + name, null)
                        .compose(found -> found.statusCode() == 200
                                ? Future.<Void>succeededFuture()
                                : expect(created, "create the organization " + name, 201));
            } else {
                ret = expect(created, "create the organization " + name, 201);
            }
            return ret;
        });
    }

    /**
     * Deletes the organization {@code name} with every repository it holds. Succeeds when it doesn't exist.
     */
    public Future<Void> deleteOrganization(String name) {
        // Gitea refuses to delete an organization that still owns repositories
        return deleteRepositories(name)
                .compose(v -> send(HttpMethod.DELETE, "/orgs/" + name, null))
                .compose(response -> expect(response, "delete the organization " + name, 204, 404));
    }

    // the first page is listed again after each round of deletes, which moves the repositories left onto it
    private Future<Void> deleteRepositories(String name) {
        return send(HttpMethod.GET, "/orgs/" + name + "/repos?limit=" + REPOSITORY_PAGE_SIZE + "&page=1", null)
                .compose(response -> {
                    Future<Void> ret;
                    if (response.statusCode() == 404) {
                        ret = Future.succeededFuture();
                    } else {
                        ret = expect(response, "list the repositories of " + name, 200).compose(v -> {
                            List<Future<Void>> deletes = response.bodyAsJsonArray().stream()
                                                                 .map(JsonObject.class::cast)
                                                                 .map(repository -> deleteRepository(repository.getString("full_name")))
                                                                 .toList();
                            return deletes.isEmpty()
                                    ? Future.succeededFuture()
                                    : Future.all(deletes).compose(deleted -> deleteRepositories(name));
                        });
                    }
                    return ret;
                });
    }

    /** Creates the empty repository {@code owner/name}, whose default branch is created by its first commit. */
    public Future<CreatedRepository> createRepository(String owner, String name, String description, boolean isPrivate) {
        JsonObject body = new JsonObject().put("name", name)
                                          .put("private", isPrivate)
                                          .put("auto_init", false)
                                          .put("default_branch", DEFAULT_BRANCH);
        if (description != null && !description.isBlank()) {
            body.put("description", description);
        }
        return send(HttpMethod.POST, "/orgs/" + owner + "/repos", body)
                .compose(response -> expect(response, "create the repository " + owner + "/" + name, 201)
                        .map(v -> {
                            JsonObject repo = response.bodyAsJsonObject();
                            return new CreatedRepository(repo.getLong("id"), repo.getString("full_name"),
                                                         repo.getString("default_branch"));
                        }));
    }

    /**
     * Pushes every branch and tag of the repository to the Git repository at {@code remoteUrl}, signing in as
     * {@code username} with {@code password}, and replaces what that repository holds. Completes when the push has.
     */
    public Future<Void> pushTo(String fullName, String remoteUrl, String username, String password) {
        String mirrorsUri = "/repos/" + fullName + "/push_mirrors";
        // interval 0 and no sync on commit: Gitea pushes only when asked, by the sync below
        JsonObject mirror = new JsonObject().put("remote_address", remoteUrl)
                                            .put("remote_username", username)
                                            .put("remote_password", password)
                                            .put("interval", "0")
                                            .put("sync_on_commit", false);
        return send(HttpMethod.POST, mirrorsUri, mirror)
                .compose(created -> expect(created, "add a push mirror to " + fullName, 200)
                        .map(v -> created.bodyAsJsonObject().getString("remote_name")))
                .compose(remoteName -> {
                    String mirrorUri = mirrorsUri + "/" + remoteName;
                    // Gitea pushes before it answers the sync, and keeps the push's error on the mirror
                    return send(HttpMethod.POST, mirrorsUri + "-sync", null)
                            .compose(synced -> synced.statusCode() == 200
                                    ? Future.<Void>succeededFuture()
                                    : send(HttpMethod.GET, mirrorUri, null)
                                            .compose(found -> Future.<Void>failedFuture(new IllegalStateException(
                                                    "Gitea could not push " + fullName + " to " + remoteUrl + ": "
                                                    + (found.statusCode() == 200
                                                            ? found.bodyAsJsonObject().getString("last_error")
                                                            : synced.bodyAsString())))))
                            // the mirror holds the password, so it goes whether or not the push worked
                            .eventually(() -> send(HttpMethod.DELETE, mirrorUri, null)
                                    .compose(deleted -> expect(deleted, "delete the push mirror of " + fullName, 204, 404))
                                    // eventually drops this failure, and the mirror left behind holds the password
                                    .onFailure(err -> log.error("The push mirror {} of {} was not deleted",
                                                                remoteName, fullName, err)));
                });
    }

    /**
     * Refuses every push to the repository: no branch or tag is created, moved or deleted until
     * {@link #allowPushes}. Fetches and {@link #pushTo} go on working.
     */
    public Future<Void> denyPushes(String fullName) {
        JsonObject branches = new JsonObject().put("rule_name", ALL_BRANCHES).put("enable_push", false);
        // a tag protection needs someone it lets through, and every push arrives as the administrator, so it names
        // an account nobody signs in as
        JsonObject tags = new JsonObject().put("name_pattern", ALL_TAGS)
                                          .put("whitelist_usernames", new JsonArray().add(NO_ONE_USERNAME));
        // 403: Gitea's answer for a protection that exists, from a move that was interrupted
        return send(HttpMethod.POST, "/repos/" + fullName + "/branch_protections", branches)
                .compose(created -> expect(created, "protect the branches of " + fullName, 201, 403))
                .compose(v -> ensureNoOne())
                .compose(v -> send(HttpMethod.POST, "/repos/" + fullName + "/tag_protections", tags))
                .compose(created -> expect(created, "protect the tags of " + fullName, 201, 403));
    }

    /** Accepts pushes to the repository again, after {@link #denyPushes}. */
    public Future<Void> allowPushes(String fullName) {
        String tagProtectionsUri = "/repos/" + fullName + "/tag_protections";
        return send(HttpMethod.DELETE, "/repos/" + fullName + "/branch_protections/" + ALL_BRANCHES, null)
                .compose(deleted -> expect(deleted, "unprotect the branches of " + fullName, 204, 404))
                .compose(v -> send(HttpMethod.GET, tagProtectionsUri, null))
                .compose(listed -> expect(listed, "list the tag protections of " + fullName, 200)
                        .map(v -> listed.bodyAsJsonArray()))
                .compose(protections -> Future.all(
                        protections.stream()
                                   .map(JsonObject.class::cast)
                                   .filter(protection -> ALL_TAGS.equals(protection.getString("name_pattern")))
                                   .map(protection -> send(HttpMethod.DELETE,
                                                                   tagProtectionsUri + "/" + protection.getLong("id"), null)
                                           .compose(deleted -> expect(deleted, "unprotect the tags of " + fullName, 204, 404)))
                                   .toList()))
                .mapEmpty();
    }

    /** Deletes the repository, when it exists. */
    public Future<Void> deleteRepository(String fullName) {
        return send(HttpMethod.DELETE, "/repos/" + fullName, null)
                .compose(response -> expect(response, "delete the repository " + fullName, 204, 404));
    }

    /** Whether the repository has no commit yet. */
    public Future<Boolean> isRepositoryEmpty(String fullName) {
        return send(HttpMethod.GET, "/repos/" + fullName, null)
                .compose(response -> expect(response, "find the repository " + fullName, 200)
                        .map(v -> response.bodyAsJsonObject().getBoolean("empty", false)));
    }

    /** The files of the repository as they are at the commit, in every directory. */
    public Future<GitTree> findFiles(String fullName, String commitSha) {
        Map<String, JsonObject> blobs = new LinkedHashMap<>();
        return findBlobs(fullName, commitSha, 1, blobs)
                .map(truncated -> new GitTree(List.copyOf(blobs.keySet()), truncated));
    }

    /** The SHA of the commit {@code branch} of the repository is at. */
    public Future<String> findHead(String fullName, String branch) {
        return send(HttpMethod.GET, "/repos/" + fullName + "/branches/" + RepoTreePath.toUrlPath(branch), null)
                .compose(response -> expect(response, "find the branch " + branch + " of " + fullName, 200)
                        .map(v -> response.bodyAsJsonObject().getJsonObject("commit").getString("id")));
    }

    // puts the tree entry of every file of the commit into blobs by the file's path, and answers whether Gitea holds
    // more files than it listed; it pages a tree, and says on each page whether more follow
    private Future<Boolean> findBlobs(String fullName, String commitId, int page, Map<String, JsonObject> blobs) {
        return send(HttpMethod.GET, "/repos/" + fullName + "/git/trees/" + commitId + "?recursive=true&page=" + page, null)
                .compose(response -> expect(response, "list the files of " + fullName, 200).compose(v -> {
                    JsonObject tree = response.bodyAsJsonObject();
                    JsonArray entries = tree.getJsonArray("tree", new JsonArray());
                    entries.stream()
                           .map(JsonObject.class::cast)
                           .filter(entry -> "blob".equals(entry.getString("type")))
                           .forEach(entry -> blobs.put(entry.getString("path"), entry));
                    boolean more = tree.getBoolean("truncated", false);
                    return more && !entries.isEmpty() && page < MAX_TREE_PAGES
                            ? findBlobs(fullName, commitId, page + 1, blobs)
                            : Future.succeededFuture(more);
                }));
    }

    /**
     * The content, as text, of the file at {@code path} of the repository as it is at {@code ref}, a branch or a
     * commit's SHA; null when it has no file there.
     *
     * @throws IllegalArgumentException when the path resolves outside the repository's root
     */
    public Future<String> findFile(String fullName, String ref, String path) {
        String uri = "/repos/" + fullName + "/raw/" + RepoTreePath.toUrlPath(path) + "?ref=" + URLEncoder.encode(ref, StandardCharsets.UTF_8);
        return send(HttpMethod.GET, uri, null).compose(response -> {
            Future<String> ret;
            if (response.statusCode() == 404) {
                ret = Future.succeededFuture(null);
            } else {
                ret = expect(response, "read " + path + " of " + fullName, 200).map(v -> response.bodyAsString());
            }
            return ret;
        });
    }

    /** The latest commits of {@code branch} of the repository, the newest first and at most {@code limit} of them. */
    public Future<List<GitCommit>> findCommits(String fullName, String branch, int limit) {
        String uri = "/repos/" + fullName + "/commits?sha=" + URLEncoder.encode(branch, StandardCharsets.UTF_8)
                     + "&limit=" + limit + "&stat=false&verification=false";
        return send(HttpMethod.GET, uri, null)
                .compose(response -> expect(response, "list the commits of " + fullName, 200)
                        .map(v -> response.bodyAsJsonArray().stream().map(JsonObject.class::cast).map(GitCommit::of).toList()));
    }

    /** What the commit {@code commitSha} of the repository changed in its parent, as a unified diff. */
    public Future<String> findCommitDiff(String fullName, String commitSha) {
        String uri = "/repos/" + fullName + "/git/commits/" + URLEncoder.encode(commitSha, StandardCharsets.UTF_8) + ".diff";
        return send(HttpMethod.GET, uri, null)
                .compose(response -> expect(response, "read the commit " + commitSha + " of " + fullName, 200)
                        .map(v -> response.bodyAsString()));
    }

    /**
     * Commits {@code files}, Gitea's file operations, to {@code branch} of the repository in one commit.
     *
     * @return the new commit's SHA
     */
    public Future<String> changeFiles(String fullName, String branch, String message, JsonArray files) {
        JsonObject body = new JsonObject().put("branch", branch).put("message", message).put("files", files);
        return send(HttpMethod.POST, "/repos/" + fullName + "/contents", body)
                .compose(response -> expect(response, "commit to " + fullName, 201)
                        .map(v -> response.bodyAsJsonObject().getJsonObject("commit").getString("sha")));
    }

    /**
     * Commits {@code files} to {@code branch} of the repository in one commit, as changes to the repository as it
     * was at the commit {@code parentSha}. Fails when the branch has since changed a file the commit writes or
     * deletes. Deleting a file the commit does not hold changes nothing.
     *
     * @return the new commit's SHA
     * @throws IllegalArgumentException when a file's path resolves outside the repository's root
     * @throws IllegalStateException    when a file to write is a symbolic link
     */
    public Future<String> commitFiles(String fullName, String branch, String parentSha, String message, List<GitFile> files) {
        Map<String, JsonObject> blobs = new HashMap<>();
        return findBlobs(fullName, parentSha, 1, blobs).compose(truncated -> {
            // Gitea changes or deletes a file only when told the blob it replaces, and refuses when the branch holds
            // another blob there, so naming the parent's blobs fails a commit whose files the branch has changed
            Validate.validState(!truncated, "%s holds more files than Gitea lists, so a commit cannot name the files it replaces", fullName);
            JsonArray operations = new JsonArray();
            for (GitFile file : files) {
                String path = RepoTreePath.toRepoPath(file.path());
                JsonObject entry = blobs.get(path);
                String blob = entry != null ? entry.getString("sha") : null;
                JsonObject operation = new JsonObject().put("path", path);
                if (file.content() != null) {
                    RepoTreePath.requireWritable(path, entry != null ? entry.getString("mode") : null);
                    operation.put("content", Base64.getEncoder().encodeToString(file.content().getBytes(StandardCharsets.UTF_8)));
                    operations.add(blob != null ? operation.put("operation", "update").put("sha", blob)
                                                : operation.put("operation", "create"));
                } else if (blob != null) {
                    operations.add(operation.put("operation", "delete").put("sha", blob));
                }
            }
            return changeFiles(fullName, branch, message, operations);
        });
    }

    /**
     * Gives the repository a push webhook delivering to {@code url}, signed with {@code secret}. A webhook delivering
     * to the same address under another query is replaced by it.
     */
    public Future<Void> ensurePushWebhook(String fullName, String url, String secret) {
        return send(HttpMethod.GET, "/repos/" + fullName + "/hooks", null).compose(found -> {
            JsonObject hook = found.statusCode() == 200
                    ? found.bodyAsJsonArray().stream()
                           .map(JsonObject.class::cast)
                           .filter(candidate -> withoutQuery(url).equals(withoutQuery(hookUrl(candidate))))
                           .findFirst()
                           .orElse(null)
                    : null;
            Future<Void> ret;
            if (hook == null) {
                ret = addPushWebhook(fullName, url, secret);
            } else if (url.equals(hookUrl(hook))) {
                ret = Future.succeededFuture();
            } else {
                // Replaced, not edited: Gitea's hook edit keeps the old secret
                ret = send(HttpMethod.DELETE, "/repos/" + fullName + "/hooks/" + hook.getLong("id"), null)
                        .compose(response -> expect(response, "remove the old webhook of " + fullName, 204, 404))
                        .compose(v -> addPushWebhook(fullName, url, secret));
            }
            return ret;
        });
    }

    private Future<Void> addPushWebhook(String fullName, String url, String secret) {
        JsonObject body = new JsonObject()
                .put("type", "gitea")
                .put("active", true)
                .put("events", new JsonArray().add("push"))
                .put("config", new JsonObject().put("url", url).put("content_type", "json").put("secret", secret));
        return send(HttpMethod.POST, "/repos/" + fullName + "/hooks", body)
                .compose(response -> expect(response, "add the webhook of " + fullName, 201));
    }

    private static String hookUrl(JsonObject hook) {
        return hook.getJsonObject("config", new JsonObject()).getString("url", "");
    }

    private static String withoutQuery(String url) {
        int query = url.indexOf('?');
        return query >= 0 ? url.substring(0, query) : url;
    }

    /**
     * The value of the {@code Authorization} header Gitea accepts a Git request for any repository with, reading or
     * writing. Whoever forwards a request with it decides what that request may reach.
     */
    public Future<String> findGitAuthorization() {
        return adminToken().map(token -> "token " + token);
    }

    /**
     * The size in bytes of the repositories of the organization {@code name} together, as Gitea last measured each;
     * 0 for an organization that doesn't exist.
     */
    public Future<Long> findOrganizationSize(String name) {
        return findOrganizationSize(name, 1, 0L);
    }

    // Gitea pages the repository list; an empty page ends it
    private Future<Long> findOrganizationSize(String name, int page, long found) {
        return send(HttpMethod.GET, "/orgs/" + name + "/repos?limit=" + REPOSITORY_PAGE_SIZE + "&page=" + page, null)
                .compose(response -> {
                    Future<Long> ret;
                    if (response.statusCode() == 404) {
                        ret = Future.succeededFuture(found);
                    } else {
                        ret = expect(response, "list the repositories of " + name, 200).compose(v -> {
                            JsonArray repositories = response.bodyAsJsonArray();
                            // Gitea reports a repository's size in KiB
                            long size = repositories.stream()
                                                    .map(JsonObject.class::cast)
                                                    .mapToLong(repository -> repository.getLong("size", 0L) * 1024)
                                                    .sum();
                            return repositories.isEmpty()
                                    ? Future.succeededFuture(found)
                                    : findOrganizationSize(name, page + 1, found + size);
                        });
                    }
                    return ret;
                });
    }

    // A token this client created is named kinotic-<creation time in milliseconds>-<uuid>
    private static boolean createdBefore(String name, long instant) {
        boolean ret = false;
        if (name != null && name.startsWith(TOKEN_NAME_PREFIX)) {
            String[] parts = name.substring(TOKEN_NAME_PREFIX.length()).split("-", 2);
            try {
                ret = Long.parseLong(parts[0]) < instant;
            } catch (NumberFormatException e) {
                // a token named by someone else stays
            }
        }
        return ret;
    }

    private Future<HttpResponse<Buffer>> send(HttpMethod method, String uri, JsonObject body) {
        return sendWithToken(method, uri, body).compose(response -> {
            Future<HttpResponse<Buffer>> ret;
            if (response.statusCode() == 401) {
                // Gitea no longer holds the token, as after a restore from a backup, so the call is made with a new one
                adminTokenRefreshAt = 0;
                ret = sendWithToken(method, uri, body);
            } else {
                ret = Future.succeededFuture(response);
            }
            return ret;
        });
    }

    private Future<HttpResponse<Buffer>> sendWithToken(HttpMethod method, String uri, JsonObject body) {
        return adminToken().compose(token -> send(request(method, uri).putHeader("Authorization", "token " + token), body));
    }

    // Basic authentication: Gitea manages an account's tokens only for a request signed in this way
    private Future<HttpResponse<Buffer>> sendWithPassword(HttpMethod method, String uri, JsonObject body) {
        return send(request(method, uri).basicAuthentication(ADMIN_USERNAME, giteaProperties.getAdminPassword()), body);
    }

    // Gitea hashes a password on every request that presents one, which costs it some 80 ms of a core, and looks a
    // token up in a tenth of that, so the administrator's calls present a token of its own. The token is replaced at
    // half its lifetime, and the ones older than the whole of it are deleted then, so one in use is never deleted.
    private Future<String> adminToken() {
        long now = System.currentTimeMillis();
        Future<String> ret;
        if (now < adminTokenRefreshAt) {
            ret = Future.succeededFuture(adminToken);
        } else {
            // the creation completes on the context of the caller that started it, and every other caller goes on
            // in its own
            ret = Future.fromCompletionStage(createAdminToken(now).toCompletionStage(), vertx.getOrCreateContext());
        }
        return ret;
    }

    // Every call made while the token is due waits for the one creation, which costs Gitea two password hashes
    private synchronized Future<String> createAdminToken(long now) {
        Future<String> ret = adminTokenCreation;
        if (ret == null) {
            JsonObject body = new JsonObject().put("name", TOKEN_NAME_PREFIX + now + "-" + UUID.randomUUID())
                                              .put("scopes", new JsonArray().add(ADMIN_TOKEN_SCOPE));
            ret = deleteAdminTokensCreatedBefore(now - ADMIN_TOKEN_LIFETIME.toMillis())
                    .compose(v -> sendWithPassword(HttpMethod.POST, ADMIN_TOKENS_URI, body))
                    .compose(created -> expect(created, "create a token of the administrator", 201)
                            .map(v -> created.bodyAsJsonObject().getString("sha1")))
                    .onSuccess(token -> {
                        // the token first: a reader that sees the new time finds the new token
                        adminToken = token;
                        adminTokenRefreshAt = now + ADMIN_TOKEN_LIFETIME.toMillis() / 2;
                    });
            adminTokenCreation = ret;
            // registered once the field is set, so a creation that has ended by now still clears it
            ret.onComplete(created -> endAdminTokenCreation());
        }
        return ret;
    }

    private synchronized void endAdminTokenCreation() {
        adminTokenCreation = null;
    }

    private Future<Void> deleteAdminTokensCreatedBefore(long instant) {
        return sendWithPassword(HttpMethod.GET, ADMIN_TOKENS_URI, null)
                .compose(listed -> expect(listed, "list the tokens of the administrator", 200).map(v -> listed.bodyAsJsonArray()))
                .compose(tokens -> Future.all(tokens.stream()
                                                    .map(JsonObject.class::cast)
                                                    .filter(token -> createdBefore(token.getString("name"), instant))
                                                    .map(token -> sendWithPassword(HttpMethod.DELETE,
                                                                                   ADMIN_TOKENS_URI + "/" + token.getLong("id"), null))
                                                    .toList()))
                .mapEmpty();
    }

    private Future<Void> ensureNoOne() {
        byte[] password = new byte[32];
        RANDOM.nextBytes(password);
        JsonObject account = new JsonObject().put("username", NO_ONE_USERNAME)
                                              .put("email", NO_ONE_USERNAME + "@kinotic.invalid")
                                              .put("password", HexFormat.of().formatHex(password))
                                              .put("must_change_password", false)
                                              .put("restricted", true)
                                              .put("visibility", "private");
        // 409: the account exists from an earlier move
        return send(HttpMethod.POST, "/admin/users", account)
                .compose(created -> expect(created, "create the account " + NO_ONE_USERNAME, 201, 409));
    }

    private HttpRequest<Buffer> request(HttpMethod method, String uri) {
        return webClient.requestAbs(method, giteaProperties.getApiUrl() + "/api/v1" + uri);
    }

    private static Future<HttpResponse<Buffer>> send(HttpRequest<Buffer> request, JsonObject body) {
        return body != null ? request.sendJsonObject(body) : request.send();
    }

    private static Future<Void> expect(HttpResponse<Buffer> response, String operation, Integer... accepted) {
        Future<Void> ret;
        if (Set.of(accepted).contains(response.statusCode())) {
            ret = Future.succeededFuture();
        } else {
            ret = Future.failedFuture(new IllegalStateException("Gitea answered " + response.statusCode()
                                                                + " when asked to " + operation + ": " + response.bodyAsString()));
        }
        return ret;
    }

}
