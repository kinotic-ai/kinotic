import {expect} from 'chai'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {Synchronize} from '../../src/commands/synchronize.js'

describe('kinotic sync', () => {

    let projectDir: string
    let startDir: string
    let configHome: string | undefined

    beforeEach(() => {
        startDir = process.cwd()
        configHome = process.env.XDG_CONFIG_HOME
        projectDir = fs.mkdtempSync(path.join(os.tmpdir(), 'kinotic-cli-sync-'))
        // a sync that gets as far as the server remembers it as the default one, in the CLI's configuration
        process.env.XDG_CONFIG_HOME = path.join(projectDir, 'cli-config')
        fs.mkdirSync(path.join(projectDir, '.config'))
        fs.mkdirSync(path.join(projectDir, 'src/model'), {recursive: true})
        fs.mkdirSync(path.join(projectDir, 'src/services'), {recursive: true})
        fs.symlinkSync(fileURLToPath(new URL('../../node_modules', import.meta.url)), path.join(projectDir, 'node_modules'))
        fs.writeFileSync(path.join(projectDir, 'package.json'), JSON.stringify({name: 'my-app', type: 'module'}))
        fs.writeFileSync(path.join(projectDir, 'tsconfig.json'), JSON.stringify({
            compilerOptions: {target: 'esnext', module: 'ES2020', moduleResolution: 'bundler', skipLibCheck: true, strict: true},
            files: []
        }))
        fs.writeFileSync(path.join(projectDir, '.config/kinotic.config.ts'), `export default {
    name: 'my-app',
    description: 'A test project',
    organizationId: 'acme',
    applicationId: 'my-app',
    projectId: 'my-app-main',
    entitiesPaths: ['src/model'],
    servicesPaths: ['src/services'],
    generatedPath: 'src/generated',
    fileExtensionForImports: '.js',
    validate: false
}
`)
        process.chdir(projectDir)
    })

    afterEach(() => {
        process.chdir(startDir)
        if (configHome === undefined) {
            delete process.env.XDG_CONFIG_HOME
        } else {
            process.env.XDG_CONFIG_HOME = configHome
        }
        fs.rmSync(projectDir, {recursive: true, force: true})
    })

    it('says how to configure a project that sets no entities paths', async () => {
        const configFile = path.join(projectDir, '.config/kinotic.config.ts')
        fs.writeFileSync(configFile, fs.readFileSync(configFile, 'utf-8').replace("    entitiesPaths: ['src/model'],\n", ''))

        let failure: Error | undefined
        try {
            await Synchronize.run(['--dryRun'])
        } catch (e) {
            failure = e as Error
        }

        expect(failure?.message).to.contain('entitiesPaths is not set in kinotic.config.ts')
    })

    it('generates the services of a project with no entities', async () => {
        const configFile = path.join(projectDir, '.config/kinotic.config.ts')
        fs.writeFileSync(configFile, fs.readFileSync(configFile, 'utf-8').replace("entitiesPaths: ['src/model']", 'entitiesPaths: []'))
        fs.writeFileSync(path.join(projectDir, 'src/services/GreetingService.ts'), `import {AuthzResource, Publish} from '@kinotic-ai/core'

@Publish('com.acme.greetings')
@AuthzResource({resourceType: 'greeting', parent: 'tenant'})
export class GreetingService {
    findGreeting(id: string): Promise<string> {
        return Promise.resolve(id)
    }
}
`)

        await Synchronize.run(['--dryRun'])

        expect(fs.readFileSync(path.join(projectDir, 'src/generated/ServiceDefinitions.ts'), 'utf-8')).to.contain('GreetingService')
    })

    it('refuses a function with no permission before it connects when authorization is required', async () => {
        fs.writeFileSync(path.join(projectDir, 'src/services/GreetingService.ts'), `import {AuthzResource, Publish} from '@kinotic-ai/core'

@Publish('com.acme.greetings')
@AuthzResource('greeting')
export class GreetingService {
    archive(id: string): Promise<string> {
        return Promise.resolve(id)
    }
}
`)
        let message = ''

        try {
            // the CLI connects to http and https servers alone, so a sync that got as far as connecting fails over the url
            await Synchronize.run(['--requireAuthz', '--server', 'ftp://localhost'])
        } catch (e) {
            message = (e as Error).message
        }

        expect(message).to.contain('archive on com.acme.greetings.GreetingService')
    })
})
