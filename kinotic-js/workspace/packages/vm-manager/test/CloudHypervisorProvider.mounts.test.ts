import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { existsSync, mkdirSync, rmSync, symlinkSync } from 'node:fs'
import { join } from 'node:path'
import { tmpdir } from 'node:os'
import type Docker from 'dockerode'
import { Workload, WorkloadStatus } from '@kinotic-ai/management-api'
import { CloudHypervisorProvider } from '@/internal/api/providers/CloudHypervisorProvider'

const NO_SECRETS = {}

// Mount validation runs before the provider touches Docker, so a stub whose first call
// throws this sentinel both proves validation passed and stops the start there
const DOCKER_SENTINEL = new Error('reached docker')
const docker = { listImages: () => { throw DOCKER_SENTINEL } } as unknown as Docker

describe('CloudHypervisorProvider volume mount preparation', () => {

    let baseDir: string
    let provider: CloudHypervisorProvider

    beforeEach(() => {
        baseDir = join(tmpdir(), `clh-mounts-${crypto.randomUUID()}`)
        provider = new CloudHypervisorProvider(join(baseDir, 'state'), docker, join(baseDir, 'data'), join(baseDir, 'guest-secrets'))
    })

    afterEach(() => {
        rmSync(baseDir, { recursive: true, force: true })
    })

    function workload(hostPath: string, readOnly = false): Workload {
        const w = new Workload('checkout', 'oven/bun:latest')
        w.id = 'wl-1'
        w.volumeMounts = [{ hostPath, guestPath: '/workspace', readOnly }]
        return w
    }

    it('rejects a mount outside the workload data directory', async () => {
        const w = workload('/etc')

        await expect(provider.start(w, NO_SECRETS)).rejects.toThrow(/inside the workload data directory/)
        expect(w.status).toBe(WorkloadStatus.FAILED)
    })

    it('rejects a mount escaping the data directory through traversal', async () => {
        await expect(provider.start(workload(join(baseDir, 'data', '..', 'escaped')), NO_SECRETS))
            .rejects.toThrow(/inside the workload data directory/)
    })

    // a checkout a workload wrote can hold a symlink, which the provider would follow when it binds the mount
    it('rejects a writable mount reaching outside the data directory through a symlink', async () => {
        const outside = join(baseDir, 'outside')
        mkdirSync(outside, { recursive: true })
        mkdirSync(join(baseDir, 'data', 'projects'), { recursive: true })
        symlinkSync(outside, join(baseDir, 'data', 'projects', 'p1'))

        await expect(provider.start(workload(join(baseDir, 'data', 'projects', 'p1', 'nested')), NO_SECRETS))
            .rejects.toThrow(/outside the workload data directory/)
        expect(existsSync(join(outside, 'nested'))).toBe(false)
    })

    it('rejects a read-only mount that is a symlink out of the data directory', async () => {
        mkdirSync(join(baseDir, 'data', 'projects'), { recursive: true })
        symlinkSync('/etc', join(baseDir, 'data', 'projects', 'p1'))

        await expect(provider.start(workload(join(baseDir, 'data', 'projects', 'p1'), true), NO_SECRETS))
            .rejects.toThrow(/outside the workload data directory/)
    })

    it('rejects a relative mount path', async () => {
        await expect(provider.start(workload('projects/p1'), NO_SECRETS))
            .rejects.toThrow(/inside the workload data directory/)
    })

    it('rejects a mount of the data directory itself', async () => {
        await expect(provider.start(workload(join(baseDir, 'data')), NO_SECRETS))
            .rejects.toThrow(/inside the workload data directory/)
    })

    it('rejects a read-only mount of a directory that does not exist', async () => {
        await expect(provider.start(workload(join(baseDir, 'data', 'projects', 'p1'), true), NO_SECRETS))
            .rejects.toThrow(/does not exist on this node/)
    })

    it('creates a missing writable mount directory before starting', async () => {
        const hostPath = join(baseDir, 'data', 'projects', 'p1')

        await expect(provider.start(workload(hostPath), NO_SECRETS)).rejects.toThrow(DOCKER_SENTINEL.message)
        expect(existsSync(hostPath)).toBe(true)
    })

    // A node provisioned for this provider has project quotas; tmpdir does not, which is the
    // node that has lost them. Enforcement is the point of the cap, so the workload is refused
    it('refuses a workload whose cap the filesystem cannot enforce', async () => {
        const w = workload(join(baseDir, 'data', 'projects', 'p1'))
        w.volumeMounts[0]!.sizeLimitMb = 4096

        await expect(provider.start(w, NO_SECRETS)).rejects.toThrow(/not on an XFS filesystem mounted with prjquota/)
        expect(w.status).toBe(WorkloadStatus.FAILED)
    })

    it('accepts a read-only mount of an existing directory', async () => {
        const hostPath = join(baseDir, 'data', 'projects', 'p1')
        mkdirSync(hostPath, { recursive: true })

        await expect(provider.start(workload(hostPath, true), NO_SECRETS)).rejects.toThrow(DOCKER_SENTINEL.message)
    })
})
