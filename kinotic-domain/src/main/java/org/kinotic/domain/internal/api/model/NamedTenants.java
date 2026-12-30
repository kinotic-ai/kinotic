package org.kinotic.domain.internal.api.model;

import java.util.Set;

/**
 * Every tenant a request carries, wherever in its arguments a {@code tenantId} is.
 *
 * @param ids        the different tenants named
 * @param empty      whether a {@code tenantId} is there with no value
 * @param unreadable whether a {@code tenantId} holds something other than one id, such as a list
 */
public record NamedTenants(Set<String> ids, boolean empty, boolean unreadable) {

    /** What a request carrying no {@code tenantId} names. */
    public static final NamedTenants NONE = new NamedTenants(Set.of(), false, false);
}
