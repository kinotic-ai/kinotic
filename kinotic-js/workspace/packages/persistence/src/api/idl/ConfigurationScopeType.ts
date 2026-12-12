/**
 * What a configuration is held once for.
 */
export enum ConfigurationScopeType {
    /**
     * One configuration for the whole application, which its organization manages.
     */
    APPLICATION = 'APPLICATION',

    /**
     * One configuration for each tenant of the application.
     */
    TENANT = 'TENANT'
}
