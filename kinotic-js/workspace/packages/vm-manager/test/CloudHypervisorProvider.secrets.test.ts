import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { existsSync, readdirSync, readFileSync, rmSync, statfsSync, statSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { dirname, join } from 'node:path'
import type Docker from 'dockerode'
import type { ContainerCreateOptions } from 'dockerode'
import { Workload } from '@kinotic-ai/management-api'
import { CloudHypervisorProvider } from '@/internal/api/providers/CloudHypervisorProvider'

const TMPFS_MAGIC = 0x01021994
const SHM = '/dev/shm'
const memoryBacked = existsSync(SHM) && statfsSync(SHM).type === TMPFS_MAGIC
const SECRETS = { KINOTIC_CLIENT_SECRET: 's3cret-value', GIT_TOKEN: 'another-value' }

// The daemon alone is a stub; the secrets are kept on a memory-backed filesystem, which Linux has at /dev/shm
describe.skipIf(!memoryBacked)('CloudHypervisorProvider secrets', () => {

    let baseDir: string
    let secretsDir: string
    let created: ContainerCreateOptions
    let provider: CloudHypervisorProvider

    beforeEach(() => {
        baseDir = join(tmpdir(), `clh-secrets-${crypto.randomUUID()}`)
        secretsDir = join(SHM, `clh-secrets-${crypto.randomUUID()}`)
        provider = newProvider(secretsDir)
    })

    afterEach(async () => {
        await provider.destroy('wl-1')
        rmSync(baseDir, { recursive: true, force: true })
        rmSync(secretsDir, { recursive: true, force: true })
    })

    function newProvider(guestSecretsDir: string): CloudHypervisorProvider {
        const container = {
            start: async () => {},
            remove: async () => {},
            wait: () => new Promise<never>(() => {}),
            inspect: async () => ({ Id: 'c'.repeat(64), LogPath: '/dev/null', State: { Running: true, ExitCode: 0 } }),
        }
        const docker = {
            listImages: async () => [{}],
            getContainer: () => container,
            createContainer: async (options: ContainerCreateOptions) => {
                created = options
                return container
            },
        } as unknown as Docker
        return new CloudHypervisorProvider(join(baseDir, 'state'), docker, join(baseDir, 'data'), guestSecretsDir)
    }

    function workload(): Workload {
        const ret = new Workload('api', `acme/api@sha256:${'0'.repeat(64)}`)
        ret.id = 'wl-1'
        ret.detached = false
        ret.environment = { PLAIN: 'visible' }
        // what the server's record of the workload holds of its secrets
        ret.secrets = { KINOTIC_CLIENT_SECRET: '<redacted>', GIT_TOKEN: '<redacted>' }
        return ret
    }

    // Where the file the guest was told to read is on the host
    function hostFile(): string {
        const guestFile = created.Env!.find(entry => entry.startsWith('KINOTIC_SECRETS_FILE='))!.split('=')[1]!
        const bind = created.HostConfig!.Binds!.find(candidate => candidate.split(':')[1] === dirname(guestFile))!
        expect(bind.split(':')[2]).toBe('rw')
        return guestFile.replace(dirname(guestFile), bind.split(':')[0]!)
    }

    function everyFileUnder(dir: string): string[] {
        return readdirSync(dir, { recursive: true, withFileTypes: true })
            .filter(entry => entry.isFile())
            .map(entry => join(entry.parentPath, entry.name))
    }

    it('gives the guest its secrets in a file held in memory, and none of them in its environment', async () => {
        await provider.start(workload(), SECRETS)

        expect(JSON.parse(readFileSync(hostFile(), 'utf-8'))).toEqual(SECRETS)
        expect(hostFile().startsWith(secretsDir)).toBe(true)
        expect(created.Env).toContain('PLAIN=visible')
        expect(JSON.stringify(created)).not.toContain('s3cret-value')
        expect(JSON.stringify(created)).not.toContain('another-value')
    })

    it('writes no secret to the disk the node keeps its state on', async () => {
        await provider.start(workload(), SECRETS)

        const written = everyFileUnder(baseDir).map(file => readFileSync(file, 'utf-8')).join('\n')
        expect(written).toContain('wl-1')
        expect(written).not.toContain('s3cret-value')
        expect(written).not.toContain('another-value')
    })

    it('lets only its own user into the directory the copies are kept in', async () => {
        await provider.start(workload(), SECRETS)

        expect(statSync(secretsDir).mode & 0o777).toBe(0o700)
    })

    it('gives each start a fresh copy, and removes it with the workload', async () => {
        await provider.start(workload(), SECRETS)
        const file = hostFile()
        rmSync(file)

        await provider.start(workload(), SECRETS)
        expect(JSON.parse(readFileSync(file, 'utf-8'))).toEqual(SECRETS)

        await provider.destroy('wl-1')
        expect(existsSync(dirname(file))).toBe(false)
    })

    it('gives a workload without secrets no file to read', async () => {
        await provider.start(workload(), {})

        expect(created.HostConfig!.Binds).toEqual([])
        expect(created.Env).toEqual(['PLAIN=visible'])
        expect(existsSync(join(secretsDir, 'wl-1'))).toBe(false)
    })

    it.skipIf(statfsSync(tmpdir()).type === TMPFS_MAGIC)('refuses to start a workload whose secrets it would keep on a disk', async () => {
        const onDisk = newProvider(join(baseDir, 'guest-secrets'))

        await expect(onDisk.start(workload(), SECRETS)).rejects.toThrow('not on a memory-backed filesystem')
        expect(everyFileUnder(baseDir).map(file => readFileSync(file, 'utf-8')).join('\n')).not.toContain('s3cret-value')
    })
})
