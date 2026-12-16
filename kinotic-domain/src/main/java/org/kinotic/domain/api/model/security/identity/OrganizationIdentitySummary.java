package org.kinotic.domain.api.model.security.identity;

import java.util.Date;

/**
 * How many identities an organization holds and when its users last used Kinotic.
 *
 * @param memberCount              the number of users of the organization
 * @param applicationUserCount     the number of users of all the organization's applications
 * @param mcpClientCount           the number of MCP hosts, such as LLM assistants, the organization's users authorized
 * @param firstMcpClientAuthorized when the first of those MCP hosts was authorized, or {@code null} when there is none
 * @param lastSignedIn             when a user of the organization last signed in, or {@code null} when none has
 */
public record OrganizationIdentitySummary(long memberCount,
                                          long applicationUserCount,
                                          long mcpClientCount,
                                          Date firstMcpClientAuthorized,
                                          Date lastSignedIn) {
}
