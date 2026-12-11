import type { AlertType } from '@/api/model/alert/AlertType'
import type { PlacementRequest } from '@/api/model/alert/PlacementRequest'
import type { VulnerabilityFinding } from '@/api/model/vulnerability/VulnerabilityFinding'

/**
 * Something that needs a person's attention, kept while it does: whatever detects the problem raises
 * the alert and deletes it once the problem is gone. An organization's alerts are its own to read and
 * acknowledge; an alert of the system names no organization and is read by system users.
 */
export class Alert {

    /**
     * <projectId>~<advisoryId> for a VULNERABILITY, and the type and subjectId for every other type,
     * so a problem found again is the alert it already has.
     */
    public id!: string

    /**
     * The organization the alert is for, or null for an alert of the system.
     */
    public organizationId: string | null = null

    public applicationId: string | null = null

    public projectId: string | null = null

    public type!: AlertType

    /**
     * The record the problem is with: the microservice deployment of a MICROSERVICE_FAILING, and the
     * worker node of a PLACEMENT_REFUSED, or null when the workload could have gone on any node.
     */
    public subjectId: string | null = null

    /**
     * What went wrong the last time the problem was found, or null for a VULNERABILITY, whose finding
     * says it.
     */
    public reason: string | null = null

    /**
     * The advisory and the project's packages it affects, for a VULNERABILITY.
     */
    public finding: VulnerabilityFinding | null = null

    /**
     * The room the last refused workload asked for, for a PLACEMENT_REFUSED; the alert lasts until
     * that room is there.
     */
    public placementRequest: PlacementRequest | null = null

    /**
     * When the problem was first found.
     */
    public created: string | null = null

    /**
     * Whether a person the alert is for has marked it as seen. A vulnerability finding that gets
     * worse, by a higher severity or another affected package, leaves its alert unacknowledged again.
     */
    public acknowledged: boolean = false

}
