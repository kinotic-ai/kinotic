package org.kinotic.domain.api.model.security;

import org.kinotic.authz.api.services.AuthzStoreService;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.idl.api.utils.AuthzConstants;

/**
 * Who a {@link Role} or a {@link Group} belongs to: an organization, or one of its applications.
 *
 * @param organizationId the organization
 * @param applicationId  the application, or null for what belongs to the organization itself
 */
public record AccessOwner(String organizationId, String applicationId) {

    /**
     * The organization as the owner of its own roles and groups.
     */
    public static AccessOwner organization(String organizationId) {
        return new AccessOwner(organizationId, null);
    }

    /**
     * The application as the owner of its own roles and groups.
     */
    public static AccessOwner application(Application application) {
        return new AccessOwner(application.getOrganizationId(), application.getId());
    }

    /**
     * The store the owner's roles are granted in and its groups hold their members in, named as its record is: the
     * system's for an organization, and an application's own.
     */
    public String store() {
        return applicationId == null ? AuthzStoreService.SYSTEM : AuthzGraphUtil.authzApplicationId(organizationId, applicationId);
    }

    /**
     * The type of the owner, the root of the tier its roles are granted in: {@code organization} or
     * {@code application}.
     */
    public String type() {
        return applicationId == null ? AuthzConstants.ORGANIZATION_TYPE : AuthzConstants.APPLICATION_TYPE;
    }
}
