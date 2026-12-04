import { describe, expect, it } from 'bun:test'
import { spawnSync } from 'node:child_process'
import { join } from 'node:path'
import { azuriteUp, readBlob, siteUrl } from './azurite.ts'

const BUILD = join(import.meta.dir, '..', 'src', 'build-view.ts')

const azurite = await azuriteUp()

describe.skipIf(!azurite)('build-view entrypoint (against Azurite)', () => {

    const build = (folder: string, source: string) => spawnSync('bun', [BUILD], {
        env: { ...process.env, KINOTIC_VIEW_UPLOAD_URL: siteUrl(folder), KINOTIC_VIEW_SOURCE: source },
        encoding: 'utf-8',
    })

    it('stores the bundle of a source that exports mount in the version\'s folder', async () => {
        const folder = 'views.apps.kinotic.test/_kinotic/views/user/view/1'
        const result = build(folder, 'export function mount(element: HTMLElement): void { element.textContent = "built" }')

        expect(result.stderr).toBe('')
        expect(result.status).toBe(0)

        const bundle = await readBlob(`${folder}/view.js`)
        expect(bundle.status).toBe(200)
        expect(bundle.headers.get('content-type')).toContain('text/javascript')
        expect(bundle.headers.get('cache-control')).toBe('public, max-age=31536000, immutable')
        expect(await bundle.text()).toContain('mount')
    }, 60_000)

    it('fails when the source imports a package', async () => {
        const folder = 'views.apps.kinotic.test/_kinotic/views/user/view/4'
        const result = build(folder, `import { ref } from 'vue'
            export function mount(element: HTMLElement): void { element.textContent = String(ref(1).value) }`)

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('vue')
        expect((await readBlob(`${folder}/view.js`)).status).toBe(404)
    }, 60_000)

    it('fails without running a macro the source imports', async () => {
        const folder = 'views.apps.kinotic.test/_kinotic/views/user/view/5'
        const result = build(folder, `import { execSync } from 'node:child_process' with { type: 'macro' }
            export function mount(element: HTMLElement): void { element.textContent = execSync('echo ran-at-build').toString() }`)

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('node:child_process')
        expect(result.stderr).not.toContain('ran-at-build')
        expect((await readBlob(`${folder}/view.js`)).status).toBe(404)
    }, 60_000)

    it('fails with every message of a source that does not build, and stores nothing', async () => {
        const folder = 'views.apps.kinotic.test/_kinotic/views/user/view/2'
        const result = build(folder, 'export function mount(element { element.x = }')

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('line 1')
        expect((await readBlob(`${folder}/view.js`)).status).toBe(404)
    }, 60_000)

    it('fails when the source exports no mount function', async () => {
        const folder = 'views.apps.kinotic.test/_kinotic/views/user/view/3'
        const result = build(folder, 'export const answer = 42')

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('mount')
        expect((await readBlob(`${folder}/view.js`)).status).toBe(404)
    }, 60_000)
})
