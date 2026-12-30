package org.kinotic.domain.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.mget.MultiGetOperation;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.FeatureFlag;
import org.kinotic.domain.api.model.FeatureFlagId;
import org.kinotic.domain.internal.api.repositories.AbstractOrganizationScopedRepository;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The {@link FeatureFlag}s of the system, the organizations, their applications and their applications' tenants, each
 * kept with the organization that owns it, the system's under {@code DomainUtil.SYSTEM_ID}.
 */
@Component
public class FeatureFlagRepository extends AbstractOrganizationScopedRepository<FeatureFlag> {

    private static final String APPLICATION_ID_FIELD = "applicationId";
    private static final String TENANT_ID_FIELD = "tenantId";

    public FeatureFlagRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_feature_flag", FeatureFlag.class, crudServiceTemplate);
    }

    /**
     * The flags that exist among those named by their owning organization and id, in no particular order, read so a
     * flag just saved is seen.
     *
     * @param flagIds each flag's owning organization and id
     */
    public Future<List<FeatureFlag>> findAllById(List<FeatureFlagId> flagIds) {
        List<MultiGetOperation> operations = flagIds.stream()
                                                    .map(flagId -> MultiGetOperation.of(op -> op.index(indexName)
                                                                                                .id(composeDocumentId(flagId.id(), flagId.organizationId()))
                                                                                                .routing(flagId.organizationId())))
                                                    .toList();
        return crudServiceTemplate.multiGet(operations, FeatureFlag.class, null, null);
    }

    /**
     * The flags of organization {@code orgId} that apply within a scope of it: the organization's own, and when
     * {@code applicationId} is given the application's, and when {@code tenantId} is given too the tenant's.
     *
     * @param applicationId the application of the scope, or {@code null} for the organization's own flags alone
     * @param tenantId      the tenant of the application, or {@code null} for no tenant's flags
     */
    public Future<Page<FeatureFlag>> findAllForScope(String orgId, String applicationId, String tenantId, Pageable pageable) {
        Validate.notBlank(orgId, "orgId cannot be blank");
        return findAll(pageable, b -> b.routing(orgId)
                                       .query(composeOrgFilter(orgId,
                                                               missingOrEqualTo(APPLICATION_ID_FIELD, applicationId),
                                                               missingOrEqualTo(TENANT_ID_FIELD, tenantId))));
    }

    /**
     * Deletes the flags of application {@code applicationId} and of each of its tenants, visible to search when the
     * future completes. Fails when one was left, such as one saved while the request ran; the others are deleted all
     * the same.
     */
    public Future<Void> deleteAllForApplication(String applicationId, String orgId) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(indexName, b -> b.routing(orgId)
                                                                     .query(composeOrgFilter(orgId, termFilter(APPLICATION_ID_FIELD, applicationId))));
    }

    /**
     * Deletes the flags of tenant {@code tenantId} of application {@code applicationId}, visible to search when the
     * future completes. Fails when one was left, such as one saved while the request ran; the others are deleted all
     * the same.
     */
    public Future<Void> deleteAllForTenant(String applicationId, String tenantId, String orgId) {
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        Validate.notBlank(tenantId, "tenantId cannot be blank");
        Validate.notBlank(orgId, "orgId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(indexName, b -> b.routing(orgId)
                                                                     .query(composeOrgFilter(orgId,
                                                                                             termFilter(APPLICATION_ID_FIELD, applicationId),
                                                                                             termFilter(TENANT_ID_FIELD, tenantId))));
    }

    // a flag without the field is broader than the scope and applies to it; with a null value only those apply
    private Query missingOrEqualTo(String field, String value) {
        Query ret;
        if (value == null) {
            ret = crudServiceTemplate.missingFilter(field);
        } else {
            ret = Query.of(q -> q.bool(b -> b.should(crudServiceTemplate.missingFilter(field))
                                             .should(termFilter(field, value))
                                             .minimumShouldMatch("1")));
        }
        return ret;
    }
}
