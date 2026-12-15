package org.kinotic.app.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.app.api.services.ApplicationFeatureFlagService;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class DefaultApplicationFeatureFlagService implements ApplicationFeatureFlagService {

    private final FeatureFlagService featureFlagService;
    private final SecurityContext securityContext;

    @Override
    public Future<Boolean> isEnabled(String name) {
        return featureFlagService.isEnabled(securityContext.requireParticipant(ApplicationParticipant.class).getScope(), name);
    }

    @Override
    public Future<Map<String, Boolean>> findAllEnabled() {
        return featureFlagService.findAllForScope(securityContext.requireParticipant(ApplicationParticipant.class).getScope());
    }
}
