package org.kinotic.domain.api.model.persistence.idl.decorators;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.kinotic.idl.api.schema.decorators.C3Decorator;
import org.kinotic.idl.api.schema.decorators.DecoratorTarget;

import java.util.List;

/**
 * Signifies that a string field of a configuration holds a secret, whose value is kept in the secret storage and
 * given only to the application's microservices.
 */
public final class SecretDecorator extends C3Decorator {

    @JsonIgnore
    public static final String type = "Secret";

    public SecretDecorator() {
        this.targets = List.of(DecoratorTarget.FIELD);
    }
}
