package org.kinotic.management.internal.api.services;

import co.elastic.clients.elasticsearch._types.mapping.ObjectProperty;
import co.elastic.clients.elasticsearch._types.mapping.Property;
import io.opentelemetry.instrumentation.annotations.WithSpan;
import lombok.RequiredArgsConstructor;
import org.kinotic.idl.api.converter.IdlConverter;
import org.kinotic.idl.api.converter.IdlConverterFactory;
import org.kinotic.domain.api.config.DomainPersistenceProperties;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.EntityType;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.management.internal.converters.elastic.ElasticConversionState;
import org.kinotic.management.internal.converters.elastic.ElasticConverterStrategy;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Created by Navíd Mitchell 🤪on 5/11/23.
 */
@Component
@RequiredArgsConstructor
public class DefaultEntityDefinitionConversionService implements EntityDefinitionConversionService {

    private final IdlConverterFactory idlConverterFactory;
    private final DomainPersistenceProperties domainPersistenceProperties;

    @WithSpan
    @Override
    public ElasticConversionResult convertToElasticMapping(EntityDefinition entityDefinition) {
        ObjectProperty objectProperty;

        IdlConverter<Property, ElasticConversionState> converter = idlConverterFactory
                .createConverter(new ElasticConverterStrategy(domainPersistenceProperties));

        ElasticConversionState state = converter.getConversionContext().state();

        Property esProperty = converter.convert(entityDefinition.getSchema());

        if(esProperty.isObject()){
            objectProperty = esProperty.object();
        }else{
            throw new IllegalStateException("Entity must be an object");
        }

        if(state.getIdFieldName() == null){
            throw new IllegalArgumentException("An Id field must be defined for the Entity");
        }

        List<String> secretPaths = DomainUtil.findSecretPaths(entityDefinition.getSchema());
        // the system writes this field of a SHARED entity itself, and filters by what is stored in it
        if(state.getEntityDecorator().getMultiTenancyType() == MultiTenancyType.SHARED
                && secretPaths.contains(domainPersistenceProperties.getTenantIdFieldName())) {
            throw new IllegalArgumentException("The tenant field cannot be a Secret, at: " + domainPersistenceProperties.getTenantIdFieldName());
        }

        if(state.getEntityDecorator().getEntityType() == EntityType.STREAM) {
            if(!secretPaths.isEmpty()) {
                throw new IllegalArgumentException("An Entity that is a stream cannot hold a Secret, at: " + secretPaths.getFirst());
            }
            if(state.getVersionFieldName() != null) {
                throw new IllegalArgumentException("You should not provide a version field when an Entity is a stream");
            }
            if(state.getTimeReferenceFieldName() == null) {
                throw new IllegalArgumentException("You must provide a time reference field when configuring an Entity as a stream");
            }
        }

        return new ElasticConversionResult(state.getDecoratedProperties(),
                                           state.getEntityDecorator(),
                                           objectProperty,
                                           state.getIdFieldName(),
                                           state.getVersionFieldName(),
                                           state.getTenantIdFieldName(),
                                           state.getTimeReferenceFieldName());
    }

}
