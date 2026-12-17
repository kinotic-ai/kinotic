/**
 * What an alert reports.
 */
export enum AlertType {
    /**
     * An advisory affects packages of a project's SBOM. Raised for the project's organization and
     * kept while the advisory affects the project.
     */
    VULNERABILITY = 'VULNERABILITY',
    /**
     * A microservice's deployment failed, or its VM exited. Raised for the project's organization
     * and kept until the microservice's next deployment succeeds.
     */
    MICROSERVICE_FAILING = 'MICROSERVICE_FAILING',
    /**
     * A workload was refused a place on a worker node for lack of capacity. Raised for the system and
     * kept until a workload is next placed where this one was refused.
     */
    PLACEMENT_REFUSED = 'PLACEMENT_REFUSED',
    /**
     * The verification email of a person signing up with an email and a password could not be sent. Raised
     * for the system and kept until the email is sent, the sign-up is completed, or a resend finds it expired.
     */
    VERIFICATION_EMAIL_FAILED = 'VERIFICATION_EMAIL_FAILED'
}
