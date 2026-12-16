import {expect} from 'chai'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import {Initialize} from '../../src/commands/initialize.js'

describe('kinotic init', () => {

    let projectDir: string
    let startDir: string

    beforeEach(() => {
        startDir = process.cwd()
        projectDir = fs.mkdtempSync(path.join(os.tmpdir(), 'kinotic-cli-init-'))
        fs.mkdirSync(path.join(projectDir, 'src/model'), {recursive: true})
        fs.mkdirSync(path.join(projectDir, 'src/repository'), {recursive: true})
        process.chdir(projectDir)
    })

    afterEach(() => {
        process.chdir(startDir)
        fs.rmSync(projectDir, {recursive: true, force: true})
    })

    async function init(application: string, project: string): Promise<Error | null> {
        let ret: Error | null = null
        try {
            await Initialize.run(['-a', application, '-p', project, '-e', 'src/model', '-r', 'src/repository'])
        } catch (error) {
            ret = error as Error
        }
        return ret
    }

    function initialized(): boolean {
        return fs.existsSync(path.join(projectDir, '.config'))
    }

    for (const application of ['My-App', 'my.app', 'my_app', '-app', 'app-', 'my--app', 'system-api']) {
        it(`refuses the application id ${application}, which the server refuses`, async () => {
            expect(await init(application, 'my-app-main')).to.be.instanceOf(Error)
            expect(initialized()).to.equal(false)
        })
    }

    for (const project of ['My-Project', 'my_project', '.project']) {
        it(`refuses the project id ${project}, which the server refuses`, async () => {
            expect(await init('my-app', project)).to.be.instanceOf(Error)
            expect(initialized()).to.equal(false)
        })
    }

    it('initializes a project whose ids the server accepts', async () => {
        expect(await init('my-app2', 'my-app2.main')).to.equal(null)
        expect(initialized()).to.equal(true)
    })
})
