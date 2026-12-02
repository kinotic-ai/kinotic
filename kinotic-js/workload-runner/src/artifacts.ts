import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs'
import { join, resolve } from 'node:path'
import { validateLabel } from '@kinotic-ai/core'
import type { MicroserviceArtifact, ProjectArtifacts, UiArtifact } from '@kinotic-ai/management-api'

/**
 * Finds the artifacts a project checkout contains, by where each package sits in the tree:
 *
 * - a microservice is a directory directly under `packages/microservices` holding a
 *   `package.json`; its entry is that file's `main`, or `src/main.ts` when it declares none,
 *   and the destinations its VM may reach beyond the app server are the `allowedHosts` of the
 *   project's `.config/kinotic.config.*`, which the server checks are on the public internet
 * - a UI is a directory directly under `packages/ui` whose `package.json` declares a `build`
 *   script; one without is a library and is left alone
 *
 * An artifact's identity is the unscoped part of the `name` in its `package.json`
 * (`@acme/orders` is `orders`), which must be a single zone label, and a UI's must not contain
 * `--`; the directory name never matters. A missing or invalid name, or two artifacts of one kind sharing a name, throws
 * naming the package, and an `allowedHosts` that is not a list of strings throws naming the config file. Both lists come
 * back ordered by name.
 */

/** The module a microservice starts from when its package.json declares no main. */
const DEFAULT_MICROSERVICE_ENTRY = 'src/main.ts'

/** One package.json read from the checkout: the package's unscoped name, its directory, and the parsed file. */
interface PackageManifest {
    name: string
    dir: string
    json: Record<string, unknown>
}

export async function findArtifacts(workspaceDir: string): Promise<Pick<ProjectArtifacts, 'microservices' | 'uis'>> {
    const allowedHosts = await readAllowedHosts(workspaceDir)
    const microservices: MicroserviceArtifact[] = requireUniqueNames(readManifests(workspaceDir, 'packages/microservices'))
        .map(manifest => ({ name: manifest.name, dir: manifest.dir, entry: entryOf(manifest), allowedHosts }))
    return {
        microservices: microservices.sort(byName),
        uis: findUis(workspaceDir),
    }
}

/**
 * The UI artifacts of the checkout, by the same rules as {@link findArtifacts}, without reading the
 * project config.
 */
export function findUis(workspaceDir: string): UiArtifact[] {
    return requireUniqueNames(readManifests(workspaceDir, 'packages/ui').filter(hasBuildScript).map(requireUiName))
        .map(manifest => ({ name: manifest.name, dir: manifest.dir }))
        .sort(byName)
}

/** Reads the package.json of every directory directly under `parent`, skipping directories without one. */
function readManifests(workspaceDir: string, parent: string): PackageManifest[] {
    const parentDir = join(workspaceDir, parent)
    if (!existsSync(parentDir)) {
        return []
    }
    const manifests: PackageManifest[] = []
    for (const child of readdirSync(parentDir)) {
        const dir = `${parent}/${child}`
        const packageJson = join(workspaceDir, dir, 'package.json')
        if (statSync(join(parentDir, child)).isDirectory() && existsSync(packageJson)) {
            manifests.push(parseManifest(dir, readFileSync(packageJson, 'utf-8')))
        }
    }
    return manifests
}

function parseManifest(dir: string, content: string): PackageManifest {
    let json: Record<string, unknown>
    try {
        json = JSON.parse(content)
    } catch (error) {
        throw new Error(`Package ${dir} has a package.json that is not valid JSON: ${error instanceof Error ? error.message : String(error)}`)
    }
    const fullName = json.name
    if (typeof fullName !== 'string' || fullName.trim() === '') {
        throw new Error(`Package ${dir} has no name in its package.json`)
    }
    // @scope/name is identified by name; a scope has no meaning to the platform
    const unscoped = fullName.startsWith('@') && fullName.indexOf('/') > 0
        ? fullName.slice(fullName.indexOf('/') + 1)
        : fullName
    // the rule the server applies to the report too: an artifact's name becomes a workload
    // name and a hostname label
    try {
        validateLabel(unscoped)
    } catch (error) {
        throw new Error(`Package ${dir} has the name '${fullName}': ${error instanceof Error ? error.message : String(error)}`)
    }
    return { name: unscoped, dir, json }
}

function entryOf(manifest: PackageManifest): string {
    const main = manifest.json.main
    let ret: string
    if (typeof main === 'string' && main.trim() !== '') {
        // "./src/index.ts" and "src/index.ts" name the same module; the runtime joins the
        // entry onto the package directory
        ret = main.startsWith('./') ? main.slice(2) : main
    } else {
        ret = DEFAULT_MICROSERVICE_ENTRY
    }
    return ret
}

/**
 * The `allowedHosts` of the project's config, the first `kinotic.config.*` in its `.config`
 * directory as the CLI reads it, or none when the project has no config or the config declares none.
 */
async function readAllowedHosts(workspaceDir: string): Promise<string[]> {
    const configDir = join(workspaceDir, '.config')
    const configFile = existsSync(configDir)
        ? readdirSync(configDir).filter(file => file.startsWith('kinotic.config.'))[0]
        : undefined
    let ret: string[] = []
    if (configFile !== undefined) {
        // the config is a module the CLI's entity sync executes in this VM too
        const config = (await import(resolve(configDir, configFile))).default as Record<string, unknown> | undefined
        const declared = config?.allowedHosts
        if (Array.isArray(declared) && declared.every(host => typeof host === 'string')) {
            ret = declared.map(host => host.trim())
        } else if (declared !== undefined) {
            throw new Error(`.config/${configFile} has an allowedHosts that is not a list of strings`)
        }
    }
    return ret
}

// the rule the server applies to the report too: a UI's name is joined with "--" into its site's
// hostname label, <org>--<app>--<ui>
function requireUiName(manifest: PackageManifest): PackageManifest {
    if (manifest.name.includes('--')) {
        throw new Error(`Package ${manifest.dir} has the name '${manifest.name}': a UI's name must not contain '--'`)
    }
    return manifest
}

function hasBuildScript(manifest: PackageManifest): boolean {
    const scripts = manifest.json.scripts
    return typeof scripts === 'object' && scripts !== null
        && typeof (scripts as Record<string, unknown>).build === 'string'
        && ((scripts as Record<string, unknown>).build as string).trim() !== ''
}

// Two artifacts of one kind with the same name would be deployed as one, so a collision
// fails the deploy naming both directories
function requireUniqueNames(manifests: PackageManifest[]): PackageManifest[] {
    const dirsByName = new Map<string, string>()
    for (const manifest of manifests) {
        const other = dirsByName.get(manifest.name)
        if (other !== undefined) {
            throw new Error(`Packages ${other} and ${manifest.dir} both have the name '${manifest.name}'`)
        }
        dirsByName.set(manifest.name, manifest.dir)
    }
    return manifests
}

function byName(a: { name: string }, b: { name: string }): number {
    return a.name < b.name ? -1 : a.name > b.name ? 1 : 0
}
