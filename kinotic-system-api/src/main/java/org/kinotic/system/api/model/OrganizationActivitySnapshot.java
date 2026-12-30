package org.kinotic.system.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import org.kinotic.domain.api.model.OrganizationActivity;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;

import java.util.Date;

/**
 * One organization's activity on one day, as the day's first rollup recorded it, so its activity can be followed over time.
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

    /** The start of the day, in UTC, the snapshot is of, sent as {@code @timestamp}. */
    @JsonProperty("@timestamp")
    private Date day;

    /** Whether the organization was active in the 7 days before the rollup, as {@link OrganizationActivity#isActive()}. */
    private boolean active;

    /** The number of the organization's applications. */
    private long applicationCount;

    /** The number of users of the organization. */
    private long memberCount;

    /** The number of users of all the organization's applications. */
    private long applicationUserCount;

    /** The number of LLM assistants and other MCP hosts the organization's users connected. */
    private long llmConnectionCount;

    /** The number of service calls the organization's users made in the 7 days before the rollup. */
    private long memberCallsLast7Days;

    /** The number of service calls the users of the organization's applications made in the 7 days before the rollup. */
    private long applicationUserCallsLast7Days;

    /** The number of tool calls the organization's connected LLM assistants made in the 7 days before the rollup. */
    private long llmCallsLast7Days;

    /** The number of turns Kin took building the organization's applications in the 7 days before the rollup. */
    private long builderTurnsLast7Days;

    /** The number of the {@link #builderTurnsLast7Days} a reviewer should look at, such as one that failed or was cut off. */
    private long flaggedBuilderTurnsLast7Days;

}
