import { spawnSync } from 'child_process'
import { mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'fs'
import { resolve } from 'path'
import { runInThisContext } from 'vm'

// Packs every package whose version is not on the registry yet into .npm-release/, beside a
// release.json listing them in publish order. The npm-publish workflow publishes what it lists.
const root = process.cwd()
const packagesDir = resolve(root, 'packages')
const releaseDir = resolve(root, '.npm-release')

// `bun run pack:release --skip-tests` skips the verification step, for when manually
// repacking many artifacts where the suite has already been run.
const skipTests = process.argv.includes('--skip-tests')

const registry = (process.env.npm_config_registry ?? 'https://registry.npmjs.org').replace(/\/$/, '')

// True if name@version is already on the registry, so the script can skip it instead of failing
// when it tries to publish over an existing version.
async function isAlreadyPublished(name: string, version: string): Promise<boolean> {
    try {
        const res = await fetch(`${registry}/${name.replace('/', '%2F')}`)
        if (!res.ok) return false
        const data = await res.json() as { versions?: Record<string, unknown> }
        return Boolean(data.versions?.[version])
    } catch {
        return false
    }
}

// Smoke-tests the built GraalJS bundle the Kinotic server consumes. vitest covers
// the engine source, but not this inlined iife — where a bundler/dep interaction
// can silently break it (e.g. zod tree-shaking). This runs against the exact
// bundle produced by the fresh install above.
async function verifyGraalBundle(): Promise<void> {
    const bundlePath = resolve(packagesDir, 'spawn', 'dist', 'graal-spawn-renderer.js')
    console.log(`Verifying ${bundlePath}...`)
    runInThisContext(readFileSync(bundlePath, 'utf-8'))
    const kinoticSpawn = (globalThis as { KinoticSpawn?: { renderSpawn(input: string): Promise<string> } }).KinoticSpawn
    if (!kinoticSpawn) {
        console.error('Graal bundle did not define KinoticSpawn')
        process.exit(1)
    }
    const rendered = JSON.parse(await kinoticSpawn.renderSpawn(JSON.stringify({
        files: { 'a.txt.liquid': '{{ name | upperFirst }}', 'spawn.json': '{}' },
        context: { name: 'verify' },
    })))
    if (rendered.files['a.txt'] !== 'Verify') {
        console.error(`Graal bundle smoke test failed: ${JSON.stringify(rendered.files)}`)
        process.exit(1)
    }
    console.log('Graal bundle OK')
}

// Install from the lockfile so the release builds against the same resolution as development
console.log('Running bun install...')
const installResult = spawnSync('bun', ['install', '--frozen-lockfile'], { cwd: root, stdio: 'inherit' })
if (installResult.status !== 0) {
    console.error('bun install failed')
    process.exit(1)
}

// Build
console.log('\nRunning bun build...')
const buildResult = spawnSync('bun', ['run', 'build'], { cwd: root, stdio: 'inherit' })
if (buildResult.status !== 0) {
    console.error('bun build failed')
    process.exit(1)
}

type Pkg = { dir: string, name: string, version: string }

// A stable version publishes under `latest` and a -beta.N prerelease under `beta`, so `latest` always
// points at a stable version, and the staging branch's 0.0.0-stage.N under `stage`. Any other version has no
// dist-tag, and the release stops before packing.
function distTagOf(pkg: Pkg): string {
    let ret: string
    if (/^0\.0\.0-stage\.\d+$/.test(pkg.version)) {
        ret = 'stage'
    } else if (/^\d+\.\d+\.\d+$/.test(pkg.version)) {
        ret = 'latest'
    } else if (/^\d+\.\d+\.\d+-beta\.\d+$/.test(pkg.version)) {
        ret = 'beta'
    } else {
        console.error(`${pkg.name}@${pkg.version} is neither a stable version nor a -beta.N or 0.0.0-stage.N prerelease, so it has no dist-tag`)
        process.exit(1)
    }
    return ret
}

const packages: Pkg[] = readdirSync(packagesDir)
    .sort()
    .map(dir => {
        try {
            const pkg = JSON.parse(readFileSync(resolve(packagesDir, dir, 'package.json'), 'utf-8'))
            return pkg.private ? null : { dir: resolve(packagesDir, dir), name: pkg.name, version: pkg.version }
        } catch {
            return null
        }
    })
    .filter((p): p is Pkg => p !== null)

// Decide what to release before testing anything, so the skip notice prints once up front
// instead of scattered between each package's test and pack output.
console.log(`\nChecking ${packages.length} packages...`)
const toPublish: (Pkg & { tag: string })[] = []
const skipped: Pkg[] = []
for (const pkg of packages) {
    if (await isAlreadyPublished(pkg.name, pkg.version)) {
        skipped.push(pkg)
    } else {
        toPublish.push({ ...pkg, tag: distTagOf(pkg) })
    }
}

rmSync(releaseDir, { recursive: true, force: true })
mkdirSync(releaseDir, { recursive: true })

type Release = { name: string, version: string, tag: string, file: string }
const releases: Release[] = []

if (toPublish.length > 0) {
    // Verify only the packages being packed, so e.g. a spawn-only release doesn't
    // spin up core's gateway. The GraalJS bundle smoke test runs only when spawn is
    // among them, since that's whose bundle it is. --skip-tests bypasses all of it.
    if (skipTests) {
        console.log('\nSkipping tests (--skip-tests)')
    } else {
        for (const pkg of toPublish) {
            console.log(`\nTesting ${pkg.name}...`)
            const testResult = spawnSync('bun', ['run', '--filter', pkg.name, 'test'], { cwd: root, stdio: 'inherit' })
            if (testResult.status !== 0) {
                console.error(`Tests failed for ${pkg.name}`)
                process.exit(1)
            }
        }
        if (toPublish.some(p => p.name === '@kinotic-ai/spawn')) {
            await verifyGraalBundle()
        }
    }

    for (const pkg of toPublish) {
        console.log(`\nPacking ${pkg.name}@${pkg.version}...`)
        // bun writes each workspace: dependency as the version bun.lock records, as bun publish does
        const result = spawnSync('bun', ['pm', 'pack', '--destination', releaseDir, '--quiet'],
                                 { cwd: pkg.dir, stdio: ['ignore', 'pipe', 'inherit'], encoding: 'utf-8' })
        if (result.status !== 0) {
            console.error(`Failed to pack ${pkg.name}`)
            process.exit(1)
        }
        const file = result.stdout.trim().split('\n').pop()!.split('/').pop()!
        releases.push({ name: pkg.name, version: pkg.version, tag: pkg.tag, file })
    }
}

writeFileSync(resolve(releaseDir, 'release.json'), JSON.stringify(releases, null, 2))

console.log(`\n${'='.repeat(48)}`)
if (releases.length > 0) {
    console.log(`Packed ${releases.length} package(s) into ${releaseDir}:`)
    for (const release of releases) {
        console.log(`  ✓ ${release.name}@${release.version} (${release.tag})`)
    }
}
if (skipped.length > 0) {
    console.log(`Already on the registry, skipped ${skipped.length} package(s):`)
    for (const pkg of skipped) {
        console.log(`  – ${pkg.name}@${pkg.version}`)
    }
}
if (releases.length === 0) {
    console.log('Nothing new to release.')
}
