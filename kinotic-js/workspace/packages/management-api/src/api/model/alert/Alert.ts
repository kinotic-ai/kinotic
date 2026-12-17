import type { AlertType } from '@/api/model/alert/AlertType'

/**
 * Something that needs a person's attention, kept while it does: whatever detects the problem raises
 * the alert and deletes it once the problem is gone. An organization's alerts are its own to read and
 * acknowledge; an alert of the system names no organization and is read by system users. The concrete
 * subtype states what the alert reports and carries what only that report has; type tells them apart.
 */
export class Alert {

    /**
     * <projectId>~<advisoryId> for a VulnerabilityAlert, and the type and subjectId for every other type,
     * so a problem found again is the alert it already has.
     */
    public id!: string

    /**
     * The organization the alert is for, or null for an alert of the system.
     */
    public organizationId: string | null = null

    public applicationId: string | null = null

    public projectId: string | null = null

    /**
     * What the alert reports; fixed by the concrete subtype.
     */
    public type!: AlertType

    /**
     * The record the problem is with: the microservice deployment of a MicroserviceFailingAlert, the
     * worker node of a PlacementRefusedAlert, or null when the workload could have gone on any node, and
     * the pending sign-up of a VerificationEmailFailedAlert.
     */
    public subjectId: string | null = null

    /**
     * What went wrong the last time the problem was found, or null for a VulnerabilityAlert, whose
     * finding says it.
     */
    public reason: string | null = null

    /**
     * When the problem was first found.
     */
    public created: string | null = null

    /**
     * Whether a person the alert is for has marked it as seen.
     */
    public acknowledged: boolean = false

}
