package org.kinotic.domain.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;

import java.util.Map;

/**
 * The {@link FeatureFlag}s of the system, the organizations, their applications and their applications' tenants, and
 * whether a feature is on for a scope: the most specific flag of the feature's name decides, the scope's tenant's,
 * else its application's, else its organization's, else the system's, and a feature no flag names is off.
 */
public interface FeatureFlagService {

    /**
     * Whether the feature {@code name} is on for {@code scope}. Checks no participant.
     *
     * @param scope the scope to decide for; with no organization, the system's flag alone decides
     * @param name  the flag's name
     */
    Future<Boolean> isEnabled(ParticipantScope scope, String name);

    /**
     * Whether each feature a flag names is on for {@code scope}, decided as {@link #isEnabled} decides, keyed by the
     * flag's name. Checks no participant.
     *
     * @param scope the scope to decide for; with no organization, the system's flags alone decide
     */
    Future<Map<String, Boolean>> findAllForScope(ParticipantScope scope);

    /**
     * The flags organization {@code organizationId} keeps, of every scope and on or off, a page at a time. Checks no
     * participant.
     */
    Future<Page<FeatureFlag>> findByOrganization(String organizationId, Pageable pageable);

    /**
     * Saves the flag of the scope and name it carries, replacing the scope's existing flag of that name; its id is
     * derived from the scope and the name, whatever it carried. The bound participant must be one of the flag's
     * organization, or a system participant for a flag of the system, and the application, and the tenant, it names
     * must be the organization's. A name starting with {@link FeatureFlag#RESERVED_NAME_PREFIX} is taken only by a
     * flag of the system, which names no application.
     *
     * @return the flag as saved
     */
    Future<FeatureFlag> save(FeatureFlag flag);

    /**
     * Deletes organization {@code organizationId}'s flag {@code id}, so the next broader scope's flag of its name
     * decides for its scope. Nothing happens for an id the organization has no flag by. The bound participant must be
     * one of the organization.
     */
    Future<Void> deleteById(String id, String organizationId);

    /**
     * Deletes the flags of organization {@code organizationId}'s application {@code applicationId} and of each of its
     * tenants. The bound participant must be one of the organization.
     */
    Future<Void> deleteAllForApplication(String organizationId, String applicationId);

    /**
     * Deletes the flags of tenant {@code tenantId} of organization {@code organizationId}'s application
     * {@code applicationId}. The bound participant must be one of the organization.
     */
    Future<Void> deleteAllForTenant(String organizationId, String applicationId, String tenantId);
}
