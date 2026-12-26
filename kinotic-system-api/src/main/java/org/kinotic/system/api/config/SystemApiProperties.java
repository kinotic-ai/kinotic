package org.kinotic.system.api.config;

import jakarta.validation.Valid;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * Configuration properties for the system-api module.
 * Accessible via {@code kinotic.systemApi.*}
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class SystemApiProperties {

    /**
     * Node health monitoring configuration.
     */
    private VmNodeProperties vmNode = new VmNodeProperties();

    /**
     * Retention of the records of workload runs.
     */
    private WorkloadProperties workload = new WorkloadProperties();

    /**
     * Deployment of customer project workloads from GitHub pushes.
     */
    @Valid
    private DeploymentProperties deployment = new DeploymentProperties();

    /**
     * Where each published UI is served from.
     */
    @Valid
    private UiDeploymentProperties uiDeployment = new UiDeploymentProperties();

    /**
     * The HubSpot account every organization's members are sent to as contacts in the lead stage.
     */
    private HubSpotProperties hubSpot = new HubSpotProperties();

    /**
     * The Meta ad account the names of the ads that brought founders are read from.
     */
    private MetaAdsProperties metaAds = new MetaAdsProperties();

    /**
     * When true, for an environment without access to OSV, no vulnerability advisories are read, and
     * a project's SBOM is checked against the advisories already stored when it is recorded.
     */
    private boolean disableOsvImport = false;

}
