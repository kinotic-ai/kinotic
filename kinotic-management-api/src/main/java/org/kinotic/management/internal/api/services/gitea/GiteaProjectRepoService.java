package org.kinotic.management.internal.api.services.gitea;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.management.api.config.GiteaProperties;
import org.kinotic.management.api.config.KinoticManagementApiProperties;
import org.kinotic.management.api.model.Project;
import org.kinotic.management.api.model.ProjectRepoToken;
import org.kinotic.management.api.model.RepoHostType;
import org.kinotic.management.internal.api.services.ProjectRepoTokenIssuer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;

/**
 * Issues the credentials of projects' repositories on the Gitea server the system administers. Each repository is
 * read through one Gitea account that is a read-only collaborator of it alone, and written through another that may
 * write it alone, so a token reaches exactly one repository with exactly the access asked for. A token is deleted once
 * an hour has passed since it was issued.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty("kinotic.managementApi.gitea.apiUrl")
public class GiteaProjectRepoService implements ProjectRepoTokenIssuer {

    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);
    // Gitea tokens have no expiry of their own, so the expired ones are deleted by a sweep, which bounds how long a
    // token outlives its lifetime
    private static final Duration SWEEP_INTERVAL = Duration.ofMinutes(5);

    private final Vertx vertx;
    private final GiteaClient giteaClient;
    private final GiteaProperties giteaProperties;
    private final KinoticManagementApiProperties properties;

    @EventListener
    public void onApplicationReadyEvent(ApplicationReadyEvent event) {
        deleteExpiredTokens();
        vertx.setPeriodic(SWEEP_INTERVAL.toMillis(), id -> deleteExpiredTokens());
    }

    private void deleteExpiredTokens() {
        long expired = System.currentTimeMillis() - TOKEN_LIFETIME.toMillis();
        giteaClient.findAllUsernames()
                   .compose(usernames -> Future.all(usernames.stream()
                                                             .filter(GiteaProjectRepoService::isRepositoryAccount)
                                                             .map(username -> giteaClient.deleteTokensCreatedBefore(username, expired))
                                                             .toList()))
                   .onFailure(err -> log.warn("Deleting the expired tokens of the Gitea repository accounts failed", err));
    }

    @Override
    public RepoHostType repoHost() {
        return RepoHostType.GITEA;
    }

    @Override
    public Future<ProjectRepoToken> issueReadToken(Project project) {
        return issue(project, GiteaRepoAccess.READ, giteaProperties.getWorkloadBaseUrl());
    }

    @Override
    public Future<ProjectRepoToken> issueWriteToken(Project project) {
        String apiBaseUrl = properties.getManagementApi().getApiBaseUrl();
        Validate.validState(apiBaseUrl != null, "kinotic.managementApi.apiBaseUrl is required to issue a Gitea write token");
        return issue(project, GiteaRepoAccess.WRITE, apiBaseUrl + GiteaProperties.GIT_PROXY_PATH);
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
     * Deletes the project's repository and the accounts it is read and written through, with their tokens. Succeeds
     * when they are already gone.
     */
    public Future<Void> deleteRepository(Project project) {
        Future<Void> repositoryDeleted = project.getRepoFullName() != null
                ? giteaClient.deleteRepository(project.getRepoFullName())
                : Future.succeededFuture();
        return repositoryDeleted.compose(v -> Future.all(Arrays.stream(GiteaRepoAccess.values())
                                                               .map(access -> giteaClient.deleteAccount(accountName(project, access)))
                                                               .toList()))
                                .mapEmpty();
    }

    private Future<ProjectRepoToken> issue(Project project, GiteaRepoAccess access, String cloneBaseUrl) {
        String username = accountName(project, access);
        Instant issuedAt = Instant.now();
        return giteaClient.ensureCollaborator(project.getRepoFullName(), username, access.getPermission())
                          .compose(v -> giteaClient.createToken(username, access.getScope(), TOKEN_LIFETIME))
                          .map(token -> new ProjectRepoToken(token,
                                                             issuedAt.plus(TOKEN_LIFETIME),
                                                             cloneBaseUrl + "/" + project.getRepoFullName() + ".git",
                                                             project.getRepoDefaultBranch()));
    }

    private static boolean isRepositoryAccount(String username) {
        return Arrays.stream(GiteaRepoAccess.values()).anyMatch(access -> username.startsWith(access.getAccountPrefix()));
    }

    // Gitea names an account in at most 40 characters, so the repository's account is named by a digest of the project
    private static String accountName(Project project, GiteaRepoAccess access) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                                         .digest((project.getOrganizationId() + "/" + project.getId()).getBytes(StandardCharsets.UTF_8));
            return access.getAccountPrefix() + HexFormat.of().formatHex(digest, 0, 8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

}
