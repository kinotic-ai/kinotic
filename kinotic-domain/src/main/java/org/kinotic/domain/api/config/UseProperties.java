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
     * The most messages one account may send Kin on one UTC day: an organization's member in its portal, or a
     * user of one application. A message a delegate sends counts as its owner's. Null sets no limit, which suits an installation
     * whose own LLM account pays for its users.
     */
    @Positive
    private Integer dailyMessageLimit;

}
