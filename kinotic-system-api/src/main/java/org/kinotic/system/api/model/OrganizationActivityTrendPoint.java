package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * How many organizations the first rollup of one day recorded, and how many of them were active.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class OrganizationActivityTrendPoint {

    /** The start of the day, in UTC. */
    private Date day;

    /** The number of organizations recorded that day. */
    private long organizationCount;

    /** The number of those organizations that were active in the 7 days before that day's rollup. */
    private long activeCount;

}
