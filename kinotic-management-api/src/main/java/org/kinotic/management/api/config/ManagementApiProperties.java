package org.kinotic.management.api.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 *
 * Created By Navíd Mitchell 🤪on 8/25/26
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class ManagementApiProperties {

    @Valid
    private GithubProperties github = new GithubProperties();

    @Valid
    private GiteaProperties gitea = new GiteaProperties();

    @Valid
    private EntityDefinitionProperties entityDefinition = new EntityDefinitionProperties();

    @Valid
    private BetaLimitsProperties betaLimits = new BetaLimitsProperties();

    /**
     * Base URL of the management server's API as a browser reaches it (no trailing slash): the base of the
     * management server's OIDC {@code redirect_uri}s, including the callback of each organization's own OIDC
     * configuration, and its OAuth issuer unless {@code kinotic.managementServer.issuerBaseUrl} is set.
     */
    private String apiBaseUrl;

    /**
     * Base URL of the system server's API as a browser reaches it (no trailing slash): the base of the system
     * server's OIDC {@code redirect_uri}s, including the callback of each of the system's own OIDC configurations,
     * and its OAuth issuer. Set where the system server runs.
     */
    private String systemApiBaseUrl;

    /**
     * Base URL of the Loki HTTP API the {@code LogService} reads workload logs from; override per
     * environment via {@code kinotic.managementApi.lokiUrl} (env {@code KINOTIC_MANAGEMENTAPI_LOKIURL}).
     */
    @NotBlank
    private String lokiUrl = "http://localhost:3100";

    /**
     * Base URL of the Tempo HTTP API the {@code TelemetryService} searches traces in; override per
     * environment via {@code kinotic.managementApi.tempoUrl} (env {@code KINOTIC_MANAGEMENTAPI_TEMPOURL}).
     */
    @NotBlank
    private String tempoUrl = "http://localhost:3200";

    /**
     * Base URL of the Mimir HTTP API the {@code TelemetryService} queries metrics from, whose
     * Prometheus API is served under {@code /prometheus}; override per environment via
     * {@code kinotic.managementApi.mimirUrl} (env {@code KINOTIC_MANAGEMENTAPI_MIMIRURL}).
     */
    @NotBlank
    private String mimirUrl = "http://localhost:9009";

    /**
     * The branch of the agent plugin's repository Kin reads its skills from: {@code main}, the plugin released
     * for Kinotic Cloud, or {@code stage}, the one for the stage environment. Override per environment via
     * {@code kinotic.managementApi.agentPluginBranch} (env {@code KINOTIC_MANAGEMENTAPI_AGENTPLUGINBRANCH}).
     */
    @NotBlank
    private String agentPluginBranch = "main";

    /**
     * Leaves out the MCP server on {@code POST /mcp}, for a server that runs management-api's services without an
     * API gateway.
     */
    private boolean disableMcpServer = false;

}
