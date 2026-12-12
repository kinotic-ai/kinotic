import type { ObjectC3Type } from '@kinotic-ai/idl'
import type { Identifiable } from '@kinotic-ai/core'
import type { ConfigurationScopeType } from '@kinotic-ai/persistence'

/**
 * The shape of a configuration a project declares for its application: the settings the application's
 * microservices read, some of which are secrets.
 */
export class ConfigurationDefinition implements Identifiable<string> {
    /**
     * System-assigned id: organizationId + '.' + applicationId + '.' + name, lowercased.
     */
    public id!: string | null // do not ever set, system managed

    public organizationId!: string

    /**
     * The id of the application the configuration is for.
     */
    public applicationId!: string

    /**
     * The id of the project that declares the configuration.
     */
    public projectId!: string

    public name!: string

    /**
     * The configuration's fields, decorated with a ConfigurationDecorator and with a SecretDecorator on each
     * top-level string field that holds a secret.
     */
    public schema!: ObjectC3Type
    public description?: string | null

    /**
     * What the configuration is held once for, as the schema's ConfigurationDecorator declares.
     */
    public scope!: ConfigurationScopeType // do not ever set, system managed

    /**
     * The names of the schema's fields that hold a secret.
     */
    public secretFieldNames!: string[] // do not ever set, system managed
    public created!: string // do not ever set, system managed
    public updated!: string // do not ever set, system managed

    constructor(organizationId: string,
                applicationId: string,
                projectId: string,
                name: string,
                schema: ObjectC3Type,
                description?: string | null) {
        this.organizationId = organizationId
        this.applicationId = applicationId
        this.projectId = projectId
        this.name = name
        this.schema = schema
        this.description = description
    }

}
