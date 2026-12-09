import { mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { log, logError } from './log.ts'
import { blobUrl, parseSiteUrl } from './site-storage.ts'

/**
 * One-shot entrypoint of the view build workload: bundles the source of one version of a view a user
 * had written, and stores the bundle in that version's folder of the application's site, through the
 * upload URL issued for the folder. The source is one TypeScript ES module that exports
 * {@code mount} and imports nothing: what a view needs of the page is handed to {@code mount}, and a
 * source that imports anything is refused before it is bundled.
 * What is wrong with a source that does not build is written to the log, one message per line.
 *
 * Environment:
 * - KINOTIC_VIEW_SOURCE      the source of the view's version (required)
 * - KINOTIC_VIEW_UPLOAD_URL  the version's folder in the sites account, with a SAS for that
 *                            folder as its query (required)
 * - KINOTIC_LOG_*            see log.ts
 */

/** The name of a view's bundle within its version's folder. */
const BUNDLE_FILE = 'view.js'

/** The function a view's module exports, which the page calls with the element to render into. */
const MOUNT_EXPORT = 'mount'

/** A version's folder is never written twice, so caches may keep its bundle for a year. */
const IMMUTABLE_CACHE_CONTROL = 'public, max-age=31536000, immutable'

function require_(name: string): string {
    const value = process.env[name]
    if (!value) {
        throw new Error(`${name} must be set`)
    }
    return value
}

async function bundle(source: string): Promise<string> {
    // Bundling resolves a source's imports and runs the ones marked as macros, so an import is code of the
    // source's choosing running in this workload, with the upload URL in its environment. scanImports reads
    // the imports without running macros, which scan runs as the bundler does.
    const imports = new Bun.Transpiler({ loader: 'ts' }).scanImports(source)
    if (imports.length > 0) {
        throw new Error(`the view's source imports ${imports.map(found => found.path).join(', ')}, and a view imports nothing`)
    }
    const dir = mkdtempSync(join(tmpdir(), 'view-build-'))
    try {
        const entry = join(dir, 'view.ts')
        writeFileSync(entry, source)
        // throw: false, so every message of a failed build is reported, not the first alone
        const result = await Bun.build({ entrypoints: [entry], target: 'browser', format: 'esm', minify: true, throw: false })
        if (!result.success) {
            const messages = result.logs.map(message => {
                const at = message.position ? ` (line ${message.position.line}, column ${message.position.column})` : ''
                return `${message.message}${at}`
            })
            throw new Error(`the view's source does not build:\n${messages.join('\n')}`)
        }
        const code = await result.outputs[0]!.text()
        if (!new Bun.Transpiler({ loader: 'js' }).scan(code).exports.includes(MOUNT_EXPORT)) {
            throw new Error(`the view's source does not export a function named ${MOUNT_EXPORT}`)
        }
        return code
    } finally {
        rmSync(dir, { recursive: true, force: true })
    }
}

async function main(): Promise<void> {
    const source = require_('KINOTIC_VIEW_SOURCE')
    const folder = parseSiteUrl('KINOTIC_VIEW_UPLOAD_URL', require_('KINOTIC_VIEW_UPLOAD_URL'))
    const code = await bundle(source)
    const response = await fetch(blobUrl(folder, BUNDLE_FILE), {
        method: 'PUT',
        headers: {
            'x-ms-blob-type': 'BlockBlob',
            'x-ms-blob-cache-control': IMMUTABLE_CACHE_CONTROL,
            'Content-Type': 'text/javascript',
        },
        body: code,
    })
    if (!response.ok) {
        throw new Error(`upload failed with ${response.status} ${await response.text()}`)
    }
    log(`[workload-runner] built the view and stored ${code.length} characters`)
}

try {
    await main()
} catch (error) {
    logError(`[workload-runner] view build failed: ${error instanceof Error ? error.message : String(error)}`)
    process.exit(1)
}
