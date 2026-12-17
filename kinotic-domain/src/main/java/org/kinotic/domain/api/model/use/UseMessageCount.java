package org.kinotic.domain.api.model.use;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.OrganizationScoped;

/**
 * How many messages one account has sent Kin, the assistant of the User Specific Experience, on one day, which
 * the installation's daily message limit is held against. An account, an organization's member or a user of one
 * of its applications, has one count, which starts over on each new day.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseMessageCount implements OrganizationScoped<String> {

    /**
     * The id of the participant who sent the messages.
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
