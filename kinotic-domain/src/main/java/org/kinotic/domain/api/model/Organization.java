package org.kinotic.domain.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;

import java.util.Date;

/**
 * Represents an organization developing applications on the Kinotic OS platform.
 * Organizations provide the boundary for teams, applications, users, and the OIDC providers
 * their sign-ins offer.
 * <p>
 * No two organizations' names have the same slug, so a person can name an organization by typing its name.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class Organization implements Identifiable<String> {

    /**
     * The organization's id: random lowercase letters and digits, assigned when the organization is created, fixed
     * from then on and never given to another organization. The oldest organizations have the slug of their name as
     * their id. It names the organization in its hosts, its zones and its login's URL, so it is
     * public, and no organization may ever be told apart by a secret in its id.
     */
    private String id;

    private String name;

    /**
     * The slug of {@link #name}, set when the organization is created: lowercase letters, digits and dashes. No two
     * organizations have the same slug, so a person names the organization by typing its name.
     */
    private String slug;

    private String description;

    /**
     * User ID of the administrator who created this organization.
     */
    private String createdBy;

    private Date created;

    private Date updated;

}
