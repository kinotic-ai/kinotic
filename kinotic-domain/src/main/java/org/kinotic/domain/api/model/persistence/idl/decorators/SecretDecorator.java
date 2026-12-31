package org.kinotic.domain.api.model.persistence.idl.decorators;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.kinotic.idl.api.schema.decorators.C3Decorator;
import org.kinotic.idl.api.schema.decorators.DecoratorTarget;

import java.util.List;

/**
 * Signifies that a string field of an entity holds a secret. The secret storage keeps the value, and the entity
 * holds an opaque reference to it, which is what every read of the entity returns.
 */
public final class SecretDecorator extends C3Decorator {

    @JsonIgnore
    public static final String type = "Secret";

    public SecretDecorator() {
        this.targets = List.of(DecoratorTarget.FIELD);
    }
}
