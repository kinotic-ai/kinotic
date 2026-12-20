package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * How many organizations were created on one day.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class SignUpTrendPoint {

    /** The start of the day, in the time zone the summary was asked for. */
    private Date day;

    /** The number of organizations created that day. */
    private long signUpCount;

}
