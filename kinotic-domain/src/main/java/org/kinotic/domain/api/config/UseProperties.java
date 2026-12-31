package org.kinotic.domain.api.config;

import jakarta.validation.Valid;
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
     * The most messages one member of an organization may send Kin in its portal on one UTC day. A message a
     * delegate sends counts as its owner's. Null sets no limit, which suits an installation whose own LLM account
     * pays for its users.
     */
    @Positive
    private Integer memberDailyMessageLimit;

    /**
     * The most messages the users of all of one organization's applications may send Kin together on one UTC day.
     * Null sets no limit, which suits an installation whose own LLM account pays for its users.
     */
    @Positive
    private Integer applicationDailyMessageLimit;

    /**
     * The most turns one server runs at once, of members and of applications' users together. A message sent while
     * that many run is refused, and the user is asked to try again. A turn holds its conversation and the answers of
     * its tools in memory until it ends, so the limit is sized to the server's heap.
     */
    @Positive
    private int maxRunningTurns = 100;

    /**
     * What the installation spends on Kin building applications in the portal.
     */
    @Valid
    private UseBuildProperties build = new UseBuildProperties();

}
