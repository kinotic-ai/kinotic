import {expect} from 'chai'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import {loadKinoticProjectConfig} from '../../src/internal/state/KinoticProjectConfigUtil.js'

describe('loadKinoticProjectConfig', () => {
    let projectDir: string
    let originalCwd: string

    beforeEach(() => {
        originalCwd = process.cwd()
        projectDir = fs.mkdtempSync(path.join(os.tmpdir(), 'kinotic-config-'))
        fs.mkdirSync(path.join(projectDir, '.config'))
        process.chdir(projectDir)
    })

    afterEach(() => {
        process.chdir(originalCwd)
        fs.rmSync(projectDir, {recursive: true, force: true})
    })

    function writeProject(config: Record<string, unknown>, packageJson: Record<string, unknown>): void {
        fs.writeFileSync(path.join(projectDir, '.config/kinotic.config.ts'), `export default ${JSON.stringify(config)}\n`)
        fs.writeFileSync(path.join(projectDir, 'package.json'), JSON.stringify(packageJson))
    }

    it('takes the description of package.json for a config that sets a name alone', async () => {
        writeProject({name: 'Orders', applicationId: 'orders'}, {name: 'orders-package', description: 'Takes orders'})

        const config = await loadKinoticProjectConfig()

        expect(config.name).to.equal('Orders')
        expect(config.description).to.equal('Takes orders')
    })

    it('loads a config that sets a name when no description is given anywhere', async () => {
        writeProject({name: 'Orders', applicationId: 'orders'}, {name: 'orders-package'})

        expect((await loadKinoticProjectConfig()).name).to.equal('Orders')
    })

    it('loads a config that sets a name in a project with no package.json', async () => {
        writeProject({name: 'Orders', applicationId: 'orders'}, {})
        fs.rmSync(path.join(projectDir, 'package.json'))

        expect((await loadKinoticProjectConfig()).name).to.equal('Orders')
    })

    it('takes the name of package.json for a config that sets a description alone', async () => {
        writeProject({description: 'Takes orders', applicationId: 'orders'}, {name: 'orders-package', description: 'Unused'})

        const config = await loadKinoticProjectConfig()

        expect(config.name).to.equal('orders-package')
        expect(config.description).to.equal('Takes orders')
    })

    it('refuses a project that is given no name anywhere', async () => {
        writeProject({applicationId: 'orders'}, {description: 'Takes orders'})

        let message = ''
        try {
            await loadKinoticProjectConfig()
        } catch (e) {
            message = (e as Error).message
        }
        expect(message).to.contain('Could not determine project name')
    })
})
