package org.kinotic.app.api.services;

import io.vertx.core.Future;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.annotations.Version;
import org.kinotic.core.api.annotations.Zone;
import org.kinotic.domain.api.utils.DomainUtil;

import java.util.Map;

/**
 * Where an application's microservices read the configurations their organization holds for the application,
 * secrets included. Only a runtime of the application a configuration is for is given it.
 */
@Publish
@Version("1.0.0")
@Zone(DomainUtil.APP_API_ZONE)
public interface ApplicationConfigurationService {

    /**
     * The values held for a configuration of the caller's application, each secret with its value.
     *
     * @param configurationDefinitionId the id of the configuration's definition,
     *                                  {@code <organizationId>.<applicationId>.<name>} lowercased
     * @return the value of each field that has one, or {@code null} when none have been saved
     */
    Future<Map<String, Object>> findConfiguration(String configurationDefinitionId);
}
