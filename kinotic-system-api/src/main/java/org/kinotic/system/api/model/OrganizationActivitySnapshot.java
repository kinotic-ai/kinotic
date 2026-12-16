package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;

import java.util.Date;

/**
 * One organization's activity on one day, as the daily rollup recorded it, so its activity can be followed over time.
 * Keyed by the organization's id and the day.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class OrganizationActivitySnapshot implements Identifiable<String> {

    /** The organization's id and the day, as {@code <organizationId>:<yyyy-MM-dd>}. */
    private String id;

    /** The organization's id. */
    private String organizationId;

    /** The start of the day, in UTC, the snapshot is of. */
    private Date day;

    /** Whether the organization was active in the 7 days before the rollup, as {@link OrganizationActivity#isActive()}. */
    private boolean active;

    /** The number of the organization's applications. */
    private long applicationCount;

    /** The number of users of the organization. */
    private long memberCount;

    /** The number of users of all the organization's applications. */
    private long applicationUserCount;

    /** The number of users of the organization who signed in in the 7 days before the rollup. */
    private long activeMembersLast7Days;

    /** The number of users of the organization's applications who signed in in the 7 days before the rollup. */
    private long activeApplicationUsersLast7Days;

    /** The number of LLM assistants and other MCP hosts the organization's users connected. */
    private long llmConnectionCount;

    /** The number of the organization's project deploys started in the 7 days before the rollup. */
    private long deploysLast7Days;

    /** The number of assistant conversations in the organization's applications updated in the 7 days before the rollup. */
    private long conversationsLast7Days;

}
