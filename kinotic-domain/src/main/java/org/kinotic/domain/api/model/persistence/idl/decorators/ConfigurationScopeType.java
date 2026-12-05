package org.kinotic.domain.api.model.persistence.idl.decorators;

/**
 * What a {@link ConfigurationDecorator}'s configuration is held once for.
 */
public enum ConfigurationScopeType {

    /**
     * One configuration for the whole application, which its organization manages.
     */
    APPLICATION,

    /**
     * One configuration for each tenant of the application.
     */
    TENANT
}
