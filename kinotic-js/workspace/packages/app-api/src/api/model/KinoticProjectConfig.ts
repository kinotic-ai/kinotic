import type {EntitiesPathConfig} from '@/api/model/EntitiesPathConfig'

/**
 * The project configuration for a Kinotic project.
 */
export class KinoticProjectConfig {

    /**
     * The name of the project or undefined if a project name is used.
     * i.e. if the project is typescript the package.json name will be used.
     */
    public name?: string

    /**
     * The description of the project.
     */
    public description?: string

    /**
     * The id of the Kinotic Organization that this project belongs to.
     */
    public organizationId!: string

    /**
     * The id of the Kinotic Application that this project belongs to.
     */
    public applicationId!: string

    /**
     * The id of the Kinotic Project this configuration belongs to. Every server interaction the CLI
     * makes on the project's behalf, such as `kinotic sync`, addresses this project; it must already
     * exist in Kinotic OS.
     */
    public projectId!: string

    /**
     * The paths to search for classes decorated with @Entity that Kinotic will be created for.
     * Each entry can be a string (simple path) or an {@link EntitiesPathConfig} object for full control
     * over where repository classes are generated.
     *
     * When a plain string is provided, the {@link generatedPath} will be used as the repository output path.
     * Empty for a project with no entities.
     */
    public entitiesPaths!: (string | EntitiesPathConfig)[]

    /**
     * The paths to search for classes decorated with @Publish, the services the project serves. `kinotic sync`
     * writes their definitions to the ServiceDefinitions module in {@link generatedPath}, which the project
     * imports so each service registers in the platform's service directory as it comes online. An empty array says the project serves none.
     */
    public servicesPaths?: string[]

    /**
     * The default path to where generated files will be placed when entitiesPaths contains plain strings, and
     * where the ServiceDefinitions module of {@link servicesPaths} is written.
     * Ignored for entitiesPaths entries that use {@link EntitiesPathConfig}.
     */
    public generatedPath?: string

    /**
     * The file extension to use for imports in generated files.
     */
    public fileExtensionForImports: string = '.js'

    /**
     * If true the generated Repository classes will validate all data before sending to the server.
     */
    public validate?: boolean

    /**
     * The destinations beyond the platform the project's microservices may reach: hostnames, which
     * cover their subdomains, and public IPv4 addresses or CIDRs. A deployment refuses an entry that
     * is not on the public internet. Every microservice's VM reaches only the platform when none is
     * declared.
     */
    public allowedHosts?: string[]

}
