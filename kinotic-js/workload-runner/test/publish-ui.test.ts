import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { spawnSync } from 'node:child_process'
import { mkdirSync, rmSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { tmpdir } from 'node:os'
import { azuriteUp, putBlob, readBlob, siteUrl } from './azurite.ts'

const PUBLISH = join(import.meta.dir, '..', 'src', 'publish-ui.ts')

const azurite = await azuriteUp()

describe.skipIf(!azurite)('publish-ui entrypoint (against Azurite)', () => {

    let workspaceDir: string

    beforeEach(() => {
        workspaceDir = join(tmpdir(), `workload-runner-publish-${crypto.randomUUID()}`)
        const write = (path: string, content: string) => {
            mkdirSync(dirname(join(workspaceDir, path)), { recursive: true })
            writeFileSync(join(workspaceDir, path), content)
        }
        write('package.json', '{"name": "fixture"}')
        write('packages/ui/admin/package.json', '{"name": "@fixture/admin", "scripts": {"build": "true"}}')
        write('packages/ui/admin/dist/index.html', '<html>admin</html>')
        write('packages/ui/admin/dist/assets/app.js', 'console.log("admin")')
        write('packages/ui/admin/dist/assets/deep/style.css', 'body{}')
        write('packages/ui/admin/dist/favicon.ico', 'icon')
    })

    afterEach(() => {
        rmSync(workspaceDir, { recursive: true, force: true })
    })

    it('uploads dist as it is into the site\'s directory, stamped with the commit, then version.json, then index.html, with their cache policies', async () => {
        const sha = 'a'.repeat(40)
        // one upload URL per UI, each naming the site's directory
        const uploadUrls = JSON.stringify({ admin: siteUrl('admin.apps.kinotic.test') })

        // a file an earlier publish left behind, stamped with its commit
        const stale = await putBlob('admin.apps.kinotic.test/assets/old.js', '// stale', { 'x-ms-meta-commit': 'b'.repeat(40) })
        expect(stale.status).toBe(201)
        // the index a suspension kept, which only the suspension, resumption and a suspended publish replace
        expect((await putBlob('admin.apps.kinotic.test/_kinotic/index.html', '<html>kept</html>', { 'x-ms-meta-commit': 'b'.repeat(40) })).status).toBe(201)
        // a view built for a user of the application, which no commit published
        const view = await putBlob('admin.apps.kinotic.test/_kinotic/views/user/view/1/view.js', '// view')
        expect(view.status).toBe(201)

        const result = spawnSync('bun', [PUBLISH], {
            env: { ...process.env, KINOTIC_UI_UPLOAD_URLS: uploadUrls, KINOTIC_UI_COMMIT: sha, KINOTIC_WORKSPACE_DIR: workspaceDir },
            encoding: 'utf-8',
        })

        expect(result.stderr).toBe('')
        expect(result.status).toBe(0)

        const asset = await readBlob('admin.apps.kinotic.test/assets/deep/style.css')
        expect(asset.status).toBe(200)
        expect(await asset.text()).toBe('body{}')
        expect(asset.headers.get('cache-control')).toBe('public, max-age=31536000, immutable')
        expect(asset.headers.get('content-type')).toContain('text/css')
        expect(asset.headers.get('x-ms-meta-commit')).toBe(sha)

        const icon = await readBlob('admin.apps.kinotic.test/favicon.ico')
        expect(await icon.text()).toBe('icon')
        expect(icon.headers.get('cache-control')).toBe('no-cache')

        const version = await readBlob('admin.apps.kinotic.test/version.json')
        expect(await version.json()).toEqual({ commitSha: sha })
        expect(version.headers.get('cache-control')).toBe('no-cache')

        const index = await readBlob('admin.apps.kinotic.test/index.html')
        expect(await index.text()).toBe('<html>admin</html>')
        expect(index.headers.get('cache-control')).toBe('no-cache')
        expect(index.headers.get('content-type')).toContain('text/html')
        expect(index.headers.get('x-ms-meta-commit')).toBe(sha)

        expect((await readBlob('admin.apps.kinotic.test/assets/old.js')).status).toBe(404)
        expect(await (await readBlob('admin.apps.kinotic.test/_kinotic/index.html')).text()).toBe('<html>kept</html>')
        expect((await readBlob('admin.apps.kinotic.test/_kinotic/views/user/view/1/view.js')).status).toBe(200)
    }, 60_000)

    it('fails before uploading anything when a UI ships files in the folder a site keeps for Kinotic', async () => {
        mkdirSync(join(workspaceDir, 'packages', 'ui', 'admin', 'dist', '_kinotic'), { recursive: true })
        writeFileSync(join(workspaceDir, 'packages', 'ui', 'admin', 'dist', '_kinotic', 'file.js'), '// taken')

        const result = spawnSync('bun', [PUBLISH], {
            env: { ...process.env, KINOTIC_UI_UPLOAD_URLS: JSON.stringify({ admin: siteUrl('reserved.apps.kinotic.test') }),
                   KINOTIC_UI_COMMIT: 'd'.repeat(40), KINOTIC_WORKSPACE_DIR: workspaceDir },
            encoding: 'utf-8',
        })

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('_kinotic/')
        expect((await readBlob('reserved.apps.kinotic.test/index.html')).status).toBe(404)
    }, 60_000)

    it('fails when a UI was not built', async () => {
        rmSync(join(workspaceDir, 'packages', 'ui', 'admin', 'dist'), { recursive: true })

        const result = spawnSync('bun', [PUBLISH], {
            env: { ...process.env, KINOTIC_UI_UPLOAD_URLS: JSON.stringify({ admin: siteUrl('admin.apps.kinotic.test') }),
                   KINOTIC_UI_COMMIT: 'b'.repeat(40), KINOTIC_WORKSPACE_DIR: workspaceDir },
            encoding: 'utf-8',
        })

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('packages/ui/admin')
    }, 60_000)

    it('fails before uploading anything when a built file is named with a backslash', async () => {
        // a POSIX file name whose backslash would read as a path separator once it reaches the blob URL
        writeFileSync(join(workspaceDir, 'packages', 'ui', 'admin', 'dist', '..\\evil'), 'escaped')

        const result = spawnSync('bun', [PUBLISH], {
            env: { ...process.env, KINOTIC_UI_UPLOAD_URLS: JSON.stringify({ admin: siteUrl('backslash.apps.kinotic.test') }),
                   KINOTIC_UI_COMMIT: 'c'.repeat(40), KINOTIC_WORKSPACE_DIR: workspaceDir },
            encoding: 'utf-8',
        })

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('..\\evil')
        expect((await readBlob('backslash.apps.kinotic.test/index.html')).status).toBe(404)
    }, 60_000)

    it('publishes a deactivated organization\'s site suspended, keeping its index for the resumption', async () => {
        const sha = 'd'.repeat(40)
        const site = `deactivated-${crypto.randomUUID()}.apps.kinotic.test`

        const result = spawnSync('bun', [PUBLISH], {
            env: { ...process.env, KINOTIC_UI_UPLOAD_URLS: JSON.stringify({ admin: siteUrl(site) }), KINOTIC_UI_COMMIT: sha,
                   KINOTIC_WORKSPACE_DIR: workspaceDir, KINOTIC_UI_SUSPENDED: 'true' },
            encoding: 'utf-8',
        })

        expect(result.stderr).toBe('')
        expect(result.status).toBe(0)
        const index = await readBlob(`${site}/index.html`)
        expect(await index.text()).toContain('This site is offline')
        expect(index.headers.get('x-ms-meta-suspended')).toBe('true')
        expect(index.headers.get('x-ms-meta-commit')).toBe(sha)
        const kept = await readBlob(`${site}/_kinotic/index.html`)
        expect(await kept.text()).toBe('<html>admin</html>')
        expect(kept.headers.get('x-ms-meta-commit')).toBe(sha)
    }, 60_000)

    it('publishes over a suspended site, keeping the newer index', async () => {
        const site = `resuspended-${crypto.randomUUID()}.apps.kinotic.test`
        const publish = (sha: string) => spawnSync('bun', [PUBLISH], {
            env: { ...process.env, KINOTIC_UI_UPLOAD_URLS: JSON.stringify({ admin: siteUrl(site) }), KINOTIC_UI_COMMIT: sha,
                   KINOTIC_WORKSPACE_DIR: workspaceDir, KINOTIC_UI_SUSPENDED: 'true' },
            encoding: 'utf-8',
        })
        expect(publish('e'.repeat(40)).status).toBe(0)
        writeFileSync(join(workspaceDir, 'packages', 'ui', 'admin', 'dist', 'index.html'), '<html>admin v2</html>')

        const result = publish('f'.repeat(40))

        expect(result.stderr).toBe('')
        expect(result.status).toBe(0)
        const index = await readBlob(`${site}/index.html`)
        expect(index.headers.get('x-ms-meta-suspended')).toBe('true')
        expect(index.headers.get('x-ms-meta-commit')).toBe('f'.repeat(40))
        expect(await (await readBlob(`${site}/_kinotic/index.html`)).text()).toBe('<html>admin v2</html>')
    }, 60_000)
})
