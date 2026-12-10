package org.kinotic.management.api.model.alert;

/**
 * What an {@link Alert} reports.
 */
public enum AlertType {

    /**
     * An advisory affects packages of a project's SBOM. Raised for the project's organization and
     * kept while the advisory affects the project.
     */
    VULNERABILITY,

    /**
     * A microservice's deployment failed, or its VM exited. Raised for the project's organization
     * and kept until the microservice's next deployment succeeds.
     */
    MICROSERVICE_FAILING,

    /**
     * A workload was refused a place on a worker node for lack of capacity. Raised for the system and
     * kept until a workload is next placed where this one was refused.
     */
    PLACEMENT_REFUSED

}
