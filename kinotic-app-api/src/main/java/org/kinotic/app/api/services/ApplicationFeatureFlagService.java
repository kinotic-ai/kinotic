package org.kinotic.app.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.annotations.Version;
import org.kinotic.core.api.annotations.Zone;
import org.kinotic.domain.api.utils.DomainUtil;

import java.util.Map;

/**
 * Whether the features of an application are on for its signed-in user: the most specific feature flag of a feature's
 * name decides, the user's tenant's, else the application's, else its organization's, else the system's, and a feature
 * no flag names is off. The organization's administrators set the flags; an application's users only read them.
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

}
