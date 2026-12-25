package org.kinotic.management.internal.api.services.github.client;

import org.kinotic.management.internal.api.model.GitCommit;
import org.kinotic.management.internal.api.model.GitFile;
import org.kinotic.management.internal.api.model.GitTree;
import io.vertx.core.Future;
import io.vertx.core.buffer.Buffer;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.management.api.model.github.GitHubToken;

import java.util.List;
import java.util.Map;

/**
 * Single concentration point for GitHub REST API calls used by the platform: minting
 * installation access tokens, verifying install ownership at link time, creating
 * repos from a template, creating tags / branches.
 */
public interface GitHubApiClient {

    /** Standard token scopes used in the platform. */
    Map<String, String> READ_CONTENTS = Map.of("contents", "read");
    Map<String, String> WRITE_CONTENTS = Map.of("contents", "write");
    /**
     * Scope for {@link #createRepoFromTemplate}: repo creation is an administration
     * operation, and the generate endpoint additionally requires contents read.
     */
    Map<String, String> CREATE_REPOSITORY = Map.of("administration", "write",
                                                   "contents", "read");

    /**
     * Creates a blob on {@code repoFullName} and returns its SHA, for binary
     * content that cannot ride inline in {@link #createTree}.
     *
     * @param installationToken token with {@code contents:write} on the target repo
     */
    Future<String> createBlob(String installationToken,
                              String repoFullName,
                              byte[] content);

    /**
     * @param installationToken token with {@code contents:read} on the target repo
     * @return the SHA of the commit {@code branch} of {@code repoFullName} is at
     */
    Future<String> findHead(String installationToken, String repoFullName, String branch);

    /**
     * @param installationToken token with {@code contents:read} on the target repo
     * @param limit             the most commits to return
     * @return the latest commits of {@code branch} of {@code repoFullName}, the newest first
     */
    Future<List<GitCommit>> findCommits(String installationToken, String repoFullName, String branch, int limit);

    /**
     * @param installationToken token with {@code contents:read} on the target repo
     * @return what the commit {@code commitSha} of {@code repoFullName} changed in its parent, as a unified diff
     */
    Future<String> findCommitDiff(String installationToken, String repoFullName, String commitSha);

    /**
     * Commits {@code files} to {@code branch} of {@code repoFullName} in one commit on top of {@code parentSha}. A
     * file that exists keeps its mode, and deleting a file the commit does not hold changes nothing. Fails when
     * {@code parentSha} is no longer the branch's head.
     *
     * @param installationToken token with {@code contents:write} on the target repo
     * @return the new commit's SHA
     * @throws IllegalArgumentException when a file's path resolves outside the repository's root
     * @throws IllegalStateException    when a file to write is a symbolic link
     */
    Future<String> commitFiles(String installationToken,
                               String repoFullName,
                               String branch,
                               String parentSha,
                               String message,
                               List<GitFile> files);

    /**
     * Creates a root commit (no parents) pointing at {@code treeSha} and returns
     * the commit SHA.
     *
     * @param installationToken token with {@code contents:write} on the target repo
     */
    Future<String> createCommit(String installationToken,
                                String repoFullName,
                                String message,
                                String treeSha);

    /**
     * Creates a ref on {@code repoFullName}. Idempotent: a 422 with body
     * "Reference already exists" succeeds.
     *
     * @param installationToken token with {@code contents:write} on the target repo
     * @param repoFullName      {@code owner/repo} of the target repo
     * @param refName           fully qualified ref, e.g. {@code refs/tags/v1.2.0}
     *                          or {@code refs/heads/release-2026Q2}
     * @param sha               full 40-character commit SHA the ref should point at
     */
    Future<Void> createRef(String installationToken,
                           String repoFullName,
                           String refName,
                           String sha);

    /**
     * Creates a new repository under {@code owner} from {@code templateFullName}.
     * The App must have {@code Administration: Write} permission on the target
     * owner. Fails with an {@link AlreadyExistsException} if a repo with the given
     * name already exists under the owner.
     *
     * @param installationToken token with {@link #CREATE_REPOSITORY} scope on an
     *                          installation that has access to the template and the
     *                          target owner
     * @param templateFullName  {@code owner/repo} of the template
     * @param owner             target account login (user or org)
     * @param name              new repo name (must satisfy GitHub's name rules)
     * @param description       optional repo description
     * @param isPrivate         visibility of the new repo
     */
    Future<CreatedRepository> createRepoFromTemplate(String installationToken,
                                                     String templateFullName,
                                                     String owner,
                                                     String name,
                                                     String description,
                                                     boolean isPrivate);

    /**
     * Creates a complete Git tree (no base tree) on {@code repoFullName} from
     * {@code entries} and returns the tree SHA.
     *
     * @param installationToken token with {@code contents:write} on the target repo
     */
    Future<String> createTree(String installationToken,
                              String repoFullName,
                              List<TreeEntry> entries);

    /**
     * Downloads {@code ref} of {@code repoFullName} as a gzipped tarball. The
     * archive wraps all paths in a single root directory and fails with a 404
     * while the repo has no content yet.
     *
     * @param installationToken token with {@code contents:read} on the target repo
     * @param ref               branch, tag, or commit SHA
     */
    Future<Buffer> downloadTarball(String installationToken,
                                   String repoFullName,
                                   String ref);

    /**
     * Downloads the public repo {@code repoFullName} at {@code ref} as a gzipped tarball, which needs no token.
     * The archive wraps all paths in a single root directory.
     *
     * @param ref branch, tag, or commit SHA, or {@code HEAD} for the default branch
     */
    Future<Buffer> downloadPublicTarball(String repoFullName, String ref);

    /**
     * Reads the file at {@code path} of {@code repoFullName} as it is on {@code ref}.
     *
     * @param installationToken token with {@code contents:read} on the target repo
     * @param ref               branch, tag, or commit SHA
     * @param path              the file's path from the repository's root
     * @return the file's content as text, or null when {@code ref} has no file at the path
     * @throws IllegalArgumentException when the path resolves outside the repository's root
     */
    Future<String> findFile(String installationToken,
                            String repoFullName,
                            String ref,
                            String path);

    /**
     * Lists the files of {@code repoFullName} as they are on {@code ref}, in every directory.
     *
     * @param installationToken token with {@code contents:read} on the target repo
     * @param ref               branch, tag, or commit SHA
     */
    Future<GitTree> findFiles(String installationToken,
                               String repoFullName,
                               String ref);

    /**
     * Exchanges a user-authorization {@code code} from an install redirect for a GitHub
     * user access token acting on behalf of the user who authorized in the browser.
     */
    Future<String> exchangeUserAccessCode(String clientId, String clientSecret, String code);

    /**
     * Lists every installation the user behind {@code userAccessToken} has explicit
     * permission to access, paging until GitHub's collection is exhausted.
     */
    Future<List<InstallationDetails>> listUserInstallations(String userAccessToken);

    /**
     * The login of the GitHub account that owns this App.
     */
    Future<String> getAppOwnerLogin();

    /**
     * The login of the user behind {@code userAccessToken}.
     */
    Future<String> getAuthenticatedLogin(String userAccessToken);

    /**
     * Whether the user behind {@code userAccessToken} is an active owner of the GitHub organization
     * {@code organizationLogin}; false when the user is not a member of it.
     */
    Future<Boolean> isOrganizationOwner(String userAccessToken, String organizationLogin);

    /**
     * Returns a cached or freshly-minted installation access token whose remaining
     * life exceeds 10 minutes. Restricting {@code repoId} + {@code permissions}
     * produces a token that cannot exceed the requested permissions even if
     * intercepted; pass {@code null} for {@code repoId} when the operation targets
     * the installation rather than a specific repo (e.g. creating a new repo from
     * a template).
     *
     * @param installationId GitHub-side installation id (not the Kinotic doc id)
     * @param repoId         GitHub repository id, or {@code null} for an
     *                       installation-wide token
     * @param permissions    e.g. {@link #READ_CONTENTS} or {@link #WRITE_CONTENTS}
     */
    Future<GitHubToken> getToken(long installationId,
                                 Long repoId,
                                 Map<String, String> permissions);

    /**
     * Moves an existing ref on {@code repoFullName} to {@code sha}.
     *
     * @param installationToken token with {@code contents:write} on the target repo
     * @param refName           ref without the {@code refs/} prefix, e.g. {@code heads/main}
     * @param force             move the ref even when the update is not fast-forward
     */
    Future<Void> updateRef(String installationToken,
                           String repoFullName,
                           String refName,
                           String sha,
                           boolean force);
}
