package org.kinotic.system.api.model;

import lombok.Getter;
import org.kinotic.domain.api.model.OrganizationActivity;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/** How many of a set of organizations reached each step from signing up to using Kinotic, as of the last rollup. */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class ActivityFunnel {

    /** The number of organizations. */
    private long organizationCount;

    /** The number of organizations whose users connected an LLM assistant. */
    private long llmConnectedCount;

    /** The number of organizations for which Kin took a turn building an application. */
    private long builtWithKinCount;

    /** The number of organizations with at least one application. */
    private long withApplicationCount;

    /** The number of organizations with at least one project, which holds the code of an application in its repository. */
    private long withProjectCount;

    /** The number of organizations that deployed code of their own, past a project's starter template. */
    private long deployedCount;

    /** The number of organizations that were {@link OrganizationActivity#isActive() active} in the last 7 days. */
    private long activeLast7DaysCount;
}
