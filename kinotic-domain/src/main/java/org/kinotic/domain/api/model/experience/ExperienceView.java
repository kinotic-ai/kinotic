package org.kinotic.domain.api.model.experience;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;
import org.kinotic.domain.api.model.Reconcilable;
import org.kinotic.domain.api.model.ReconcileState;
import org.kinotic.domain.api.model.license.EnterpriseFeature;

import java.util.Date;

/**
 * A view one user of an application had the assistant of the
 * {@link EnterpriseFeature#USER_SPECIFIC_EXPERIENCE User Specific Experience} write for them: its source, and the
 * bundle built from it that the application's page loads. Seen and changed only by the user who owns it.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class ExperienceView implements Reconcilable<ExperienceViewState>, ApplicationScoped<String> {

    private String id;

    private String organizationId;

    private String applicationId;

    /**
     * The id of the participant the view belongs to.
     */
    private String ownerId;

    private String name;

    private String description;

    /**
     * Whether the owner keeps the view among their saved views.
     */
    private boolean pinned;

    /**
     * The source of the view's latest version, an ES module.
     */
    private String source;

    /**
     * Where the bundle of the built version is loaded from, or {@code null} while none is stored.
     */
    private String url;

    /**
     * The id of the job run that last built the view.
     */
    private String lastJobRunId;

    /**
     * Why the last build failed, or {@code null} when it did not.
     */
    private String failure;

    /**
     * What the view should be, its latest version built, beside what it is: the phase its build is in and the
     * version whose bundle is stored.
     */
    private ReconcileState<ExperienceViewState> state = new ReconcileState<>();

    private Date created;

    private Date updated;
}
