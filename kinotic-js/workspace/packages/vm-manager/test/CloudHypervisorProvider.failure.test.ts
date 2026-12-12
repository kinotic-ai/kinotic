import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { rmSync } from 'node:fs'
import { join } from 'node:path'
import { tmpdir } from 'node:os'
import type Docker from 'dockerode'
import { Workload, WorkloadFailureType, WorkloadStatus } from '@kinotic-ai/management-api'
import { CloudHypervisorProvider } from '@/internal/api/providers/CloudHypervisorProvider'

// The start fails at its first Docker call, the image lookup, so the cleanup that follows finds no
// container; a stop that reaches Docker fails the test
const PULL_FAILURE = new Error('pull access denied for acme/api')
const docker = {
    listImages: () => { throw PULL_FAILURE },
    getContainer: () => ({
        remove: async () => { throw Object.assign(new Error('no such container'), { statusCode: 404 }) },
        stop: async () => { throw new Error('docker was asked to stop a run that had ended') },
        inspect: async () => { throw new Error('docker was asked to stop a run that had ended') },
    }),
} as unknown as Docker

describe('CloudHypervisorProvider failures', () => {

    let baseDir: string
    let provider: CloudHypervisorProvider

    beforeEach(() => {
        baseDir = join(tmpdir(), `clh-failure-${crypto.randomUUID()}`)
        provider = new CloudHypervisorProvider(join(baseDir, 'state'), docker, join(baseDir, 'data'))
    })

    afterEach(() => {
        rmSync(baseDir, { recursive: true, force: true })
    })

    function workload(id: string): Workload {
        const w = new Workload('runtime', 'acme/api:1.0')
        w.id = id
        return w
    }

    it('records a start whose image cannot be pulled as an image pull failure', async () => {
        await expect(provider.start(workload('wl-pull'))).rejects.toThrow(PULL_FAILURE.message)

        const failed = await provider.getWorkload('wl-pull')
        expect(failed.status).toBe(WorkloadStatus.FAILED)
        expect(failed.exitCode).toBeNull()
        expect(failed.failure).toEqual({ type: WorkloadFailureType.IMAGE_PULL, message: PULL_FAILURE.message })
    })

    it('records a start the node refuses before the image as a refused start', async () => {
        const refused = workload('wl-refused')
        refused.volumeMounts = [{ hostPath: '/etc', guestPath: '/workspace' }]
        await expect(provider.start(refused)).rejects.toThrow('must be an absolute path inside the workload data directory')

        const failed = await provider.getWorkload('wl-refused')
        expect(failed.status).toBe(WorkloadStatus.FAILED)
        expect(failed.failure?.type).toBe(WorkloadFailureType.START_REFUSED)
        expect(failed.failure?.message).toContain('/etc')
    })

    it('stops a run that has already ended without changing its outcome', async () => {
        await expect(provider.start(workload('wl-ended'))).rejects.toThrow(PULL_FAILURE.message)

        await provider.stop('wl-ended')

        const ended = await provider.getWorkload('wl-ended')
        expect(ended.status).toBe(WorkloadStatus.FAILED)
        expect(ended.failure?.type).toBe(WorkloadFailureType.IMAGE_PULL)
    })
})
