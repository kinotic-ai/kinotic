package org.kinotic.management.api.config;

import org.springframework.util.unit.DataSize;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The Gitea server the system hosts the repositories of organizations that have not linked GitHub on. Gitea is
 * offered beside GitHub when {@link #apiUrl} is set; every other field is then required.
 * <p>
 * In Kubernetes and on the development server the secret value {@link #adminPassword} is a file or entry of the
 * server's secrets, named after its property ({@code kinotic.managementApi.gitea.adminPassword}). Bound under
 * {@code kinotic.managementApi.gitea.*} via {@link KinoticManagementApiProperties}.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class GiteaProperties {

    /**
     * The path under {@code kinotic.managementApi.apiBaseUrl} at which the management server answers Git's smart HTTP
     * requests for the repositories on Gitea: a repository is cloned and pushed at this URL followed by
     * {@code /<owner>/<repo>.git}, with a token the system issued for it.
     */
    public static final String GIT_PROXY_PATH = "/git";

    /** The Git user a repository's token is the password of. */
    public static final String GIT_TOKEN_USERNAME = "x-access-token";

    /**
     * Base URL of Gitea as the management and system servers reach it (no trailing slash), whose {@code /api/v1} API
     * they administer it through, and to which the management server forwards Git's requests. Unset, Gitea is not
     * offered and every project's repository is on GitHub.
     */
    private String apiUrl;

    /**
     * The management server's Git endpoint ({@link #GIT_PROXY_PATH}) as a deployment's sync workload reaches it from
     * its micro VM (no trailing slash): the base of a read token's clone URL.
     */
    private String workloadGitBaseUrl;

    /**
     * Base URL of the management server as Gitea reaches it (no trailing slash): the base of the push webhook each
     * repository is given.
     */
    private String webhookBaseUrl;

    /**
     * Password of Gitea's {@code kinotic_admin} administrator, which the servers administer Gitea as and sign the
     * tokens of its repositories with.
     */
    private String adminPassword;

    /**
     * How much the repositories of one organization may hold together on Gitea. An organization at or over it is
     * refused every push until it moves a project to GitHub or deletes one.
     */
    private DataSize organizationStorageLimit = DataSize.ofGigabytes(1);

}
