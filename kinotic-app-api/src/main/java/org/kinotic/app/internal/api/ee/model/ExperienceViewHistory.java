package org.kinotic.app.internal.api.ee.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;

import java.util.ArrayList;
import java.util.List;

/**
 * The saved versions of one view, kept so its owner can go back to an earlier one. Its id is the view's id.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class ExperienceViewHistory implements ApplicationScoped<String> {

    private String id;

    private String organizationId;

    private String applicationId;

    /**
     * The most recent versions, the oldest first.
     */
    private List<ExperienceViewVersion> versions = new ArrayList<>();
}
