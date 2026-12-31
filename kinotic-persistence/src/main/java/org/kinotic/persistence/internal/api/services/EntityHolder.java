package org.kinotic.persistence.internal.api.services;

import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.utils.DomainUtil;

import java.util.Map;
import java.util.Set;

/**
 * {@link EntityHolder} holds the data and the id for an entity
 *
 * @param secrets              the value of each secret the entity was given, by the reference its data carries for it
 * @param keptSecretReferences the references to secrets already held that the entity was given in their place
 * Created by Navíd Mitchell 🤪 on 5/11/23.
 */
public record EntityHolder<T>(T entity,
                              String id,
                              MultiTenancyType multiTenancyType,
                              String tenantId,
                              String version,
                              Map<String, String> secrets,
                              Set<String> keptSecretReferences) {

    public EntityHolder {
        Validate.notNull(entity, "entity cannot be null");
        Validate.notBlank(id, "id cannot be null or blank");
        Validate.notNull(multiTenancyType, "multiTenancyType cannot be null");
        if(multiTenancyType == MultiTenancyType.SHARED) {
           Validate.notBlank(tenantId, "tenantId cannot be null or blank for shared multi tenancy");
        }
    }

    public String getDocumentId() {
        return DomainUtil.createEntityDocumentId(multiTenancyType, tenantId, id);
    }

    public boolean isElasticVersionPresent(){
        // For the initial save we require a null or empty string
        return version != null && !version.isEmpty();
    }

    public ElasticVersion getElasticVersionIfPresent() {
        if (!isElasticVersionPresent()) {
            return null;
        }
        String[] parts = version.split(":");
        if(parts.length != 2){
            throw new IllegalArgumentException("Invalid version format: " + version);
        }
        return new ElasticVersion(Long.parseLong(parts[0]), Long.parseLong(parts[1]));
    }

}
