import {expect} from 'chai'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {Generate} from '../../src/commands/generate.js'

describe('kinotic generate', () => {

    let projectDir: string
    let startDir: string

    beforeEach(() => {
        startDir = process.cwd()
        projectDir = fs.mkdtempSync(path.join(os.tmpdir(), 'kinotic-cli-generate-'))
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
    generatedPath: 'src/generated',
    fileExtensionForImports: '.js',
    validate: false
}
`)
        process.chdir(projectDir)
    })

    afterEach(() => {
        process.chdir(startDir)
        fs.rmSync(projectDir, {recursive: true, force: true})
    })

    it('refuses a published service the config names no services paths for when authorization is required', async () => {
        fs.writeFileSync(path.join(projectDir, 'src/services/GreetingService.ts'), `import {Publish} from '@kinotic-ai/core'

@Publish('com.acme.greetings')
export class GreetingService {
    findGreeting(id: string): Promise<string> {
        return Promise.resolve(id)
    }
}
`)
        let message = ''

        try {
            await Generate.run(['--requireAuthz'])
        } catch (e) {
            message = (e as Error).message
        }

        expect(message).to.contain('servicesPaths is not set').and.to.contain('GreetingService')
    })
})
