package org.kinotic.domain.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentity;

import java.util.Date;

@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class Application implements OrganizationScoped<String> {

    /**
     * The slugified {@link #name}, minted at creation
     */
    private String id;

    private String organizationId;

    private String name;

    private String description;

    /**
     * Who creates and administers this application's tenants. Under {@link TenantManagement#SYSTEM}
     * every APPLICATION-scope {@link ParticipantIdentity} created for the application receives a tenant
     * of its own; it applies to users created while it is in force, and existing users are not
     * backfilled.
     */
    private TenantManagement tenantManagement = TenantManagement.TENANT_ADMINISTRATORS;

    /**
     * Name of the UI whose site this application's browser flows return to, such as its OAuth consent
     * page: one of the application's published UIs, or {@code null} while none is designated. A UI whose site is
     * minted while none is designated becomes the primary UI; the owner can designate another.
     */
    private String primaryUiId;

    /**
     * Where the {@link #primaryUiId primary UI}'s site is served, or {@code null} while none is designated. Set
     * by the platform when the primary UI is designated, and moved when the site is published under another sites
     * domain; a value a caller saves is replaced.
     */
    private String primaryUiUrl;

    /**
     * Whether the application offers its users the User Specific Experience. Turning it on takes a license that
     * turns {@link EnterpriseFeature#USER_SPECIFIC_EXPERIENCE} on.
     */
    private boolean useEnabled;

    /**
     * Whether the application is being deleted: set by the platform when its deletion starts, after which a request
     * to make something new for the application is refused and its login admits no one. A value a caller saves is
     * replaced.
     */
    private boolean deleting = false;

    /**
     * When the application was created, or {@code null} for one created before its creation time was kept. Set when
     * the application is created; a value a caller saves is replaced.
     */
    private Date created = null;

    private Date updated = null;

    public Application(String name, String description) {
        this.name = name;
        this.description = description;
    }

}
