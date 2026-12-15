package org.kinotic.app.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.annotations.Version;
import org.kinotic.core.api.annotations.Zone;
import org.kinotic.domain.api.utils.DomainUtil;

import java.util.Map;

/**
 * Whether the features of an application are on: the most specific feature flag of a feature's name decides, the
 * tenant's, else the application's, else its organization's, else the system's, and a feature no flag names is off.
 * A signed-in user of the application reads the flags that decide for its own tenant; a runtime of the organization's
 * applications, such as a microservice, names the application and the tenant it decides for, such as the tenant of the
 * user whose request it serves. The organization's members set the flags; these callers only read them.
 */
@Publish
@Version("1.0.0")
@Zone(DomainUtil.APP_API_ZONE)
public interface ApplicationFeatureFlagService {

    /**
     * Whether the feature {@code name} is on for the calling user.
     *
     * @param name the flag's name
     */
    Future<Boolean> isEnabled(String name);

    /** Whether each feature a flag names is on for the calling user, keyed by the flag's name. */
    Future<Map<String, Boolean>> findAllEnabled();

    /**
     * Whether the feature {@code name} is on for a tenant of one of the calling runtime's organization's applications.
     *
     * @param name          the flag's name
     * @param applicationId the application, one of the caller's organization's
     * @param tenantId      the tenant of the application, or {@code null} for the application itself
     */
    Future<Boolean> isEnabledFor(String name, String applicationId, String tenantId);

    /**
     * Whether each feature a flag names is on for a tenant of one of the calling runtime's organization's
     * applications, keyed by the flag's name.
     *
     * @param applicationId the application, one of the caller's organization's
     * @param tenantId      the tenant of the application, or {@code null} for the application itself
     */
    Future<Map<String, Boolean>> findAllEnabledFor(String applicationId, String tenantId);

}
