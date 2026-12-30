import {EntityCodeGenerationService} from '@/internal/EntityCodeGenerationService'
import {ServiceDefinitionGenerationService} from '@/internal/ServiceDefinitionGenerationService'
import {Command, Flags} from '@oclif/core'
import {
    chdirToProjectRoot,
    isKinoticProject,
    loadKinoticProjectConfig
} from '@/internal/state/KinoticProjectConfigUtil'

export class Generate extends Command {
    static aliases = ['gen']

    static description = 'Generates the Repository classes and the ServiceDefinitions module.'

    static examples = [
        '$ kinotic generate',
        '$ kinotic gen',
        '$ kinotic gen -v',
        '$ kinotic gen --force',
    ]

    static flags = {
        verbose:    Flags.boolean({char: 'v', description: 'Enable verbose logging', default: false}),
        force:      Flags.boolean({char: 'f', description: 'Force full regeneration, ignoring incremental change detection', default: false}),
        requireAuthz: Flags.boolean({description: 'Fail when a published service declares neither @AuthzResource nor @AuthzUnchecked, one of its functions has no permission, declared or derived from its name, or one takes a tenant and is checked in the caller\'s own; without it such a service is generated with a warning, and a server that checks requests refuses to register it', default: false}),
    }

    public async run(): Promise<void> {
        const {flags} = await this.parse(Generate)

        if(!(await isKinoticProject())){
            this.error('The working directory is not a Kinotic Project')
        }
        chdirToProjectRoot()

        const kinoticProjectConfig = await loadKinoticProjectConfig()

        const serviceGenerationService = new ServiceDefinitionGenerationService(kinoticProjectConfig.applicationId, this, flags.requireAuthz)
        serviceGenerationService.checkAuthz(kinoticProjectConfig)

        const codeGenerationService = new EntityCodeGenerationService(kinoticProjectConfig.applicationId,
                                                                      kinoticProjectConfig.fileExtensionForImports,
                                                                      this)

        await codeGenerationService.generateAllEntities(kinoticProjectConfig, flags.verbose, undefined, flags.force)

        await serviceGenerationService.generateAll(kinoticProjectConfig, flags.verbose)

        this.log(`Code Generation Complete For application: ${kinoticProjectConfig.applicationId}`)
    }

    // This is needed for the CodeGenerationService to log verbose messages
    public logVerbose(message: string | ( () => string ), verbose: boolean): void {
        if (verbose) {
            if (typeof message === 'function') {
                this.log(message())
            }else{
                this.log(message)
            }
        }
    }
}
