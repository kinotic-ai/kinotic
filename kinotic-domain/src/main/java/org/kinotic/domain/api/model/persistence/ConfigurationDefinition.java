package org.kinotic.domain.api.model.persistence;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ProjectScoped;
import org.kinotic.domain.api.model.persistence.idl.decorators.ConfigurationDecorator;
import org.kinotic.domain.api.model.persistence.idl.decorators.ConfigurationScopeType;
import org.kinotic.domain.api.model.persistence.idl.decorators.SecretDecorator;
import org.kinotic.idl.api.schema.ObjectC3Type;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * The shape of a configuration a project declares for its application: the settings the application's
 * microservices read, some of which are secrets. The values themselves are a {@link ConfigurationRecord}.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class ConfigurationDefinition implements ProjectScoped<String> {

    /**
     * System-assigned id of the shape {@code <organizationId>.<applicationId>.<name>}, lowercased.
     */
    @EqualsAndHashCode.Include
    @ToString.Include
    private String id = null; // do not ever set, system managed

    private String name = null;

    private String organizationId = null;

    /**
     * The id of the application the configuration is for.
     */
    private String applicationId = null;

    /**
     * The id of the project that declares the configuration.
     */
    private String projectId = null;

    private String description = null;

    /**
     * The configuration's fields, decorated with a {@link ConfigurationDecorator} and with a
     * {@link SecretDecorator} on each top-level string field that holds a secret.
     */
    private ObjectC3Type schema = null;

    /**
     * What the configuration is held once for, as the schema's {@link ConfigurationDecorator} declares.
     */
    private ConfigurationScopeType scope = null; // do not ever set, system managed

    /**
     * The names of the schema's fields that hold a secret.
     */
    private List<String> secretFieldNames = new ArrayList<>(); // do not ever set, system managed

    private Date created = null; // do not ever set, system managed

    private Date updated = null; // do not ever set, system managed
}
