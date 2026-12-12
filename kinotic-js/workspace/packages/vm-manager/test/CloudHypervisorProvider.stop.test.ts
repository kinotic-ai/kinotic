import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { rmSync } from 'node:fs'
import { join } from 'node:path'
import { tmpdir } from 'node:os'
import type Docker from 'dockerode'
import { Workload, WorkloadStatus } from '@kinotic-ai/management-api'
import { CloudHypervisorProvider } from '@/internal/api/providers/CloudHypervisorProvider'

// The start fails at its first Docker call, and a stop that reaches Docker at all fails the test
const PULL_FAILURE = new Error('image not found')
const docker = {
    listImages: () => { throw PULL_FAILURE },
    getContainer: () => { throw new Error('docker was asked to stop a run that had ended') },
} as unknown as Docker

describe('CloudHypervisorProvider stop', () => {

    let baseDir: string
    let provider: CloudHypervisorProvider

    beforeEach(() => {
        baseDir = join(tmpdir(), `clh-stop-${crypto.randomUUID()}`)
        provider = new CloudHypervisorProvider(join(baseDir, 'state'), docker, join(baseDir, 'data'))
    })

    afterEach(() => {
        rmSync(baseDir, { recursive: true, force: true })
    })

    it('stops a run that has already ended without changing its outcome', async () => {
        const workload = new Workload('runtime', 'missing/image:1.0')
        workload.id = 'wl-ended'
        await expect(provider.start(workload)).rejects.toThrow(PULL_FAILURE.message)

        await provider.stop('wl-ended')

        const ended = await provider.getWorkload('wl-ended')
        expect(ended.status).toBe(WorkloadStatus.FAILED)
        expect(ended.exitCode).toBeNull()
    })
})
