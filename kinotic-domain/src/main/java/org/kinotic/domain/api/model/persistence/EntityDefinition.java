

package org.kinotic.domain.api.model.persistence;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.kinotic.idl.api.schema.ObjectC3Type;
import org.kinotic.domain.api.model.ProjectScoped;
import org.kinotic.domain.api.model.persistence.idl.decorators.EntityType;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.utils.DomainUtil;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class EntityDefinition implements ProjectScoped<String> {

    /**
     * System-assigned id of the shape {@code <organizationId>.<applicationId>.<name>}, lowercased.
     */
    private String id = null; // do not ever set, system managed

    private String name = null;

    private String organizationId = null;

    /**
     * The id of the application that this {@link EntityDefinition} belongs to.
     * All application ids are unique throughout the entire organization.
     */
    private String applicationId = null;

    /**
     * The id of the project that this {@link EntityDefinition} belongs to.
     * All project ids are unique throughout the entire organization.
     */
    private String projectId = null;

    private String description = null;

    private MultiTenancyType multiTenancyType = null;

    private EntityType entityType = null;

    private ObjectC3Type schema = null;

    // TODO: move these to separate metadata class. Especially decoratedProperties since it has nothing to do with the API.
    private Date created = null; // do not ever set, system managed

    private Date updated = null; // do not ever set, system managed

    private boolean published = false; // do not ever set, system managed

    private Date publishedTimestamp = null; // do not ever set, system managed

    private String itemIndex = null; // do not ever set, system managed

    private List<DecoratedProperty> decoratedProperties = new ArrayList<>(); // do not ever set, system managed

    /**
     * The name of the top-level field that holds an item's id
     */
    private String idFieldName = null; // do not ever set, system managed

    /**
     * The name of the field that will be used for optimistic locking
     * or null if optimistic locking is not enabled
     */
    private String versionFieldName = null; // do not ever set, system managed

    /**
     * The name of the field that will be used to hold the tenant id for an entity.
     * If this is set then EntityDefinitions will provide "Admin" services to access Entities for multiple tenants.
     */
    private String tenantIdFieldName = null; // do not ever set, system managed

    /**
     * The name of the field that will be used to hold the time reference for an entity.
     */
    private String timeReferenceFieldName = null; // do not ever set, system managed

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (o == null || getClass() != o.getClass()) return false;

        EntityDefinition entityDefinition = (EntityDefinition) o;

        return new EqualsBuilder().append(id, entityDefinition.id).isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37).append(id).toHashCode();
    }

    /**
     * Creates the node-local view of this {@link EntityDefinition} for use by the storage layer.
     *
     * @return the {@link EntityDescriptor} for this
     */
    @JsonIgnore
    public EntityDescriptor toDescriptor(){
        return EntityDescriptor.builder()
                               .id(id)
                               .organizationId(organizationId)
                               .applicationId(applicationId)
                               .name(name)
                               .itemIndex(itemIndex)
                               .idFieldName(idFieldName)
                               .multiTenancyType(multiTenancyType)
                               .tenantIdFieldName(tenantIdFieldName)
                               .versionFieldName(versionFieldName)
                               .timeReferenceFieldName(timeReferenceFieldName)
                               .secretPaths(DomainUtil.findSecretPaths(schema))
                               .build();
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this)
                .append("id", id)
                .append("name", name)
                .append("applicationId", applicationId)
                .append("projectId", projectId)
                .append("description", description)
                .append("multiTenancyType", multiTenancyType)
                .toString();
    }
}
