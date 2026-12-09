package org.kinotic.domain.api.model.security;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.OrganizationScoped;

import java.util.Date;

/**
 * A group of an organization's members, or of the users of one of its applications: a name and a description for
 * the membership the group has in the authorization engine, where a grant made to the group reaches every member
 * it has at the time of a check.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class Group implements OrganizationScoped<String> {
    private String id;
    private String organizationId;
    /**
     * The application whose users the group holds, or null for a group of the organization's members.
     */
    private String applicationId;
    /**
     * Whether this is the group every user of the application joins when created, so the roles granted to it are
     * what a new user starts with.
     */
    private boolean defaultGroup;
    private String name;
    private String description;
    private Date created;
    private Date updated;
}
