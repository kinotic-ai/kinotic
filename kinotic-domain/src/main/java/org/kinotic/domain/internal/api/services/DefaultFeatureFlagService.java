package org.kinotic.domain.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.FeatureFlagId;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.FeatureFlagRepository;
import org.kinotic.domain.api.repositories.TenantRepository;
import org.kinotic.domain.api.services.FeatureFlagService;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class DefaultFeatureFlagService implements FeatureFlagService {

    private static final int PAGE_SIZE = 500;

    // the flag of the narrowest scope ranks highest: a tenant's, an application's, an organization's, the system's
    private static final Comparator<FeatureFlag> BY_SPECIFICITY = Comparator.comparingInt(DefaultFeatureFlagService::specificity);

    private final FeatureFlagRepository featureFlagRepository;
    private final ApplicationRepository applicationRepository;
    private final TenantRepository tenantRepository;
    private final SecurityContext securityContext;

    @Override
    public Future<Boolean> isEnabled(ParticipantScope scope, String name) {
        Validate.notNull(scope, "scope cannot be null");
        Validate.notBlank(name, "name cannot be blank");
        return featureFlagRepository.findAllById(idsFor(scope, name))
                                    .map(found -> found.stream()
                                                       .max(BY_SPECIFICITY)
                                                       .map(FeatureFlag::isEnabled)
                                                       .orElse(false));
    }

    @Override
    public Future<Map<String, Boolean>> findAllForScope(ParticipantScope scope) {
        Validate.notNull(scope, "scope cannot be null");
        Future<List<FeatureFlag>> systemFlags = readAll(DomainUtil.SYSTEM_ID, null, null);
        Future<List<FeatureFlag>> scopeFlags = scope.organizationId() != null
                ? readAll(scope.organizationId(), scope.applicationId(), scope.tenantId())
                : Future.succeededFuture(List.of());
        return Future.all(systemFlags, scopeFlags)
                     .map(v -> {
                         Map<String, FeatureFlag> deciding = new HashMap<>();
                         List<FeatureFlag> all = new ArrayList<>(systemFlags.result());
                         all.addAll(scopeFlags.result());
                         for (FeatureFlag flag : all) {
                             deciding.merge(flag.getName(), flag, (a, b) -> BY_SPECIFICITY.compare(a, b) >= 0 ? a : b);
                         }
                         Map<String, Boolean> ret = new HashMap<>();
                         deciding.forEach((name, flag) -> ret.put(name, flag.isEnabled()));
                         return ret;
                     });
    }

    @Override
    public Future<Page<FeatureFlag>> findByOrganization(String organizationId, Pageable pageable) {
        return featureFlagRepository.findAll(organizationId, pageable);
    }

    @Override
    public Future<FeatureFlag> save(FeatureFlag flag) {
        Validate.notNull(flag, "flag cannot be null");
        String organizationId = flag.getOrganizationId();
        requireOwner(organizationId);
        String name = flag.getName();
        Validate.notBlank(name, "name cannot be blank");
        // the name is part of the document id, which Elasticsearch caps at 512 bytes, so it is held to ASCII
        Validate.isTrue(FeatureFlag.NAME_PATTERN.matcher(name).matches(),
                        "Feature flag name '%s' must be at most %d ASCII letters, digits, '.', '_' or '-'",
                        name, FeatureFlag.MAX_NAME_LENGTH);
        boolean systemFlag = DomainUtil.SYSTEM_ID.equals(organizationId);
        Validate.isTrue(!systemFlag || flag.getApplicationId() == null, "A flag of the system names no application");
        Validate.isTrue(systemFlag || !name.startsWith(FeatureFlag.RESERVED_NAME_PREFIX),
                        "Feature flag names starting with '%s' are Kinotic's own, which only the system sets",
                        FeatureFlag.RESERVED_NAME_PREFIX);
        flag.setId(FeatureFlag.idOf(organizationId, flag.getApplicationId(), flag.getTenantId(), name));
        return requireScope(flag)
                .compose(v -> featureFlagRepository.findById(flag.getId(), organizationId))
                .compose(existing -> {
                    Date now = new Date();
                    flag.setCreated(existing != null ? existing.getCreated() : now)
                        .setUpdated(now);
                    return featureFlagRepository.saveSync(flag, organizationId);
                });
    }

    @Override
    public Future<Void> deleteById(String id, String organizationId) {
        Validate.notBlank(id, "id cannot be blank");
        requireOwner(organizationId);
        return featureFlagRepository.deleteByIdSync(id, organizationId);
    }

    @Override
    public Future<Void> deleteAllForApplication(String organizationId, String applicationId) {
        requireOwner(organizationId);
        return featureFlagRepository.deleteAllForApplication(applicationId, organizationId);
    }

    @Override
    public Future<Void> deleteAllForTenant(String organizationId, String applicationId, String tenantId) {
        requireOwner(organizationId);
        return featureFlagRepository.deleteAllForTenant(applicationId, tenantId, organizationId);
    }

    // the ids of the flag of each scope that decides for scope, from the narrowest to the system's
    private static List<FeatureFlagId> idsFor(ParticipantScope scope, String name) {
        List<FeatureFlagId> ret = new ArrayList<>();
        String organizationId = scope.organizationId();
        String applicationId = scope.applicationId();
        if (organizationId != null) {
            if (applicationId != null) {
                if (scope.tenantId() != null) {
                    ret.add(new FeatureFlagId(organizationId, FeatureFlag.idOf(organizationId, applicationId, scope.tenantId(), name)));
                }
                ret.add(new FeatureFlagId(organizationId, FeatureFlag.idOf(organizationId, applicationId, null, name)));
            }
            ret.add(new FeatureFlagId(organizationId, FeatureFlag.idOf(organizationId, null, null, name)));
        }
        ret.add(new FeatureFlagId(DomainUtil.SYSTEM_ID, FeatureFlag.idOf(DomainUtil.SYSTEM_ID, null, null, name)));
        return ret;
    }

    private Future<List<FeatureFlag>> readAll(String organizationId, String applicationId, String tenantId) {
        return CursorPaging.readAll(pageable -> featureFlagRepository.findAllForScope(organizationId, applicationId, tenantId, pageable),
                                    PAGE_SIZE, Sort.by("id"));
    }

    private static int specificity(FeatureFlag flag) {
        int ret;
        if (flag.getTenantId() != null) {
            ret = 3;
        } else if (flag.getApplicationId() != null) {
            ret = 2;
        } else if (!DomainUtil.SYSTEM_ID.equals(flag.getOrganizationId())) {
            ret = 1;
        } else {
            ret = 0;
        }
        return ret;
    }

    private void requireOwner(String organizationId) {
        Validate.notBlank(organizationId, "Organization id must be set on FeatureFlag");
        String callerOrganizationId = DomainUtil.signInOwnerIdOf(securityContext.requireParticipant(Participant.class));
        if (!callerOrganizationId.equals(organizationId)) {
            throw new AuthorizationException("Cannot write the FeatureFlags of '" + organizationId
                                             + "' while authenticated as '" + callerOrganizationId + "'");
        }
    }

    // the application, and the tenant, a flag is for must be the organization's, and an application being deleted
    // takes no new flags
    private Future<Void> requireScope(FeatureFlag flag) {
        String organizationId = flag.getOrganizationId();
        String applicationId = flag.getApplicationId();
        String tenantId = flag.getTenantId();
        Future<Void> ret;
        if (applicationId == null) {
            ret = Future.succeededFuture();
        } else {
            Future<Void> application = applicationRepository.requireById(applicationId, organizationId).mapEmpty();
            ret = tenantId == null
                    ? application
                    : application.compose(v -> tenantRepository.findById(applicationId, tenantId, organizationId))
                                 .map(tenant -> {
                                     Validate.isTrue(tenant != null, "Application %s of organization %s has no tenant %s",
                                                     applicationId, organizationId, tenantId);
                                     return null;
                                 });
        }
        return ret;
    }
}
