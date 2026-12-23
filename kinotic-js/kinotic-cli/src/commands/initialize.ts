import {Command, Flags} from '@oclif/core'
import fs from 'fs'
import path from 'path'
import chalk from 'chalk'
import { input } from '@inquirer/prompts'
import { isKinoticProject, resolveKinoticConfigDir, saveKinoticProjectConfig } from '@/internal/state/KinoticProjectConfigUtil'
import { KinoticProjectConfig } from '@kinotic-ai/app-api'
import { validateLabel } from '@kinotic-ai/core'

/** The zone of the system's own API, which no application may be named after. */
const RESERVED_APPLICATION_ID = 'system-api'
const PROJECT_ID_PATTERN = /^[a-z0-9][a-z0-9.-]*$/

/**
 * Validates an application id by the server's rule: lowercase letters, digits and dashes, beginning and ending
 * with a letter or a digit, never two dashes in a row, and not an id the system keeps for itself.
 */
function validateApplicationId(id: string): true | string {
    try {
        validateLabel(id)
    } catch {
        return 'An application id holds lowercase letters, digits and dashes, and begins and ends with a letter or a digit'
    }
    if (id.includes('--')) {
        return 'An application id cannot hold two dashes in a row'
    }
    if (id === RESERVED_APPLICATION_ID) {
        return `The application id '${id}' is reserved`
    }
    return true
}

/**
 * Validates a project id by the server's rule: lowercase letters, digits, periods and dashes, beginning with a
 * letter or a digit.
 */
function validateProjectId(id: string): true | string {
    return PROJECT_ID_PATTERN.test(id)
        || 'A project id holds lowercase letters, digits, periods and dashes, and begins with a letter or a digit'
}

export class Initialize extends Command {
    static aliases = ['init']

    static description = 'This will initialize a new Kinotic Project for use with the Kinotic CLI.'

    static examples = [
        '$ kinotic initialize --application my-app --entities path/to/entities --repository path/to/repository',
        '$ kinotic init --application my-app --entities path/to/entities --repository path/to/repository',
        '$ kinotic init -a my-app -e path/to/entities -r path/to/repository',
        '$ kinotic init -a my-app -e path/to/entities -r path/to/repository --mirror',
    ]

    static flags = {
        application:  Flags.string({char: 'a', description: 'The id of the application in Kinotic OS', required: false}),
        project:      Flags.string({char: 'p', description: 'The id of the project in Kinotic OS, defaults to <application>-main', required: false}),
        entities:   Flags.string({char: 'e', description: 'Path to the directory containing the Entity definitions', required: false}),
        repository: Flags.string({char: 'r', description: 'Path to the directory to write generated Repository classes', required: false}),
        mirror:     Flags.boolean({char: 'm', description: 'Mirror the entity folder structure under the repository path', default: true}),
    }

    public async run(): Promise<void> {
        const {flags} = await this.parse(Initialize)

        if(await isKinoticProject()){
            this.log(chalk.red('Error: ') + ' The working directory is already a Kinotic Project')
            return
        }

        // Prompt for missing values
        let application = flags.application
        if (!application) {
            application = (await input({
                message: 'What is the id of your application in Kinotic OS?',
                validate: (input: string) => validateApplicationId(input.trim())
            })).trim()
        } else {
            const validation = validateApplicationId(application)
            if (validation !== true) {
                this.error(validation)
            }
        }

        let project = flags.project
        if (!project) {
            project = (await input({
                message: 'What is the id of the project in Kinotic OS?',
                default: `${application}-main`,
                validate: (input: string) => validateProjectId(input.trim())
            })).trim()
        } else {
            const validation = validateProjectId(project)
            if (validation !== true) {
                this.error(validation)
            }
        }

        let entitiesPath = flags.entities
        if (!entitiesPath) {
            entitiesPath = await input({
                message: 'Path to the directory containing Entity definitions:',
                default: 'src/model',
                validate: (input: string) => input.trim() !== '' || 'Entities path is required'
            })
        }

        let repositoryPath = flags.repository
        if (!repositoryPath) {
            repositoryPath = await input({
                message: 'Path to the directory to write generated Repository classes:',
                default: 'src/repository',
                validate: (input: string) => input.trim() !== '' || 'Repository path is required'
            })
        }

        const entitiesAbsPath = path.resolve(entitiesPath)
        const repositoryAbsPath = path.resolve(repositoryPath)

        if(!fs.existsSync(entitiesAbsPath)){
            this.error(`Entities path does not exist: ${entitiesAbsPath}`)
        }
        if(!fs.existsSync(repositoryAbsPath)){
            this.error(`Repository path does not exist: ${repositoryAbsPath}`)
        }

        // Only use TypescriptProjectConfig for initialization
        const configDir = resolveKinoticConfigDir()
        const configObj = new KinoticProjectConfig()
        // Don't set name - it will be loaded from package.json
        configObj.applicationId = application
        configObj.projectId = project
        configObj.entitiesPaths = [{
            path: entitiesPath,
            repositoryPath: repositoryPath,
            mirrorFolderStructure: flags.mirror
        }]
        configObj.validate = false
        configObj.fileExtensionForImports = '.js'
        await saveKinoticProjectConfig(configObj, configDir)

        this.log(chalk.green('Success:') + ' Initialized Project')
    }
}
