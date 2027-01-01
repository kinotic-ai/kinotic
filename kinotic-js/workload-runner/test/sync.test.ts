import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { spawnSync } from 'node:child_process'
import { existsSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { tmpdir } from 'node:os'

const SYNC = join(import.meta.dir, '..', 'src', 'sync.ts')

/** Runs the sync entrypoint the way its workload does: as a process with an environment. */
function runSync(env: Record<string, string>): ReturnType<typeof spawnSync> {
    return spawnSync('bun', [SYNC], { env: { ...process.env, ...env }, encoding: 'utf-8' })
}

function git(cwd: string, ...args: string[]): string {
    const result = spawnSync('git', args, { cwd, encoding: 'utf-8' })
    if (result.status !== 0) {
        throw new Error(`git ${args.join(' ')} failed: ${result.stderr}`)
    }
    return result.stdout.trim()
}

describe('sync entrypoint', () => {

    let baseDir: string
    let originDir: string
    let seedDir: string
    let workspaceDir: string

    beforeEach(() => {
        baseDir = join(tmpdir(), `workload-runner-sync-${crypto.randomUUID()}`)
        originDir = join(baseDir, 'origin.git')
        seedDir = join(baseDir, 'seed')
        workspaceDir = join(baseDir, 'workspace')

        mkdirSync(originDir, { recursive: true })
        git(originDir, 'init', '--bare', '--initial-branch=main')
        // The file transport does not advertise arbitrary shas by default the way GitHub does
        git(originDir, 'config', 'uploadpack.allowAnySHA1InWant', 'true')

        mkdirSync(seedDir, { recursive: true })
        git(seedDir, 'init', '--initial-branch=main')
        git(seedDir, 'config', 'user.email', 'fixture@kinotic.test')
        git(seedDir, 'config', 'user.name', 'Fixture')
        writeFileSync(join(seedDir, 'package.json'), JSON.stringify({ name: 'fixture', version: '1.0.0' }))
        writeFileSync(join(seedDir, 'main.ts'), 'export const version = 1\n')
        git(seedDir, 'add', '.')
        git(seedDir, 'commit', '-m', 'initial')
        git(seedDir, 'push', `file://${originDir}`, 'main')
    })

    afterEach(() => {
        rmSync(baseDir, { recursive: true, force: true })
    })

    function commitChange(): string {
        writeFileSync(join(seedDir, 'main.ts'), 'export const version = 2\n')
        git(seedDir, 'add', '.')
        git(seedDir, 'commit', '-m', 'update')
        git(seedDir, 'push', `file://${originDir}`, 'main')
        return git(seedDir, 'rev-parse', 'HEAD')
    }

    it('mirrors the run into the node log directory when one is named', () => {
        const logDir = join(baseDir, 'logs')
        mkdirSync(logDir)

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: git(seedDir, 'rev-parse', 'HEAD'),
            KINOTIC_WORKSPACE_DIR: workspaceDir,
            KINOTIC_LOG_DIR: logDir,
            KINOTIC_LOG_MAX_SIZE_MB: '1',
            KINOTIC_LOG_MAX_FILES: '1',
        })

        expect(result.status).toBe(0)
        const content = readFileSync(join(logDir, 'workload.log'), 'utf-8')
        expect(content).toContain('[workload-runner] syncing')
        expect(content).toContain('FETCH_HEAD')      // git checkout's own report, forwarded from the child
        expect(content).toContain('[workload-runner] deployed')
    })

    it('checks out the requested commit and writes the sentinel last', () => {
        const sha = git(seedDir, 'rev-parse', 'HEAD')

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: sha,
            KINOTIC_WORKSPACE_DIR: workspaceDir,
        })

        expect(result.status).toBe(0)
        expect(readFileSync(join(workspaceDir, 'main.ts'), 'utf-8')).toContain('version = 1')
        expect(readFileSync(join(workspaceDir, '.kinotic', 'reload'), 'utf-8')).toBe(sha)
    }, 30_000)

    it('updates an existing checkout to a new commit', () => {
        const first = git(seedDir, 'rev-parse', 'HEAD')
        runSync({ GIT_CLONE_URL: `file://${originDir}`, GIT_REF: first, KINOTIC_WORKSPACE_DIR: workspaceDir })
        const second = commitChange()

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: second,
            KINOTIC_WORKSPACE_DIR: workspaceDir,
        })

        expect(result.status).toBe(0)
        expect(readFileSync(join(workspaceDir, 'main.ts'), 'utf-8')).toContain('version = 2')
        expect(readFileSync(join(workspaceDir, '.kinotic', 'reload'), 'utf-8')).toBe(second)
    }, 30_000)

    it('fails without touching the sentinel when the ref cannot be fetched', () => {
        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: '0123456789012345678901234567890123456789',
            KINOTIC_WORKSPACE_DIR: workspaceDir,
        })

        expect(result.status).not.toBe(0)
        expect(existsSync(join(workspaceDir, '.kinotic', 'reload'))).toBe(false)
    }, 30_000)

    it('runs kinotic sync with the machine identity, then reports the artifacts before the sentinel', () => {
        const sha = git(seedDir, 'rev-parse', 'HEAD')
        // Fake CLI records its invocation; the wiring under test is that sync spawns it with
        // the composed server URL, then reports the artifacts to the same server. Nothing
        // listens on the port, so the report fails and the sentinel stays unwritten: the run
        // never signals a reload for a commit the server does not know the artifacts of
        const fakeCli = join(baseDir, 'fake-cli.ts')
        writeFileSync(fakeCli, `import { appendFileSync } from 'node:fs'
                                appendFileSync('${join(baseDir, 'cli-invocations.log')}', process.argv.slice(2).join(' ') + '\\n')
                                console.log({ synced: true })`)

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: sha,
            KINOTIC_WORKSPACE_DIR: workspaceDir,
            KINOTIC_PROJECT_ID: 'proj-1',
            KINOTIC_CLI_BIN: fakeCli,
            KINOTIC_CLIENT_ID: 'machine-1',
            KINOTIC_CLIENT_SECRET: 'machine-secret',
            KINOTIC_SERVER_HOST: '127.0.0.1',
            KINOTIC_SERVER_PORT: '58503',
        })

        expect(readFileSync(join(baseDir, 'cli-invocations.log'), 'utf-8').trim())
            .toBe('sync --publish --server http://127.0.0.1:58503')
        // The CLI's output is forwarded in color, bun coloring an inspected object only when forced to
        expect(result.stdout).toMatch(/\x1b\[[0-9;]*msynced/)
        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('[workload-runner] sync failed')
        expect(existsSync(join(workspaceDir, '.kinotic', 'reload'))).toBe(false)
    }, 30_000)

    it('names the missing half when a client id arrives without its secret', () => {
        const sha = git(seedDir, 'rev-parse', 'HEAD')

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: sha,
            KINOTIC_WORKSPACE_DIR: workspaceDir,
            // the deployment injects the secret separately from the environment, so this is
            // the shape a workload gets when that injection is the part that broke
            KINOTIC_CLIENT_ID: 'machine-1',
            KINOTIC_SERVER_HOST: 'kinotic.example',
        })

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('KINOTIC_CLIENT_SECRET')
        expect(existsSync(join(workspaceDir, '.kinotic', 'reload'))).toBe(false)
    }, 30_000)

    it('fails without touching the sentinel when the entity sync fails', () => {
        const sha = git(seedDir, 'rev-parse', 'HEAD')
        const fakeCli = join(baseDir, 'failing-cli.ts')
        writeFileSync(fakeCli, 'process.exit(3)')

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: sha,
            KINOTIC_WORKSPACE_DIR: workspaceDir,
            KINOTIC_CLI_BIN: fakeCli,
            KINOTIC_CLIENT_ID: 'machine-1',
            KINOTIC_CLIENT_SECRET: 'machine-secret',
            KINOTIC_SERVER_HOST: 'kinotic.example',
        })

        expect(result.status).not.toBe(0)
        expect(existsSync(join(workspaceDir, '.kinotic', 'reload'))).toBe(false)
    }, 30_000)

    it('fails naming the package, before the sentinel, when an artifact is not named validly', () => {
        mkdirSync(join(seedDir, 'packages', 'ui', 'admin'), { recursive: true })
        writeFileSync(join(seedDir, 'packages', 'ui', 'admin', 'package.json'),
                      JSON.stringify({ name: '@acme/Admin_UI', scripts: { build: 'true' } }))
        git(seedDir, 'add', '.')
        git(seedDir, 'commit', '-m', 'add a badly named ui')
        git(seedDir, 'push', `file://${originDir}`, 'main')

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: git(seedDir, 'rev-parse', 'HEAD'),
            KINOTIC_WORKSPACE_DIR: workspaceDir,
        })

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('packages/ui/admin')
        expect(result.stderr).toContain('@acme/Admin_UI')
        expect(existsSync(join(workspaceDir, '.kinotic', 'reload'))).toBe(false)
    }, 30_000)

    /** Commits a UI package whose build script is the given shell command, and returns the commit. */
    function commitUi(name: string, build: string): string {
        const dir = join(seedDir, 'packages', 'ui', name)
        mkdirSync(dir, { recursive: true })
        writeFileSync(join(dir, 'package.json'), JSON.stringify({ name: `@fixture/${name}`, scripts: { build } }))
        git(seedDir, 'add', '.')
        git(seedDir, 'commit', '-m', `add ui ${name}`)
        git(seedDir, 'push', `file://${originDir}`, 'main')
        return git(seedDir, 'rev-parse', 'HEAD')
    }

    it('builds each UI with the server address under each build tool\'s prefix, before the sentinel', () => {
        // the build records what it was handed and writes the index the check looks for
        const handed = ['VITE_', 'PUBLIC_']
            .map(prefix => `$${prefix}KINOTIC_HOST $${prefix}KINOTIC_PORT $${prefix}KINOTIC_USE_SSL`)
            .join(',')
        const sha = commitUi('admin', `mkdir -p dist && echo "${handed}" > dist/env.txt && echo ok > dist/index.html`)

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: sha,
            KINOTIC_WORKSPACE_DIR: workspaceDir,
            KINOTIC_UI_SERVER_URL: 'https://api.kinotic.test',
        })

        expect(result.status).toBe(0)
        expect(readFileSync(join(workspaceDir, 'packages', 'ui', 'admin', 'dist', 'env.txt'), 'utf-8').trim().split(','))
            .toEqual(['api.kinotic.test 443 true', 'api.kinotic.test 443 true'])
        expect(readFileSync(join(workspaceDir, '.kinotic', 'reload'), 'utf-8')).toBe(sha)
    }, 30_000)

    it('fails naming the UI, before the sentinel, when a build leaves no dist/index.html', () => {
        const sha = commitUi('admin', 'mkdir -p dist && echo nothing > dist/other.txt')

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: sha,
            KINOTIC_WORKSPACE_DIR: workspaceDir,
        })

        expect(result.status).not.toBe(0)
        expect(result.stderr).toContain('packages/ui/admin')
        expect(existsSync(join(workspaceDir, '.kinotic', 'reload'))).toBe(false)
    }, 30_000)

    it('presents the token to the remote and names a failed fetch without it', async () => {
        const authorizations: string[] = []
        const server = Bun.serve({
            port: 0,
            fetch(request) {
                authorizations.push(request.headers.get('authorization') ?? '')
                return new Response('not a repository', { status: 404 })
            },
        })
        try {
            const child = Bun.spawn(['bun', SYNC], {
                env: {
                    ...process.env,
                    GIT_CLONE_URL: `http://127.0.0.1:${server.port}/fixture.git`,
                    GIT_REF: 'main',
                    GIT_TOKEN: 'ghs_fixture_token',
                    KINOTIC_WORKSPACE_DIR: workspaceDir,
                },
                stdout: 'pipe',
                stderr: 'pipe',
            })
            const [stdout, stderr] = await Promise.all([new Response(child.stdout).text(), new Response(child.stderr).text()])
            expect(await child.exited).not.toBe(0)

            const header = `basic ${Buffer.from('x-access-token:ghs_fixture_token').toString('base64')}`
            expect(authorizations).toContain(header)
            // the failed fetch is named without the credential it presented
            expect(stderr).toContain('git fetch --depth 1 origin main exited with')
            expect(stdout + stderr).not.toContain(header)
            expect(stdout + stderr).not.toContain('ghs_fixture_token')
        } finally {
            await server.stop(true)
        }
    }, 30_000)

    it('runs the project\'s install scripts without the token', () => {
        writeFileSync(join(seedDir, 'package.json'), JSON.stringify({
            name: 'fixture',
            version: '1.0.0',
            scripts: { postinstall: 'echo "token=$GIT_TOKEN" > postinstall.txt' },
        }))
        git(seedDir, 'add', '.')
        git(seedDir, 'commit', '-m', 'postinstall')
        git(seedDir, 'push', `file://${originDir}`, 'main')

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: git(seedDir, 'rev-parse', 'HEAD'),
            GIT_TOKEN: 'ghs_fixture_token',
            KINOTIC_WORKSPACE_DIR: workspaceDir,
        })

        expect(result.status).toBe(0)
        expect(readFileSync(join(workspaceDir, 'postinstall.txt'), 'utf-8').trim()).toBe('token=')
    }, 30_000)

    it('takes the token from the file the node names, which the project\'s install scripts cannot read', () => {
        writeFileSync(join(seedDir, 'package.json'), JSON.stringify({
            name: 'fixture',
            version: '1.0.0',
            scripts: { postinstall: 'echo "token=$GIT_TOKEN file=$(cat "$SECRETS_PATH" 2>/dev/null)" > postinstall.txt' },
        }))
        git(seedDir, 'add', '.')
        git(seedDir, 'commit', '-m', 'postinstall')
        git(seedDir, 'push', `file://${originDir}`, 'main')
        const secretsFile = join(baseDir, 'secrets.json')
        writeFileSync(secretsFile, JSON.stringify({ GIT_TOKEN: 'ghs_fixture_token' }))

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: git(seedDir, 'rev-parse', 'HEAD'),
            KINOTIC_SECRETS_FILE: secretsFile,
            SECRETS_PATH: secretsFile,
            KINOTIC_WORKSPACE_DIR: workspaceDir,
        })

        expect(result.status).toBe(0)
        expect(existsSync(secretsFile)).toBe(false)
        expect(readFileSync(join(workspaceDir, 'postinstall.txt'), 'utf-8').trim()).toBe('token= file=')
        expect(`${result.stdout}${result.stderr}`).not.toContain('ghs_fixture_token')
    }, 30_000)

    it('never persists the token into the shared checkout', () => {
        const sha = git(seedDir, 'rev-parse', 'HEAD')

        const result = runSync({
            GIT_CLONE_URL: `file://${originDir}`,
            GIT_REF: sha,
            GIT_TOKEN: 'ghs_fixture_token',
            KINOTIC_WORKSPACE_DIR: workspaceDir,
        })

        expect(result.status).toBe(0)
        const gitConfig = readFileSync(join(workspaceDir, '.git', 'config'), 'utf-8')
        expect(gitConfig).not.toContain('ghs_fixture_token')
        expect(gitConfig).not.toContain('extraheader')
    }, 30_000)
})
