package org.kinotic.management.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.idl.api.annotations.AuthzCheck;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.idl.api.utils.AuthzConstants;

import java.util.Map;

/**
 * The caller's organization's {@link FeatureFlag}s: switches that turn a feature on or off for the organization, for
 * one of its applications, or for one tenant of an application, and whether a feature is on for one of those scopes.
 * The most specific flag of a feature's name decides: the tenant's, else the application's, else the organization's,
 * else the system's, and a feature no flag names is off. For a system participant the flags are the system's own,
 * which decide for every organization that sets none of its own. Every operation acts for the organization of the
 * authenticated participant and reaches no other organization's flags.
 */
@Publish
@McpTool
@AuthzResource(resourceType = AuthzConstants.ORGANIZATION_TYPE, resourceId = "{@organizationId}")
public interface OrganizationFeatureFlagService {

    /** The organization's flags, of every scope and on or off, a page at a time. */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_FEATURE_FLAGS)
    Future<Page<FeatureFlag>> findAll(Pageable pageable);

    /**
     * Whether the feature {@code name} is on for a scope of the organization.
     *
     * @param name          the flag's name
     * @param applicationId the application of the scope, or {@code null} for the organization itself
     * @param tenantId      the tenant of the application, or {@code null} for the application itself
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_FEATURE_FLAGS)
    Future<Boolean> isEnabled(String name, String applicationId, String tenantId);

    /**
     * Whether each feature a flag names is on for a scope of the organization, keyed by the flag's name.
     *
     * @param applicationId the application of the scope, or {@code null} for the organization itself
     * @param tenantId      the tenant of the application, or {@code null} for the application itself
     */
    @AuthzCheck(permission = AuthzConstants.CAN_READ_FEATURE_FLAGS)
    Future<Map<String, Boolean>> findAllEnabled(String applicationId, String tenantId);

    /**
     * Saves the flag of the scope and name it carries, replacing that scope's existing flag of the name: the
     * organization's own when {@code applicationId} is null, the application's when {@code tenantId} is null, else
     * the tenant's. Its {@code organizationId} is the caller's and its id is derived from the scope and the name,
     * whatever either carried. A name may hold at most {@value FeatureFlag#MAX_NAME_LENGTH} characters, and one
     * starting with {@value FeatureFlag#RESERVED_NAME_PREFIX} is taken only by a flag of the system.
     *
     * @return the flag as saved, with its id
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_FEATURE_FLAGS)
    Future<FeatureFlag> save(FeatureFlag flag);

    /**
     * Deletes the organization's flag {@code id}, so the next broader scope's flag of its name decides for its scope;
     * nothing happens for an id the organization has no flag by.
     */
    @AuthzCheck(permission = AuthzConstants.CAN_MANAGE_FEATURE_FLAGS)
    Future<Void> deleteById(String id);

}
