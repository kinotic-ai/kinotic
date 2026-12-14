import { spawnSync } from 'child_process'
import { mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'fs'
import { resolve } from 'path'

// Packs every package whose version is not on the registry yet into .npm-release/, beside a
// release.json listing them in publish order. The npm-publish workflow publishes what it lists.
const root = process.cwd()
const packagesDir = resolve(root, 'packages')
const releaseDir = resolve(root, '.npm-release')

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

// Install from the lockfile so the release builds against the same resolution as development
console.log('Running pnpm install...')
const installResult = spawnSync('pnpm', ['install', '--frozen-lockfile'], { cwd: root, stdio: 'inherit' })
if (installResult.status !== 0) {
    console.error('pnpm install failed')
    process.exit(1)
}

type Pkg = { dir: string, name: string, version: string }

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

// Decide what to release before building anything, so the skip notice prints once up front
// instead of scattered between each package's build and pack output.
console.log(`\nChecking ${packages.length} packages...`)
const toPublish: Pkg[] = []
const skipped: Pkg[] = []
for (const pkg of packages) {
    if (await isAlreadyPublished(pkg.name, pkg.version)) {
        skipped.push(pkg)
    } else {
        toPublish.push(pkg)
    }
}

for (const pkg of toPublish) {
    console.log(`\nBuilding ${pkg.name}...`)
    const buildResult = spawnSync('pnpm', ['run', 'build:lib'], { cwd: pkg.dir, stdio: 'inherit' })
    if (buildResult.status !== 0) {
        console.error(`Build failed for ${pkg.name}`)
        process.exit(1)
    }
}

rmSync(releaseDir, { recursive: true, force: true })
mkdirSync(releaseDir, { recursive: true })

type Release = { name: string, version: string, tag: string, file: string }
const releases: Release[] = []

for (const pkg of toPublish) {
    console.log(`\nPacking ${pkg.name}@${pkg.version}...`)
    // pnpm applies publishConfig and turns the catalog: versions into ranges, as pnpm publish does
    const result = spawnSync('pnpm', ['pack', '--pack-destination', releaseDir, '--json'],
                             { cwd: pkg.dir, stdio: ['ignore', 'pipe', 'inherit'], encoding: 'utf-8' })
    if (result.status !== 0) {
        console.error(`Failed to pack ${pkg.name}`)
        process.exit(1)
    }
    const file = (JSON.parse(result.stdout) as { filename: string }).filename.split('/').pop()!
    // a -beta prerelease publishes under the beta dist-tag, so `latest` always points at a stable version
    releases.push({ name: pkg.name, version: pkg.version, tag: pkg.version.includes('-beta.') ? 'beta' : 'latest', file })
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
