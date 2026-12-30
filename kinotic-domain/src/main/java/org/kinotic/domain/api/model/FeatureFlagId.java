package org.kinotic.domain.api.model;

/**
 * Names one stored {@link FeatureFlag}: the organization that owns it and its id within that organization.
 *
 * @param organizationId the owning organization, {@code DomainUtil.SYSTEM_ID} for a flag of the whole system
 * @param id             the flag's id, as {@link FeatureFlag#idOf} derives it
 */
public record FeatureFlagId(String organizationId, String id) {
}
