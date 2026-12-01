package org.kinotic.domain.api.model.persistence.idl.decorators;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.idl.api.schema.decorators.C3Decorator;
import org.kinotic.idl.api.schema.decorators.DecoratorTarget;

import java.util.List;

/**
 * Signifies that a class is a configuration: settings an application's microservices read, held once for the
 * {@link #getScope() scope}.
 */
@Getter
@Setter
@Accessors(chain = true)
public final class ConfigurationDecorator extends C3Decorator {

    @JsonIgnore
    public static final String type = "Configuration";

    private ConfigurationScopeType scope = ConfigurationScopeType.APPLICATION;

    public ConfigurationDecorator() {
        this.targets = List.of(DecoratorTarget.TYPE);
    }
}
