package org.kinotic.domain.internal.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;

import java.util.Date;

/**
 * The claim of an organization on the slug of its name, which no other organization's name may share while the claim
 * stands.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class OrganizationSlug implements Identifiable<String> {

    /** The slug of the organization's name. */
    private String id;

    /** The organization whose name it is. */
    private String organizationId;

    private Date created;

}
