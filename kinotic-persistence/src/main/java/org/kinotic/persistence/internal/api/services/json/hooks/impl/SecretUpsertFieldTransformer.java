package org.kinotic.persistence.internal.api.services.json.hooks.impl;

import org.kinotic.domain.api.model.persistence.idl.decorators.SecretDecorator;
import org.kinotic.domain.internal.api.services.EntitySecretReference;
import org.kinotic.persistence.internal.api.services.json.hooks.EntityUpsertState;
import org.kinotic.persistence.internal.api.services.json.hooks.UpsertFieldTransformer;
import org.springframework.stereotype.Component;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;

/**
 * Takes the value of a {@link SecretDecorator} field out of the stored document, which carries a new reference in
 * its place. A reference given as the value is carried over, and null and an empty string, which hold no secret, are
 * stored as they are.
 */
@Component
public class SecretUpsertFieldTransformer implements UpsertFieldTransformer {

    @Override
    public Class<SecretDecorator> implementsDecorator() {
        return SecretDecorator.class;
    }

    @Override
    public void transform(JsonParser parser, JsonGenerator generator, EntityUpsertState state) {
        generator.writeName(parser.currentName());
        String value = state.readFieldValue(parser, String.class);
        String stored;
        if(value == null || value.isEmpty()){
            stored = value;
        }else if(EntitySecretReference.isReference(value)){
            state.keepSecret(value);
            stored = value;
        }else{
            stored = EntitySecretReference.newReference();
            state.addSecret(stored, value);
        }
        // writes null for a null string
        generator.writeString(stored);
    }
}
