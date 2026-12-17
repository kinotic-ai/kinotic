package org.kinotic.management.api.model.alert;

/**
 * What an {@link Alert} reports.
 */
public enum AlertType {

    /**
     * A {@link VulnerabilityAlert}.
     */
    VULNERABILITY,

    /**
     * A {@link MicroserviceFailingAlert}.
     */
    MICROSERVICE_FAILING,

    /**
     * A {@link PlacementRefusedAlert}.
     */
    PLACEMENT_REFUSED,

    /**
     * A {@link VerificationEmailFailedAlert}.
     */
    VERIFICATION_EMAIL_FAILED

}
