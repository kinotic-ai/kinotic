package org.kinotic.domain.internal.api.model;

import java.util.Map;
import java.util.Set;

/**
 * What the authorizer keeps of a type an application's own services declare.
 *
 * @param rolesHolding the roles holding each of the type's permissions by declaration, by the permission's model name
 * @param ofTenant     whether each resource of the type belongs to a tenant, as one declared inside {@code tenant}
 *                     does; false for a type whose resources belong to the application as a whole
 */
public record ServiceType(Map<String, Set<String>> rolesHolding, boolean ofTenant) {
}
