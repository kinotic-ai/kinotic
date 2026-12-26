import { describe, expect, it } from 'bun:test'
import { existsSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

// Resolution talks to Docker Hub; without a route to it the cases below would only test the network
const online = await fetch('https://auth.docker.io/token?service=registry.docker.io&scope=repository:library/alpine:pull')
    .then(r => r.ok).catch(() => false)
const itOnline = online ? it : it.skip
import { WorkloadFailureType, WorkloadStatus } from '@kinotic-ai/management-api'
import { ImagePullError } from '@/internal/api/ImagePullError'
import { Util } from '@/internal/api/Util'

describe('Util.mustPullBeforeStart', () => {

    it('pulls a floating reference every time', () => {
        expect(Util.mustPullBeforeStart('kinoticai/workload-runner')).toBeTrue()
        expect(Util.mustPullBeforeStart('kinoticai/workload-runner:latest')).toBeTrue()
        expect(Util.mustPullBeforeStart('registry.example.com:5000/kinoticai/workload-runner')).toBeTrue()
    })

    it('trusts the node copy of a pinned reference', () => {
        expect(Util.mustPullBeforeStart('ghcr.io/kinotic-test/helios-batch:0.7.3')).toBeFalse()
        expect(Util.mustPullBeforeStart('registry.example.com:5000/kinoticai/workload-runner:5.0.0')).toBeFalse()
        expect(Util.mustPullBeforeStart('kinoticai/workload-runner@sha256-cac052b36d5471426b5b5e4bff14b57ff72de325b19dad5a84dfb58f51070ed0')).toBeFalse()
    })
})

describe('Util.pinImageReference', () => {

    itOnline('pins a floating tag to the digest the registry serves', async () => {
        const pinned = await Util.pinImageReference('alpine')
        expect(pinned).toMatch(/^alpine@sha256:[0-9a-f]{64}$/)
        expect(await Util.pinImageReference('alpine:latest')).toBe(pinned)
    })

    itOnline('keeps the registry host of a non-Hub image', async () => {
        expect(await Util.pinImageReference('ghcr.io/actions/actions-runner:latest')).toMatch(/^ghcr\.io\/actions\/actions-runner@sha256:/)
    })

    it('returns a digest reference unchanged', async () => {
        const ref = 'kinoticai/workload-runner@sha256:b4dbb2d4e33fe01761e0c49a670f237a793b72e6cde1cbd0afa6ebe7958ba54a'
        expect(await Util.pinImageReference(ref)).toBe(ref)
    })
})

// Boot ids exist on Linux only; elsewhere a reboot is never detected
const itLinux = existsSync('/proc/sys/kernel/random/boot_id') ? it : it.skip

describe('Util.hostRebootedSince', () => {

    function withStateDir(test: (stateDir: string) => void): void {
        const stateDir = mkdtempSync(join(tmpdir(), 'vm-manager-boot-'))
        try {
            test(stateDir)
        } finally {
            rmSync(stateDir, { recursive: true, force: true })
        }
    }

    it('detects no reboot for a state directory that recorded none', () => {
        withStateDir(stateDir => expect(Util.hostRebootedSince(stateDir)).toBeFalse())
    })

    itLinux('detects no reboot within the boot that was recorded', () => {
        withStateDir(stateDir => {
            Util.recordHostBoot(stateDir)
            expect(Util.hostRebootedSince(stateDir)).toBeFalse()
        })
    })

    itLinux('detects a reboot when the directory was last supervised in another boot', () => {
        withStateDir(stateDir => {
            // what a vm-manager that ran before the host restarted leaves behind
            writeFileSync(join(stateDir, 'host-boot-id'), '00000000-0000-0000-0000-000000000000')
            expect(Util.hostRebootedSince(stateDir)).toBeTrue()

            Util.recordHostBoot(stateDir)
            expect(Util.hostRebootedSince(stateDir)).toBeFalse()
        })
    })
})

describe('Util.startFailure', () => {

    it('names an image that could not be pulled', () => {
        expect(Util.startFailure(new ImagePullError(new Error('manifest unknown'))))
            .toEqual({ type: WorkloadFailureType.IMAGE_PULL, message: 'manifest unknown' })
    })

    it('names any other error a refused start', () => {
        expect(Util.startFailure(new Error('no space left on device')))
            .toEqual({ type: WorkloadFailureType.START_REFUSED, message: 'no space left on device' })
    })
})

describe('Util.exitFailure', () => {

    it('names a failed run an exit of its process', () => {
        expect(Util.exitFailure(WorkloadStatus.FAILED)).toEqual({ type: WorkloadFailureType.EXITED, message: null })
    })

    it('gives a run that did not fail no failure', () => {
        expect(Util.exitFailure(WorkloadStatus.STOPPED)).toBeNull()
    })
})
