package org.kinotic.management.api.model.alert;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;
import org.kinotic.management.api.model.vulnerability.VulnerabilityFinding;

import java.util.Date;

/**
 * Something that needs a person's attention, kept while it does: whatever detects the problem raises
 * the alert and deletes it once the problem is gone. An organization's alerts are its own to read and
 * acknowledge; an alert of the system names no organization and is read by system users.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class Alert implements ApplicationScoped<String> {

    /**
     * {@code <projectId>~<advisoryId>} for a {@link AlertType#VULNERABILITY}, and the type and
     * {@link #subjectId} for every other type, so a problem found again is the alert it already has.
     */
    private String id;

    /**
     * The organization the alert is for, or null for an alert of the system.
     */
    private String organizationId;

    private String applicationId;

    private String projectId;

    private AlertType type;

    /**
     * The record the problem is with: the microservice deployment of a
     * {@link AlertType#MICROSERVICE_FAILING}, and the worker node of a {@link AlertType#PLACEMENT_REFUSED},
     * or null when the workload could have gone on any node.
     */
    private String subjectId;

    /**
     * What went wrong the last time the problem was found, or null for a {@link AlertType#VULNERABILITY},
     * whose {@link #finding} says it.
     */
    private String reason;

    /**
     * The advisory and the project's packages it affects, for a {@link AlertType#VULNERABILITY}.
     */
    private VulnerabilityFinding finding;

    /**
     * The room the last refused workload asked for, for a {@link AlertType#PLACEMENT_REFUSED}; the alert
     * lasts until that room is there.
     */
    private PlacementRequest placementRequest;

    /**
     * When the problem was first found.
     */
    private Date created;

    /**
     * Whether a person the alert is for has marked it as seen. A vulnerability finding that gets
     * worse, by a higher severity or another affected package, leaves its alert unacknowledged again.
     */
    private boolean acknowledged;

}
