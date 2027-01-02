package org.kinotic.authz.api.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The OpenFGA engine every authorization store lives in. Configured under {@code kinotic.authz.*}.
 * Created by Navíd Mitchell 🤪on 10/4/26
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class AuthzProperties {

    /**
     * Base URL of OpenFGA's HTTP API; override per environment via {@code kinotic.authz.apiUrl}
     * (env {@code KINOTIC_AUTHZ_APIURL}).
     */
    @NotBlank
    private String apiUrl = "http://localhost:8080";

    /**
     * The pre-shared key OpenFGA authenticates API calls with, or empty when its API is unauthenticated, as in
     * local development.
     */
    private String apiToken;

    /**
     * Has the server place the records it finds stored in the authorization graph when it starts: the
     * organizations and applications not yet in it and, for a system with no administrator, its system users,
     * machines and nodes. For a deployment whose records are written by a migration or a script instead of the
     * services, which place what they create; set via {@code kinotic.authz.seedGraph}
     * (env {@code KINOTIC_AUTHZ_SEEDGRAPH}).
     */
    private boolean seedGraph = false;

    /**
     * Has an organization and an application stored before the authorization graph, when they are placed in it, keep
     * the access their users had before the graph decided it: every enabled member administers the organization,
     * and every user of the application reads, edits and deletes the rows of its entity definitions within its
     * own tenant. Each is a grant an administrator can revoke. An application created while this is set starts with
     * no grant, unless the server stopped while creating it, so it is unset once the upgraded deployment's records are
     * placed. For a deployment upgraded with users on it; set via {@code kinotic.authz.seedPriorAccess}
     * (env {@code KINOTIC_AUTHZ_SEEDPRIORACCESS}).
     */
    private boolean seedPriorAccess = false;

}
