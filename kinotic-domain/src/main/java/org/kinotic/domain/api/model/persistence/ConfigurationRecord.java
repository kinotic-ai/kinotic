package org.kinotic.domain.api.model.persistence;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.domain.api.model.ApplicationScoped;

import java.util.Date;
import java.util.Map;

/**
 * The values held for an application's {@link ConfigurationDefinition}.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class ConfigurationRecord implements ApplicationScoped<String> {

    /**
     * What a field that holds a secret carries wherever its value is withheld.
     */
    public static final String SECRET_MASK = "********";

    /**
     * The id of the {@link ConfigurationDefinition} the values are for.
     */
    private String id = null;

    private String organizationId = null;

    private String applicationId = null;

    /**
     * The value of each field that has one. A field that holds a secret carries {@link #SECRET_MASK} in place
     * of its value, which the secret storage holds under {@link #secretScope(String)}, keyed by the field's name.
     */
    private Map<String, Object> data = null;

    private Date updated = null;

    /**
     * The secret storage scope the secrets of a definition's record are held under.
     *
     * @param configurationDefinitionId the id of the {@link ConfigurationDefinition}
     * @return the scope
     */
    public static String secretScope(String configurationDefinitionId) {
        return "configuration:" + configurationDefinitionId;
    }
}
