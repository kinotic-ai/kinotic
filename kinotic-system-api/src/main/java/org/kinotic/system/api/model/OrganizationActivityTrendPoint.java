package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * How many organizations there were on one day, and how many of them built that day.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class OrganizationActivityTrendPoint {

    /** The start of the day, in UTC. */
    private Date day;

    /** The number of organizations created by the end of that day. */
    private long organizationCount;

    /** The number of those organizations for which Kin or a connected LLM assistant built that day. */
    private long activeCount;

}
