package org.kinotic.persistence.internal.utils;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.exceptions.AuthorizationException;
import org.kinotic.domain.api.model.persistence.EntityDescriptor;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.persistence.api.model.EntityContext;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class PersistenceUtil {

    /**
     * Validates the application and the tenants an {@link EntityContext} acts on against an {@link EntityDescriptor}.
     * An application's participant reaches only the entities of its own application; an organization's reaches every
     * entity of the organization. The tenant selection must already be applied to the context. An application's
     * participant without a tenant, such as its machine, neither reads nor writes a {@link MultiTenancyType#SHARED}
     * entity; an organization's must select the tenants of one. Which tenants a participant may select
     * is decided by the gateway's check of the function called, before the operation reaches here. Selecting tenants
     * requires an entity with multi-tenant selection enabled, except that an organization's participant may select
     * every tenant ({@link EntityContext#ALL_TENANTS}) of any entity.
     *
     * @param entityDescriptor the entity the operation acts on
     * @param context          the context of the operation
     * @return a {@link Future} that succeeds when the context is valid, and fails with an
     *         {@link AuthorizationException} when the participant reaches another application's entity, or a
     *         {@link MultiTenancyType#SHARED} entity as an application's participant without a tenant, or an
     *         {@link IllegalArgumentException} when the entity does not accept the context
     */
    public static Future<Void> validateEntityContext(EntityDescriptor entityDescriptor, EntityContext context){
        // every entity of the organization is addressable by id, so the application boundary is enforced here
        if (context.getParticipant() instanceof ApplicationParticipant application
                && !application.getApplicationId().equals(entityDescriptor.applicationId())) {
            return Future.failedFuture(new AuthorizationException("Entity " + entityDescriptor.name()
                                                                  + " does not belong to application " + application.getApplicationId()));
        }
        // a save selects the tenants its data names, which would let an application's machine write into any tenant
        if (context.getParticipant() instanceof ApplicationParticipant
                && context.getTenantId() == null
                && entityDescriptor.multiTenancyType() == MultiTenancyType.SHARED) {
            return Future.failedFuture(new AuthorizationException(("%s is a SHARED entity, which a machine of the application may neither read nor write, "
                    + "since it belongs to no tenant. Call a deployed microservice that does, or connect as a user of the tenant").formatted(entityDescriptor.name())));
        }
        Future<Void> ret;
        // Kinotic allows any published service to be called, so the admin service can reach an
        // EntityDefinition that never enabled multi-tenant selection; the selection is refused here.
        // An organization's participant owns every tenant's data, and selecting all of them applies no
        // tenant filter, so it needs no tenant id field of the entity's own
        boolean organizationSelectsAllTenants = context.selectsAllTenants()
                && context.getParticipant() instanceof OrganizationParticipant;
        if(context.hasTenantSelection()
                && !entityDescriptor.isMultiTenantSelectionEnabled()
                && !organizationSelectsAllTenants){
            ret = Future.failedFuture(
                    new IllegalArgumentException("Multi-tenant access for this EntityDefinition %s is not enabled".formatted(
                            entityDescriptor.name()))
            );
        }else if(entityDescriptor.multiTenancyType() != MultiTenancyType.SHARED
                || context.getTenantId() != null
                || context.hasTenantSelection()){
            ret = Future.succeededFuture();
        }else{
            ret = Future.failedFuture(new IllegalArgumentException("Participant with a TenantId is required when MultiTenancyType is SHARED"));
        }
        return ret;
    }

    /**
     * Function will convert a List to a Map using the provided mapping function.
     * @param list to convert
     * @param mappingFunction to use derive the key from the value
     * @return a map of the list
     * @param <K> the type of the key
     * @param <T> the type of the list
     * @throws IllegalArgumentException if multiple values map to the same key
     */
    public static <K, T> Map<K, T> listToMap(List<T> list, Function<T, K> mappingFunction){
        Validate.notNull(list, "list cannot be null");
        Map<K, T> ret = new LinkedHashMap<>(list.size());
        for(T value : list){
            K key = mappingFunction.apply(value);
            if(ret.containsKey(key)){
                T existing = ret.get(key);
                throw new IllegalArgumentException("Multiple values that map to the same key: " + key
                                                           + "\n existing: " + existing.getClass().getName() + " new: " + value.getClass().getName());
            }
            ret.put(key, value);
        }
        return ret;
    }

}
