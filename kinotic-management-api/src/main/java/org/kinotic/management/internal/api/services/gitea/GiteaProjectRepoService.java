package org.kinotic.management.internal.api.services.gitea;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.management.api.config.GiteaProperties;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.ProjectRepoToken;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.api.services.GiteaGitAccessService;
import org.kinotic.management.internal.api.services.ProjectRepoFiles;
import org.kinotic.management.internal.api.services.ProjectRepoTokenIssuer;
import org.kinotic.management.internal.api.model.GitCommit;
import org.kinotic.management.internal.api.model.GitFile;
import org.kinotic.management.internal.api.model.GitTree;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

/**
 * Issues the credentials of projects' repositories on the Gitea server the system administers, and decides what a
 * Git request presenting one may do. A token names one repository, the access it grants there and when it expires,
 * an hour after it was issued, under a signature of this system's, so it is issued and checked without a call to
 * Gitea. It is a credential at the management server's Git endpoint alone ({@link GiteaProperties#GIT_PROXY_PATH}).
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty("kinotic.managementApi.gitea.apiUrl")
public class GiteaProjectRepoService implements ProjectRepoTokenIssuer, ProjectRepoFiles, GiteaGitAccessService {

    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    // Separates the key tokens are signed with from every other use of the secret it is derived from
    private static final String SIGNING_KEY_PURPOSE = "git-token";
    // Separates a token's claims from its signature, and is in neither: both are base64url
    private static final String SIGNATURE_SEPARATOR = ".";
    // Separates the claims: the access, the expiry in epoch seconds, then the repository's full name
    private static final String CLAIM_SEPARATOR = "\n";

    private final GiteaClient giteaClient;
    private final GiteaProperties giteaProperties;
    private final KinoticManagementApiProperties properties;

    @Override
    public RepoHostType repoHost() {
        return RepoHostType.GITEA;
    }

    @Override
    public Future<ProjectRepoToken> issueReadToken(Project project) {
        return Future.succeededFuture(issue(project, GiteaRepoAccess.READ, giteaProperties.getWorkloadGitBaseUrl()));
    }

    @Override
    public Future<ProjectRepoToken> issueWriteToken(Project project) {
        String apiBaseUrl = properties.getManagementApi().getApiBaseUrl();
        Validate.validState(apiBaseUrl != null, "kinotic.managementApi.apiBaseUrl is required to issue a Gitea write token");
        return Future.succeededFuture(issue(project, GiteaRepoAccess.WRITE, apiBaseUrl + GiteaProperties.GIT_PROXY_PATH));
    }

    @Override
    public Future<GitTree> findFiles(Project project, String commitSha) {
        return giteaClient.findFiles(project.getRepoFullName(), commitSha);
    }

    @Override
    public Future<String> findHead(Project project) {
        return giteaClient.findHead(project.getRepoFullName(), project.getRepoDefaultBranch());
    }

    @Override
    public Future<String> findFile(Project project, String commitSha, String path) {
        return giteaClient.findFile(project.getRepoFullName(), commitSha, path);
    }

    @Override
    public Future<List<GitCommit>> findCommits(Project project, int limit) {
        return giteaClient.findCommits(project.getRepoFullName(), project.getRepoDefaultBranch(), limit);
    }

    @Override
    public Future<String> findCommitDiff(Project project, String commitSha) {
        return giteaClient.findCommitDiff(project.getRepoFullName(), commitSha);
    }

    @Override
    public Future<String> commitFiles(Project project, String parentSha, String message, List<GitFile> files) {
        return giteaClient.commitFiles(project.getRepoFullName(), project.getRepoDefaultBranch(), parentSha, message, files);
    }

    @Override
    public boolean permits(String token, String repoFullName, boolean push) {
        boolean ret = false;
        int separator = token.lastIndexOf(SIGNATURE_SEPARATOR);
        if (separator > 0) {
            try {
                byte[] claims = Base64.getUrlDecoder().decode(token.substring(0, separator));
                byte[] signature = Base64.getUrlDecoder().decode(token.substring(separator + 1));
                // compared in constant time, and before the claims are read, so only claims this system signed are parsed
                if (MessageDigest.isEqual(sign(claims), signature)) {
                    String[] parts = new String(claims, StandardCharsets.UTF_8).split(CLAIM_SEPARATOR, 3);
                    GiteaRepoAccess access = GiteaRepoAccess.valueOf(parts[0]);
                    ret = Instant.now().getEpochSecond() < Long.parseLong(parts[1])
                          // the name as it was issued: Gitea also answers to other spellings of it, which grant nothing
                          && parts[2].equals(repoFullName)
                          && (!push || access == GiteaRepoAccess.WRITE);
                }
            } catch (IllegalArgumentException e) {
                // not base64url: no token of this system's
            }
        }
        return ret;
    }

    @Override
    public Future<String> findGiteaAuthorization() {
        return giteaClient.findGitAuthorization();
    }

    /**
     * Pushes every branch and tag of the project's repository to the repository {@code target} names, replacing what
     * that repository holds.
     *
     * @param project a project whose repository is on Gitea
     * @param target  a token that may write to the repository to push to, with its clone URL
     */
    public Future<Void> pushRepository(Project project, ProjectRepoToken target) {
        return giteaClient.pushTo(project.getRepoFullName(), target.getCloneUrl(), GiteaProperties.GIT_TOKEN_USERNAME, target.getToken());
    }

    /**
     * Refuses every push to the project's repository until {@link #allowPushes}, so what
     * {@link #pushRepository} copies is everything the repository will ever hold.
     */
    public Future<Void> denyPushes(Project project) {
        return giteaClient.denyPushes(project.getRepoFullName());
    }

    /** Accepts pushes to the project's repository again. */
    public Future<Void> allowPushes(Project project) {
        return giteaClient.allowPushes(project.getRepoFullName());
    }

    /**
     * Deletes the project's repository, which ends what every token issued for it reaches. Succeeds when it is
     * already gone.
     */
    public Future<Void> deleteRepository(Project project) {
        return project.getRepoFullName() != null
                ? giteaClient.deleteRepository(project.getRepoFullName())
                : Future.succeededFuture();
    }

    /**
     * Deletes the organization on Gitea that owns the repositories of organization {@code organizationId}'s
     * projects, with every repository it still holds. Succeeds when it is already gone.
     */
    public Future<Void> deleteOrganization(String organizationId) {
        // GiteaProjectRepoProvisioner names the Gitea organization by the organization's id
        return giteaClient.deleteOrganization(organizationId);
    }

    private ProjectRepoToken issue(Project project, GiteaRepoAccess access, String gitBaseUrl) {
        Instant expiresAt = Instant.now().plus(TOKEN_LIFETIME);
        byte[] claims = String.join(CLAIM_SEPARATOR, access.name(), Long.toString(expiresAt.getEpochSecond()), project.getRepoFullName())
                              .getBytes(StandardCharsets.UTF_8);
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        return new ProjectRepoToken(encoder.encodeToString(claims) + SIGNATURE_SEPARATOR + encoder.encodeToString(sign(claims)),
                                    expiresAt,
                                    gitBaseUrl + "/" + project.getRepoFullName() + ".git",
                                    project.getRepoDefaultBranch());
    }

    // The management and system servers both issue tokens and hold no other secret in common with each other alone,
    // so the signing key is derived from the administrator's password
    private byte[] sign(byte[] claims) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(giteaProperties.getAdminPassword().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            byte[] key = mac.doFinal(SIGNING_KEY_PURPOSE.getBytes(StandardCharsets.UTF_8));
            mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
            return mac.doFinal(claims);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(HMAC_ALGORITHM + " is unavailable", e);
        }
    }

}
