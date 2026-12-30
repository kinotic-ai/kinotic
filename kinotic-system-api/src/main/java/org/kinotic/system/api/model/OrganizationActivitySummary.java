package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.DeviceType;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * How many organizations reached each step from signing up to using Kinotic, which ads brought them, and where
 * their founders signed up from, as of the last rollup.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class OrganizationActivitySummary {

    /** Whether the system's {@code kinotic.cloud} feature flag is on, so sign-ups and the hourly rollup are recorded. */
    private boolean enabled;

    /** How far all the organizations got. */
    private ActivityFunnel funnel;

    /**
     * How far the organizations each ad brought got, for those whose founder came through a link with UTM tags, the
     * ad with the most organizations first.
     */
    private List<CampaignFunnel> funnelByCampaign;

    /** The number of organizations by the country their founder signed up from, for those whose country was recorded. */
    private Map<String, Long> countByCountry;

    /** The number of organizations by the type of device their founder signed up on, for those whose sign-up was recorded. */
    private Map<DeviceType, Long> countByDeviceType;

    /** The number of entity definitions the organizations' projects model, all of them together. */
    private long entityDefinitionCount;

    /** The number of the organizations' users who built an application with Kin, all of them together. */
    private long builderCount;

    /** The number of the {@link #builderCount} who came back to build with Kin in a later session than their first. */
    private long returningBuilderCount;

    /**
     * The number of organizations created on each day from the start of the period, or the first sign-up when the
     * period has no start, through today, the earliest day first and days without a sign-up included.
     */
    private List<DailySignUpCount> signUpsByDay;

    /** When the last rollup ran, or {@code null} when none has. */
    private Date rolledUp;

}
