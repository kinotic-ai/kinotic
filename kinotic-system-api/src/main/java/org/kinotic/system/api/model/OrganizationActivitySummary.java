package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.DeviceType;

import java.util.Date;
import java.util.Map;

/**
 * How many organizations reached each step from signing up to using Kinotic, and where their founders signed
 * up from, as of the last daily rollup.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class OrganizationActivitySummary {

    /** Whether the system's {@code kinotic.cloud} feature flag is on, so sign-ups and the daily rollup are recorded. */
    private boolean enabled;

    /** The number of organizations. */
    private long organizationCount;

    /** The number of organizations whose users connected an LLM assistant. */
    private long llmConnectedCount;

    /** The number of organizations with at least one application. */
    private long withApplicationCount;

    /** The number of organizations with a user who signed in, or a project deploy that started, in the last 7 days. */
    private long activeLast7DaysCount;

    /** The number of organizations by the country their founder signed up from, for those whose country was recorded. */
    private Map<String, Long> countByCountry;

    /** The number of organizations by the type of device their founder signed up on, for those whose sign-up was recorded. */
    private Map<DeviceType, Long> countByDeviceType;

    /** When the last rollup ran, or {@code null} when none has. */
    private Date rolledUp;

}
