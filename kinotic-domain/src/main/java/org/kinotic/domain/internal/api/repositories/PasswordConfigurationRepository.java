package org.kinotic.domain.internal.api.repositories;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.security.PasswordConfiguration;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

@Component
public class PasswordConfigurationRepository extends AbstractOrganizationScopedRepository<PasswordConfiguration> {

    public PasswordConfigurationRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_password_configuration", PasswordConfiguration.class, crudServiceTemplate);
    }

    /**
     * Deletes the configuration of application {@code applicationId}'s login and of each of its tenants' logins,
     * visible to search when the future completes. Fails when one was left, such as one saved while the request
     * ran; the others are deleted all the same.
     */
    public Future<Void> deleteAllForApplication(String applicationId, String orgId) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(indexName, b -> b.routing(orgId)
                                                                     .query(composeOrgFilter(orgId, termFilter("applicationId", applicationId))));
    }
}
