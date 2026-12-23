package org.kinotic.app.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.app.api.services.ApplicationFeatureFlagService;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class DefaultApplicationFeatureFlagService implements ApplicationFeatureFlagService {

    private final FeatureFlagService featureFlagService;
    private final ApplicationRepository applicationRepository;
    private final SecurityContext securityContext;

    @Override
    public Future<Boolean> isEnabled(String name) {
        return featureFlagService.isEnabled(securityContext.requireParticipant(ApplicationParticipant.class).getScope(), name);
    }

    @Override
    public Future<Map<String, Boolean>> findAllEnabled() {
        return featureFlagService.findAllForScope(securityContext.requireParticipant(ApplicationParticipant.class).getScope());
    }

    @Override
    public Future<Boolean> isEnabledFor(String name, String applicationId, String tenantId) {
        return microserviceScope(applicationId, tenantId).compose(scope -> featureFlagService.isEnabled(scope, name));
    }

    @Override
    public Future<Map<String, Boolean>> findAllEnabledFor(String applicationId, String tenantId) {
        return microserviceScope(applicationId, tenantId).compose(featureFlagService::findAllForScope);
    }

    // a microservice signs in as a participant of its organization, so the application it names must be one of that organization's
    private Future<ParticipantScope> microserviceScope(String applicationId, String tenantId) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        String organizationId = securityContext.requireParticipant(OrganizationParticipant.class).getOrganizationId();
        return applicationRepository.findById(applicationId, organizationId)
                                    .map(application -> {
                                        Validate.isTrue(application != null, "Application not found: %s", applicationId);
                                        return new ParticipantScope(organizationId, applicationId, tenantId);
                                    });
    }
}
