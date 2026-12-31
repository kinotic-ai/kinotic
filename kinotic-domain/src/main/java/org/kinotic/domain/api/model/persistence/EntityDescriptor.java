package org.kinotic.domain.api.model.persistence;

import lombok.Builder;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;

import java.util.List;

/**
 * Describes a published entity to the storage layer.
 * This is the node-local view of an entity, holding what is needed to read and write it; the declarative,
 * serializable contract view is {@link EntityDefinition}.
 *
 * @param id the id of the {@link EntityDefinition} this describes
 * @param organizationId the organization the entity belongs to
 * @param applicationId the application the entity belongs to
 * @param name the name of the entity
 * @param itemIndex the Elasticsearch index that items of this entity are stored in
 * @param idFieldName the top-level field holding an item's id
 * @param multiTenancyType how items of this entity are separated between tenants
 * @param tenantIdFieldName the field holding the tenant id, or null if the entity is not tenant selectable
 * @param versionFieldName the field holding the version, or null if optimistic locking is not enabled
 * @param timeReferenceFieldName the field holding the time reference, or null if the entity is not a stream
 * @param secretPaths the json path of each field holding a secret, empty if the entity holds none
 *
 * Created by Navíd Mitchell 🤪 on 8/23/26.
 */
@Builder
public record EntityDescriptor(String id,
                               String organizationId,
                               String applicationId,
                               String name,
                               String itemIndex,
                               String idFieldName,
                               MultiTenancyType multiTenancyType,
                               String tenantIdFieldName,
                               String versionFieldName,
                               String timeReferenceFieldName,
                               List<String> secretPaths) {

    public EntityDescriptor {
        secretPaths = secretPaths != null ? List.copyOf(secretPaths) : List.of();
    }

    public boolean isOptimisticLockingEnabled(){
        return versionFieldName != null;
    }

    public boolean isMultiTenantSelectionEnabled(){
        return tenantIdFieldName != null;
    }

    /**
     * The field holding an item's tenant on a {@link MultiTenancyType#SHARED} entity: the entity's own tenant id
     * field, or else the platform's.
     *
     * @param defaultTenantIdFieldName the platform's tenant id field, which an entity without a tenant id field of its
     *                                 own stores its tenants in
     * @return the field name
     */
    public String tenantFieldName(String defaultTenantIdFieldName){
        return tenantIdFieldName != null ? tenantIdFieldName : defaultTenantIdFieldName;
    }

    public boolean isHoldingSecrets(){
        return !secretPaths.isEmpty();
    }

    public boolean isStream(){
        return timeReferenceFieldName != null;
    }

}
