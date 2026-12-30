package org.kinotic.system.api.model;

/**
 * A step an organization reaches after it signs up, told from the organization's {@link OrganizationActivity}.
 */
public enum ActivityFunnelStepType {

    /** The organization has at least one application. */
    WITH_APPLICATION,

    /** The organization has at least one project, which holds the code of an application in its repository. */
    WITH_PROJECT,

    /** Kin took a turn building one of the organization's applications. */
    BUILT_WITH_KIN,

    /** One of the organization's users came back to build with Kin in a later session than their first. */
    RETURNED_TO_BUILD,

    /** The organization's users connected an LLM assistant. */
    LLM_CONNECTED,

    /** The organization was {@link OrganizationActivity#isActive() active} in the last 7 days. */
    ACTIVE_LAST_7_DAYS

}
