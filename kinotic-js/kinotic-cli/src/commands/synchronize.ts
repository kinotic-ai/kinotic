import {chdirToProjectRoot, isKinoticProject, loadKinoticProjectConfig} from '@/internal/state/KinoticProjectConfigUtil'
import {FunctionDefinition, ObjectC3Type} from '@kinotic-ai/idl'
import { Kinotic } from '@kinotic-ai/core'
import {EntityDefinition,
        IEntityDefinitionService,
        INamedQueriesDefinitionService,
        NamedQueriesDefinition,
        ManagementApiPlugin,
        Project} from '@kinotic-ai/management-api'
import {Command, Flags} from '@oclif/core'
import chalk from 'chalk'
import {EntityCodeGenerationService} from '@/internal/EntityCodeGenerationService'
import {ProjectMigrationService} from '@/internal/ProjectMigrationService'
import {ServiceDefinitionGenerationService} from '@/internal/ServiceDefinitionGenerationService'
import {resolveServer} from '@/internal/state/Environment'
import {CliAuthenticator} from '@/internal/CliAuthenticator'

Kinotic.use(ManagementApiPlugin)

export class Synchronize extends Command {
    static aliases = ['sync']

    static description = 'Synchronize the local Entity definitions with the Kinotic Server'

    static examples = [
        '$ kinotic synchronize',
        '$ kinotic sync',
        '$ kinotic synchronize --server http://localhost:9090 --publish --verbose',
        '$ kinotic sync -p -v -s http://localhost:9090'
    ]

    static flags = {
        server:     Flags.string({char: 's', description: 'The Kinotic server to connect to'}),
        publish:    Flags.boolean({char: 'p', description: 'Publish each Entity after save/update'}),
        verbose:    Flags.boolean({char: 'v', description: 'Enable verbose logging'}),
        dryRun:     Flags.boolean({description: 'Dry run enables verbose logging and does not save any changes to the server'}),
        force:      Flags.boolean({description: 'Force full regeneration, ignoring incremental change detection', default: false}),
        requireAuthz: Flags.boolean({description: 'Fail when a published service declares neither @AuthzResource nor @AuthzUnchecked, one of its functions has no permission, declared or derived from its name, or one takes a tenantId for data that belongs to the whole application; without it such a service is generated with a warning, and a server that checks requests refuses to register it', default: false})
    }


    async run(): Promise<void> {
        const {flags} = await this.parse(Synchronize)

        try {

            if(!(await isKinoticProject())){
                this.error('The working directory is not a Kinotic Project')
            }
            chdirToProjectRoot()

            const kinoticProjectConfig = await loadKinoticProjectConfig()

            const serviceGenerationService = new ServiceDefinitionGenerationService(kinoticProjectConfig.applicationId, this, flags.requireAuthz)
            // the entities are written to the server before the services are generated, since a service's types can
            // come from the generated repositories, so what would refuse a service is found before the first write
            serviceGenerationService.checkAuthz(kinoticProjectConfig)

            let serverUrl = ''
            if(!flags.dryRun) {
                const serverConfig = await resolveServer(this.config.configDir, flags.server)
                serverUrl = serverConfig.url
            }

            if (!flags.dryRun && !(await new CliAuthenticator(serverUrl, this.config.configDir, this).connect())) {
                this.error('Could not connect to the Kinotic Server')
            }

            let project: Project | null = null
            if(!flags.dryRun) {
                project = await Kinotic.projects.findById(kinoticProjectConfig.projectId)
                if(!project) {
                    this.error(`Project ${kinoticProjectConfig.projectId} does not exist on ${serverUrl}. `
                               + 'Create it in Kinotic OS first, then set projectId in .config/kinotic.config.ts to its id.')
                }
                // the server's project decides the ids, and the config repeats them for generation
                if(project.organizationId !== kinoticProjectConfig.organizationId
                    || project.applicationId !== kinoticProjectConfig.applicationId) {
                    this.error(`.config/kinotic.config.ts names organization ${kinoticProjectConfig.organizationId} and application `
                               + `${kinoticProjectConfig.applicationId}, but project ${project.id} belongs to organization `
                               + `${project.organizationId} and application ${project.applicationId}. `
                               + 'Set organizationId and applicationId in .config/kinotic.config.ts to the project\'s.')
                }
                const deployedProjectId = process.env.KINOTIC_PROJECT_ID
                if(deployedProjectId && deployedProjectId !== kinoticProjectConfig.projectId) {
                    this.error(`.config/kinotic.config.ts names project ${kinoticProjectConfig.projectId}, but this deployment `
                               + `is for project ${deployedProjectId}. Set projectId in .config/kinotic.config.ts to ${deployedProjectId}.`)
                }
            }

            const codeGenerationService = new EntityCodeGenerationService(kinoticProjectConfig.applicationId,
                                                                          kinoticProjectConfig.fileExtensionForImports,
                                                                          this)

            await codeGenerationService
                .generateAllEntities(kinoticProjectConfig,
                                     flags.verbose || flags.dryRun,
                                     async (entityInfo, services) =>{

                                         // combine named queries from generated services
                                         const namedQueries: FunctionDefinition[] = []
                                         for(let serviceInfo of services){
                                             namedQueries.push(...serviceInfo.namedQueries)
                                         }

                                         if(!flags.dryRun) {
                                             const projectId = (project as Project).id as string
                                             // the definition first: a write of its named queries is checked on the definition, which
                                             // is placed in the authorization graph when it is created
                                             const entityDefinition = await this.synchronizeEntity(kinoticProjectConfig.organizationId, projectId, entityInfo.entity, flags.verbose)
                                             if(namedQueries.length > 0){
                                                 await this.synchronizeNamedQueries(kinoticProjectConfig.organizationId, projectId, entityInfo.entity, namedQueries)
                                             }
                                             if(flags.publish) {
                                                 await this.publishEntity(entityDefinition, entityInfo.entity, flags.verbose)
                                             }
                                         }
                                     },
                                     flags.force)

            // the services' definitions reach the directory from the runtime, as each service comes online
            await serviceGenerationService.generateAll(kinoticProjectConfig, flags.verbose || flags.dryRun)

            // Apply migrations after entity synchronization
            if (!flags.dryRun) {
                const migrationService = new ProjectMigrationService(this)
                await migrationService.applyMigrations(
                    project!.id as string,
                    './migrations',
                    flags.verbose
                )
            }

            this.log(`Synchronization Complete For application: ${kinoticProjectConfig.applicationId}`)
        } finally {
            // Any failure above propagates to oclif, which reports it and exits non-zero; a
            // sync that could not do its job must never look like one that did
            await Kinotic.disconnect()
        }
    }

    public logVerbose(message: string | ( () => string ), verbose: boolean): void {
        if (verbose) {
            if (typeof message === 'function') {
                this.log(message())
            }else{
                this.log(message)
            }
        }
    }

    /**
     * Creates the entity definition, or updates its schema when it exists.
     * @return the definition as the server stored it
     */
    private async synchronizeEntity(organizationId: string,
                                    projectId: string,
                                    entitySchema:  ObjectC3Type,
                                    verbose: boolean): Promise<EntityDefinition> {
        const entityDefinitionService: IEntityDefinitionService = Kinotic.entityDefinitions
        const application = entitySchema.namespace
        const name = entitySchema.name
        const entityDefinitionId = (organizationId + '.' + application + '.' + name).toLowerCase()

        this.log(`Synchronizing Entity: ${application}.${name}`)

        try {
            let entityDefinition = await entityDefinitionService.findById(entityDefinitionId)
            if (entityDefinition) {
                if (entityDefinition.published) {
                    this.log(chalk.bold(`Entity ${chalk.blue(application + '.' + name)} is Published. ${chalk.yellow('(Supported Modifications: New Fields. Un-Publish for all other changes.)')}`))
                }
                // update existing entity
                entityDefinition.schema = entitySchema
                this.logVerbose(`Updating Entity: ${application}.${name}`, verbose)

                entityDefinition = await entityDefinitionService.save(entityDefinition)
            } else {
                entityDefinition = new EntityDefinition(organizationId, application, projectId, name, entitySchema)
                this.logVerbose(`Creating Entity: ${application}.${name}`, verbose)

                entityDefinition = await entityDefinitionService.create(entityDefinition)
            }
            return entityDefinition
        } catch (e: any) {
            const message = e?.message || e
            this.log(chalk.red('Error') + ` Synchronizing Entity: ${entityDefinitionId}, Exception: ${message}`)
            throw e
        }
    }

    /** Publishes the definition unless it is published already. */
    private async publishEntity(entityDefinition: EntityDefinition, entitySchema: ObjectC3Type, verbose: boolean): Promise<void> {
        const application = entitySchema.namespace
        const name = entitySchema.name
        if(!entityDefinition.published && entityDefinition.id){
            this.logVerbose(`Publishing Entity: ${application}.${name}`, verbose)
            try {
                await Kinotic.entityDefinitions.publish(entityDefinition.id)
            } catch (e: any) {
                const message = e?.message || e
                this.log(chalk.red('Error') + ` Publishing Entity: ${entityDefinition.id}, Exception: ${message}`)
                throw e
            }
        }
    }

    private async synchronizeNamedQueries(organizationId: string,
                                          projectId: string,
                                          entitySchema:    ObjectC3Type,
                                          namedQueries: FunctionDefinition[]): Promise<void> {
        const namedQueriesService: INamedQueriesDefinitionService = Kinotic.namedQueriesDefinitions
        const application = entitySchema.namespace
        const entityDefinitionName = entitySchema.name
        const id = (organizationId + '.' + application + '.' + entityDefinitionName).toLowerCase()

        this.log(`Synchronizing Named Queries for Entity: ${application}.${entityDefinitionName}`)

        try {
            const namedQueriesDefinition = new NamedQueriesDefinition(id,
                                                                      organizationId,
                                                                      application,
                                                                      projectId,
                                                                      entityDefinitionName,
                                                                      namedQueries)
            await namedQueriesService.save(namedQueriesDefinition)
        } catch (e: any) {
            const message = e?.message || e
            this.log(chalk.red('Error') + ` Synchronizing Named Queries for Entity: ${id}, Exception: ${message}`)
            throw e
        }
    }
}


