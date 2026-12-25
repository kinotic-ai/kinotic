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
import {EntityCodeGenerationService, GeneratedEntityProcessor} from '@/internal/EntityCodeGenerationService'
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
        force:      Flags.boolean({description: 'Force full regeneration, ignoring incremental change detection', default: false})
    }


    async run(): Promise<void> {
        const {flags} = await this.parse(Synchronize)

        try {

            if(!(await isKinoticProject())){
                this.error('The working directory is not a Kinotic Project')
            }
            chdirToProjectRoot()

            const kinoticProjectConfig = await loadKinoticProjectConfig()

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

            const serverSynchronizer: GeneratedEntityProcessor = {
                destination: serverUrl,
                options: {publish: flags.publish},
                process: async (entityInfo, services) => {
                    const projectId = project!.id as string
                    await this.synchronizeNamedQueries(kinoticProjectConfig.organizationId,
                                                       projectId,
                                                       entityInfo.entity,
                                                       services.flatMap(serviceInfo => serviceInfo.namedQueries))
                    await this.synchronizeEntity(kinoticProjectConfig.organizationId, projectId, entityInfo.entity, flags.publish, flags.verbose)
                }
            }

            await codeGenerationService
                .generateAllEntities(kinoticProjectConfig,
                                     flags.verbose || flags.dryRun,
                                     // a dry run only generates, which leaves its changes to be sent by the next sync
                                     flags.dryRun ? undefined : serverSynchronizer,
                                     flags.force)

            // the services' definitions reach the directory from the runtime, as each service comes online
            await new ServiceDefinitionGenerationService(kinoticProjectConfig.applicationId, this)
                .generateAll(kinoticProjectConfig, flags.verbose || flags.dryRun)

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

    private async synchronizeEntity(organizationId: string,
                                    projectId: string,
                                    entitySchema:  ObjectC3Type,
                                    publish: boolean,
                                    verbose: boolean): Promise<void> {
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
            // publish if we need to
            if(!entityDefinition.published && publish && entityDefinition?.id){
                this.logVerbose(`Publishing Entity: ${application}.${name}`, verbose)

                await entityDefinitionService.publish(entityDefinition.id)
            }
        } catch (e: any) {
            const message = e?.message || e
            this.log(chalk.red('Error') + ` Synchronizing Entity: ${entityDefinitionId}, Exception: ${message}`)
            throw e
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
            // An entity's last query is removed by saving the definition without queries. Unlike a delete, whose retry
            // finds nothing left to do, every save makes the servers drop the queries they have cached.
            if(namedQueries.length > 0 || (await namedQueriesService.findById(id))?.projectId === projectId) {
                const namedQueriesDefinition = new NamedQueriesDefinition(id,
                                                                          organizationId,
                                                                          application,
                                                                          projectId,
                                                                          entityDefinitionName,
                                                                          namedQueries)
                await namedQueriesService.save(namedQueriesDefinition)
            }
        } catch (e: any) {
            const message = e?.message || e
            this.log(chalk.red('Error') + ` Synchronizing Named Queries for Entity: ${id}, Exception: ${message}`)
            throw e
        }
    }
}


