package org.kinotic.domain.api.model.use;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.OrganizationScoped;

/**
 * How many messages Kin, the assistant of the User Specific Experience, was sent on one day, which the
 * installation's daily message limits are held against. Each member of an organization has one count, and the
 * users of all of the organization's applications share one. A count starts over on each new day.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseMessageCount implements OrganizationScoped<String> {

    /**
     * The id of the member who sent the messages, or of the organization for the count its applications' users share.
     */
    private String id;

    private String organizationId;

    /**
     * The UTC day the messages were sent on, as an ISO-8601 date.
     */
    private String day;

    /**
     * The messages sent on that day.
     */
    private int messages;
}
