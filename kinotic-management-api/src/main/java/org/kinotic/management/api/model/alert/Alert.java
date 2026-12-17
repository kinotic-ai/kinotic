package org.kinotic.management.api.model.alert;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;

import java.util.Date;

/**
 * Something that needs a person's attention, kept while it does: whatever detects the problem raises
 * the alert and deletes it once the problem is gone. An organization's alerts are its own to read and
 * acknowledge; an alert of the system names no organization and is read by system users. The concrete
 * subtype states what the alert reports and carries what only that report has; {@link #getType()} is
 * the persisted discriminator the document is deserialized by.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = VulnerabilityAlert.class, name = "VULNERABILITY"),
        @JsonSubTypes.Type(value = MicroserviceFailingAlert.class, name = "MICROSERVICE_FAILING"),
        @JsonSubTypes.Type(value = PlacementRefusedAlert.class, name = "PLACEMENT_REFUSED"),
        @JsonSubTypes.Type(value = VerificationEmailFailedAlert.class, name = "VERIFICATION_EMAIL_FAILED")
})
public abstract sealed class Alert implements ApplicationScoped<String>
        permits VulnerabilityAlert, MicroserviceFailingAlert, PlacementRefusedAlert, VerificationEmailFailedAlert {

    /**
     * {@code <projectId>~<advisoryId>} for a {@link VulnerabilityAlert}, and the type and
     * {@link #subjectId} for every other type, so a problem found again is the alert it already has.
     */
    private String id;

    /**
     * The organization the alert is for, or null for an alert of the system.
     */
    private String organizationId;

    private String applicationId;

    private String projectId;

    /**
     * The record the problem is with: the microservice deployment of a {@link MicroserviceFailingAlert},
     * the worker node of a {@link PlacementRefusedAlert}, or null when the workload could have gone
     * on any node, and the pending sign-up of a {@link VerificationEmailFailedAlert}.
     */
    private String subjectId;

    /**
     * What went wrong the last time the problem was found, or null for a {@link VulnerabilityAlert},
     * whose finding says it.
     */
    private String reason;

    /**
     * When the problem was first found.
     */
    private Date created;

    /**
     * Whether a person the alert is for has marked it as seen.
     */
    private boolean acknowledged;

    /**
     * What the alert reports; fixed by the concrete subtype and persisted as the discriminator.
     */
    public abstract AlertType getType();

}
