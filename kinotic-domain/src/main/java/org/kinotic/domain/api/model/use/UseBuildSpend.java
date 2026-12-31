package org.kinotic.domain.api.model.use;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.OrganizationScoped;

/**
 * What Kin's builds cost in one week, which the installation's weekly build budget is held against. Each
 * organization has one, and the system has one for the builds of all organizations together. It starts over each
 * new week.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseBuildSpend implements OrganizationScoped<String> {

    /**
     * The id of the organization whose builds these are, or of the system for the builds of all organizations.
     */
    private String id;

    private String organizationId;

    /**
     * The ISO-8601 week in UTC the builds ran in, such as {@code 2026-W51}.
     */
    private String week;

    /**
     * What the builds of that week cost, in millionths of a US dollar.
     */
    private long microDollars;
}
