package org.kinotic.management.api.config;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The Gitea server the system hosts the repositories of organizations that have not linked GitHub on. Gitea is
 * offered beside GitHub when {@link #apiUrl} is set; every other field is then required.
 * <p>
 * In Kubernetes and on the development server the secret values ({@link #adminPassword},
 * {@link #repositoryAccountPassword}) are files or entries of the server's secrets, each named after its property
 * (e.g. {@code kinotic.managementApi.gitea.adminPassword}). Bound under {@code kinotic.managementApi.gitea.*} via
 * {@link KinoticManagementApiProperties}.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class GiteaProperties {

    /**
     * The path under {@code kinotic.managementApi.apiBaseUrl} at which the management server forwards Git's smart HTTP
     * requests to Gitea: a repository is cloned and pushed at this URL followed by {@code /<owner>/<repo>.git}, with
     * a token {@code ProjectRepoCredentialService.issueWriteToken} issued.
     */
    public static final String GIT_PROXY_PATH = "/git";

    /**
     * Base URL of Gitea as the management and system servers reach it (no trailing slash), whose {@code /api/v1} API
     * they administer it through, and to which the management server forwards Git's requests. Unset, Gitea is not
     * offered and every project's repository is on GitHub.
     */
    private String apiUrl;

    /**
     * Base URL of Gitea as a deployment's sync workload reaches it from its micro VM: the base of a read token's
     * clone URL.
     */
    private String workloadBaseUrl;

    /**
     * Base URL of the management server as Gitea reaches it (no trailing slash): the base of the push webhook each
     * repository is given.
     */
    private String webhookBaseUrl;

    /** Password of Gitea's {@code kinotic_admin} administrator, which the servers administer Gitea as. */
    private String adminPassword;

    /**
     * Password of the accounts each repository is read and written through. Anyone holding it can sign in to Gitea
     * as any of them, so it is a secret wherever Gitea is reachable beyond the servers.
     */
    private String repositoryAccountPassword;

}
