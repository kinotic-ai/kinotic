import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { rmSync } from 'node:fs'
import { join } from 'node:path'
import { tmpdir } from 'node:os'
import type Docker from 'dockerode'
import { Workload, WorkloadFailureType, WorkloadStatus } from '@kinotic-ai/management-api'
import { CloudHypervisorProvider } from '@/internal/api/providers/CloudHypervisorProvider'

const NO_SECRETS = {}

// The start fails at its first Docker call, the image lookup, so neither the cleanup that follows nor
// a later stop finds a container
const PULL_FAILURE = new Error('pull access denied for acme/api')
const docker = {
    listImages: () => { throw PULL_FAILURE },
    getContainer: () => ({
        remove: async () => { throw Object.assign(new Error('no such container'), { statusCode: 404 }) },
        stop: async () => { throw Object.assign(new Error('no such container'), { statusCode: 404 }) },
        inspect: async () => { throw new Error('docker was asked to inspect a run that had ended') },
    }),
} as unknown as Docker

describe('CloudHypervisorProvider failures', () => {

    let baseDir: string
    let provider: CloudHypervisorProvider

    beforeEach(() => {
        baseDir = join(tmpdir(), `clh-failure-${crypto.randomUUID()}`)
        provider = new CloudHypervisorProvider(join(baseDir, 'state'), docker, join(baseDir, 'data'), join(baseDir, 'guest-secrets'))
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
        await expect(provider.start(workload('wl-pull'), NO_SECRETS)).rejects.toThrow(PULL_FAILURE.message)

        const failed = await provider.getWorkload('wl-pull')
        expect(failed.status).toBe(WorkloadStatus.FAILED)
        expect(failed.exitCode).toBeNull()
        expect(failed.failure).toEqual({ type: WorkloadFailureType.IMAGE_PULL, message: PULL_FAILURE.message })
    })

    it('records a start the node refuses before the image as a refused start', async () => {
        const refused = workload('wl-refused')
        refused.volumeMounts = [{ hostPath: '/etc', guestPath: '/workspace' }]
        await expect(provider.start(refused, NO_SECRETS)).rejects.toThrow('must be an absolute path inside the workload data directory')

        const failed = await provider.getWorkload('wl-refused')
        expect(failed.status).toBe(WorkloadStatus.FAILED)
        expect(failed.failure?.type).toBe(WorkloadFailureType.START_REFUSED)
        expect(failed.failure?.message).toContain('/etc')
    })

    it('stops a run that has already ended without changing its outcome', async () => {
        await expect(provider.start(workload('wl-ended'), NO_SECRETS)).rejects.toThrow(PULL_FAILURE.message)

        await provider.stop('wl-ended')

        const ended = await provider.getWorkload('wl-ended')
        expect(ended.status).toBe(WorkloadStatus.FAILED)
        expect(ended.failure?.type).toBe(WorkloadFailureType.IMAGE_PULL)
    })

    it('stops the guest of a failed start that could not be removed', async () => {
        // The guest boots, the inspection after it fails, and the cleanup that follows cannot
        // remove the container, so the guest is still up when the run is recorded FAILED
        const stopped: string[] = []
        let removals = 0
        const leftover = {
            listImages: async () => [{}],
            createContainer: async () => ({
                start: async () => {},
                inspect: async () => { throw new Error('inspect timed out') },
            }),
            getContainer: (id: string) => ({
                remove: async () => {
                    removals++
                    throw removals === 1
                        ? Object.assign(new Error('no such container'), { statusCode: 404 })
                        : Object.assign(new Error('removal of container in progress'), { statusCode: 409 })
                },
                stop: async () => { stopped.push(id) },
            }),
        } as unknown as Docker
        provider = new CloudHypervisorProvider(join(baseDir, 'state-leftover'), leftover, join(baseDir, 'data'), join(baseDir, 'guest-secrets'))

        await expect(provider.start(workload('wl-leftover'), NO_SECRETS)).rejects.toThrow('inspect timed out')
        await provider.stop('wl-leftover')

        expect(stopped).toEqual(['wl-leftover'])
        const failed = await provider.getWorkload('wl-leftover')
        expect(failed.status).toBe(WorkloadStatus.FAILED)
        expect(failed.failure).toEqual({ type: WorkloadFailureType.START_REFUSED, message: 'inspect timed out' })
    })
})
