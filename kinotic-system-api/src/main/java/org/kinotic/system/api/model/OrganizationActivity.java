package org.kinotic.system.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;
import org.kinotic.domain.api.model.DeviceType;

import java.util.Date;

/**
 * How far one organization has come with Kinotic and how active it is, as of the last daily rollup.
 * Keyed by the organization's id.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class OrganizationActivity implements Identifiable<String> {

    /** The organization's id. */
    private String id;

    /** The organization's name when the rollup ran. */
    private String organizationName;

    /** When the organization was created. */
    private Date created;

    /** The email of the user who founded the organization, or {@code null} when that is not known. */
    private String founderEmail;

    /** The display name of the user who founded the organization, or {@code null} when that is not known. */
    private String founderName;

    /** The country its founder signed up from, or {@code null} when that is not known. */
    private String country;

    /** The region of {@link #country} its founder signed up from, or {@code null} when that is not known. */
    private String region;

    /** The type of device its founder signed up on, or {@code null} when that is not known. */
    private DeviceType deviceType;

    /** The number of the organization's applications. */
    private long applicationCount;

    /** The number of the organization's projects. */
    private long projectCount;

    /** The number of entity definitions the organization's projects model. */
    private long entityDefinitionCount;

    /** The number of users of the organization. */
    private long memberCount;

    /** The number of users of the organization who signed in in the 7 days before the rollup. */
    private long activeMembersLast7Days;

    /** The number of users of all the organization's applications. */
    private long applicationUserCount;

    /** The number of users of the organization's applications who signed in in the 7 days before the rollup. */
    private long activeApplicationUsersLast7Days;

    /** The number of users of the organization's applications who signed in in the 30 days before the rollup. */
    private long activeApplicationUsersLast30Days;

    /** The number of assistant conversations in the organization's applications updated in the 7 days before the rollup. */
    private long conversationsLast7Days;

    /** The number of assistant conversations in the organization's applications updated in the 30 days before the rollup. */
    private long conversationsLast30Days;

    /** The number of LLM assistants and other MCP hosts the organization's users connected. */
    private long llmConnectionCount;

    /** When the organization's users connected their first LLM assistant, or {@code null} when they have not. */
    private Date llmFirstConnected;

    /** When a user of the organization last signed in, or {@code null} when none has. */
    private Date lastSignedIn;

    /** The number of the organization's project deploys started in the 7 days before the rollup. */
    private long deploysLast7Days;

    /** The number of the organization's project deploys started in the 30 days before the rollup. */
    private long deploysLast30Days;

    /**
     * Whether, in the 7 days before the rollup, a member or an application user signed in, an assistant
     * conversation was updated or a project deploy started.
     */
    private boolean active;

    /** When the rollups first counted an application of the organization, or {@code null} when none has. */
    private Date firstApplicationCreated;

    /** When the organization's first project deploy started, or {@code null} when none has. */
    private Date firstDeployed;

    /** When the first user of one of the organization's applications was created, or {@code null} when there is none. */
    private Date firstApplicationUserCreated;

    /** When the rollup that wrote this ran. */
    private Date rolledUp;

}
