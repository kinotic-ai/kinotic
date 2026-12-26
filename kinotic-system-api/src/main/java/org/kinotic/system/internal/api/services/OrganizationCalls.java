package org.kinotic.system.internal.api.services;

/**
 * The calls made in one organization over a window of time, by who made them.
 *
 * @param member          the service calls of the organization's users
 * @param applicationUser the service calls of the users of the organization's applications
 * @param llm             the tool calls of the organization's connected LLM assistants
 */
record OrganizationCalls(long member, long applicationUser, long llm) {

    static final OrganizationCalls NONE = new OrganizationCalls(0, 0, 0);

    OrganizationCalls plus(OrganizationCalls other) {
        return new OrganizationCalls(member + other.member,
                                     applicationUser + other.applicationUser,
                                     llm + other.llm);
    }
}
