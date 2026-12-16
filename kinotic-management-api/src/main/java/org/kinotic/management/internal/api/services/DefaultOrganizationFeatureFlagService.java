package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.management.api.services.OrganizationFeatureFlagService;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class DefaultOrganizationFeatureFlagService implements OrganizationFeatureFlagService {

    private final FeatureFlagService featureFlagService;
    private final SecurityContext securityContext;

    @Override
    public Future<Page<FeatureFlag>> findAll(Pageable pageable) {
        return featureFlagService.findByOrganization(requireOwnerId(), pageable);
    }

    @Override
    public Future<Boolean> isEnabled(String name, String applicationId, String tenantId) {
        return featureFlagService.isEnabled(scopeOf(applicationId, tenantId), name);
    }

    @Override
    public Future<Map<String, Boolean>> findAllEnabled(String applicationId, String tenantId) {
        return featureFlagService.findAllForScope(scopeOf(applicationId, tenantId));
    }

    @Override
    public Future<FeatureFlag> save(FeatureFlag flag) {
        Validate.notNull(flag, "flag is required");
        flag.setOrganizationId(requireOwnerId());
        return featureFlagService.save(flag);
    }

    @Override
    public Future<Void> deleteById(String id) {
        return featureFlagService.deleteById(id, requireOwnerId());
    }

    // the system's flags are kept under its own id, which no organization's scope carries
    private ParticipantScope scopeOf(String applicationId, String tenantId) {
        Validate.isTrue(applicationId != null || tenantId == null, "A tenant's scope names its application");
        String ownerId = requireOwnerId();
        ParticipantScope ret;
        if (DomainUtil.SYSTEM_ID.equals(ownerId)) {
            Validate.isTrue(applicationId == null, "The system has no applications");
            ret = new ParticipantScope(null, null, null);
        } else {
            ret = new ParticipantScope(ownerId, applicationId, tenantId);
        }
        return ret;
    }

    private String requireOwnerId() {
        return DomainUtil.signInOwnerIdOf(securityContext.requireParticipant(Participant.class));
    }
}
