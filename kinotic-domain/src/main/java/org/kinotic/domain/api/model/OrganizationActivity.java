package org.kinotic.domain.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;

import java.util.Date;

/**
 * How far one organization has come with Kinotic and how active it is, as of the last rollup.
 * Keyed by the organization's id. The activity of a deleted organization keeps the counts and dates of its last
 * rollup, without what identifies a person: its name, its founder's name and email, and Meta's id of the click.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class OrganizationActivity implements Identifiable<String> {

    /** The organization's id. */
    private String id;

    /** The organization's name when the rollup ran, or {@code null} once the organization is deleted. */
    private String organizationName;

    /** When the organization was created. */
    private Date created;

    /** The email of the user who founded the organization, or {@code null} when that is not known or the organization is deleted. */
    private String founderEmail;

    /** The display name of the user who founded the organization, or {@code null} when that is not known or the organization is deleted. */
    private String founderName;

    /** The country its founder signed up from, or {@code null} when that is not known. */
    private String country;

    /** The region of {@link #country} its founder signed up from, or {@code null} when that is not known. */
    private String region;

    /** The type of device its founder signed up on, or {@code null} when that is not known. */
    private DeviceType deviceType;

    /** The UTM tags of the ad link that brought its founder to the website, or {@code null} when there were none. */
    private UtmTags utmTags;

    /** Meta's click and ad ids of the link that brought its founder to the website, or {@code null} when it had none. */
    private MetaAdClick metaAdClick;

    /** The number of the organization's applications. */
    private long applicationCount;

    /** The number of the organization's projects. */
    private long projectCount;

    /** The number of entity definitions the organization's projects model. */
    private long entityDefinitionCount;

    /** The number of users of the organization. */
    private long memberCount;

    /** The number of users of all the organization's applications. */
    private long applicationUserCount;

    /** The number of service calls the organization's users made in the 7 days before the rollup. */
    private long memberCallsLast7Days;

    /** The number of service calls the organization's users made in the 30 days before the rollup. */
    private long memberCallsLast30Days;

    /** The number of service calls the users of the organization's applications made in the 7 days before the rollup. */
    private long applicationUserCallsLast7Days;

    /** The number of service calls the users of the organization's applications made in the 30 days before the rollup. */
    private long applicationUserCallsLast30Days;

    /** The number of tool calls the organization's connected LLM assistants made in the 7 days before the rollup. */
    private long llmCallsLast7Days;

    /** The number of tool calls the organization's connected LLM assistants made in the 30 days before the rollup. */
    private long llmCallsLast30Days;

    /** The number of turns Kin took building the organization's applications in the 7 days before the rollup. */
    private long builderTurnsLast7Days;

    /** The number of turns Kin took building the organization's applications in the 30 days before the rollup. */
    private long builderTurnsLast30Days;

    /** The number of the {@link #builderTurnsLast7Days} a reviewer should look at, such as one that failed or was cut off. */
    private long flaggedBuilderTurnsLast7Days;

    /** The number of the {@link #builderTurnsLast30Days} a reviewer should look at, such as one that failed or was cut off. */
    private long flaggedBuilderTurnsLast30Days;

    /** The number of tokens the {@link #builderTurnsLast7Days} used. */
    private long builderTokensLast7Days;

    /** The number of tokens the {@link #builderTurnsLast30Days} used. */
    private long builderTokensLast30Days;

    /** What Kin's builds for the organization cost in the week of the rollup, in millionths of a dollar. */
    private long buildSpendThisWeekMicroDollars;

    /** When Kin took its first turn building an application of the organization, or {@code null} when it has not. */
    private Date firstBuiltWithKin;

    /** The number of the organization's users who built an application with Kin. */
    private long builderCount;

    /**
     * The number of the {@link #builderCount} who came back to build with Kin in a later session than their first,
     * eight hours or more after their last turn.
     */
    private long returningBuilderCount;

    /** The number of LLM assistants and other MCP hosts the organization's users connected. */
    private long llmConnectionCount;

    /** When the organization's users connected their first LLM assistant, or {@code null} when they have not. */
    private Date llmFirstConnected;

    /** When a user of the organization last signed in, or {@code null} when none has. */
    private Date lastSignedIn;

    /**
     * Whether, in the 7 days before the rollup, a member, an application user or a connected LLM assistant made a
     * call.
     */
    private boolean active;

    /**
     * When the organization's first application was created, or {@code null} when it has none. For an application
     * created before creation times were kept, when a rollup first counted it.
     */
    private Date firstApplicationCreated;

    /**
     * When the organization's first project was created, or {@code null} when it has none. For a project created
     * before creation times were kept, when a rollup first counted it.
     */
    private Date firstProjectCreated;
    /** When the first deploy of a commit other than a project's starter template started, or {@code null} when none has. */
    private Date firstDeployed;

    /** When the first user of one of the organization's applications was created, or {@code null} when there is none. */
    private Date firstApplicationUserCreated;

    /** When the rollup that wrote this ran. */
    private Date rolledUp;

    /** When the organization was deleted, or {@code null} while it exists. */
    private Date deleted;

    /**
     * The id the organization's delete keeps this activity under once it has moved it, set on the organization's own
     * record while the delete moves it, or {@code null}.
     */
    private String anonymizedAs;

}
