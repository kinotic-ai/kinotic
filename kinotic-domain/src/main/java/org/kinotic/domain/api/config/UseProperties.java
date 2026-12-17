package org.kinotic.domain.api.config;

import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/**
 * Settings of the User Specific Experience, under {@code kinotic.domain.use}.
 */
@Getter
@Setter
public class UseProperties {

    /**
     * The most messages one user may send Kin in an organization within 24 hours, counted across the
     * organization's applications and its own conversations. Null sets no limit, which suits an installation
     * whose own LLM account pays for its users.
     */
    @Positive
    private Integer dailyMessageLimit;

}
