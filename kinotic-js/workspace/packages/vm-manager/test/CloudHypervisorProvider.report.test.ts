import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { existsSync, mkdirSync, renameSync, rmSync, symlinkSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { tmpdir } from 'node:os'
import type Docker from 'dockerode'
import type { ContainerCreateOptions } from 'dockerode'
import { Workload, WorkloadProcessEndType, WorkloadStatus, type WorkloadProcess } from '@kinotic-ai/management-api'
import { CloudHypervisorProvider } from '@/internal/api/providers/CloudHypervisorProvider'

const NO_SECRETS = {}
const COMMIT = 'a'.repeat(40)

// The daemon alone is a stub: the guest is a test writing to the directory the provider bound into it
describe('CloudHypervisorProvider process reports', () => {

    let baseDir: string
    let created: ContainerCreateOptions
    let recorded: Workload[]
    let provider: CloudHypervisorProvider

    beforeEach(() => {
        baseDir = join(tmpdir(), `clh-report-${crypto.randomUUID()}`)
        recorded = []
        provider = newProvider(recorded)
    })

    afterEach(async () => {
        await provider.destroy('wl-1')
        rmSync(baseDir, { recursive: true, force: true })
    })

    function newProvider(into: Workload[]): CloudHypervisorProvider {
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
        return new CloudHypervisorProvider(join(baseDir, 'state'), docker, join(baseDir, 'data'), join(baseDir, 'guest-secrets'), undefined, null,
                                           workload => into.push(structuredClone(workload)))
    }

    async function start(detached = true): Promise<void> {
        const workload = new Workload('api', `acme/api@sha256:${'0'.repeat(64)}`)
        workload.id = 'wl-1'
        workload.detached = detached
        await provider.start(workload, NO_SECRETS)
    }

    // Where the file the guest was told to write is on the host
    function hostFile(): string {
        const guestFile = created.Env!.find(entry => entry.startsWith('KINOTIC_STATUS_FILE='))!.split('=')[1]!
        const bind = created.HostConfig!.Binds!.find(candidate => candidate.split(':')[1] === dirname(guestFile))!
        expect(bind.split(':')[2]).toBe('rw')
        return guestFile.replace(dirname(guestFile), bind.split(':')[0]!)
    }

    function report(content: string): void {
        writeFileSync(`${hostFile()}.tmp`, content)
        renameSync(`${hostFile()}.tmp`, hostFile())
    }

    async function recordedProcess(matches: (process: WorkloadProcess) => boolean): Promise<WorkloadProcess> {
        const deadline = Date.now() + 5_000
        let ret: WorkloadProcess | null | undefined
        while (!ret && Date.now() < deadline) {
            await Bun.sleep(20)
            ret = recorded.map(workload => workload.process).find(process => process && matches(process))
        }
        expect(ret).toBeTruthy()
        return ret!
    }

    it('records each report of the guest on the workload, which stays running', async () => {
        await start()
        report(JSON.stringify({ commitSha: COMMIT, up: false, lastEnd: null, crashCount: 0 }))
        await recordedProcess(process => !process.up)

        report(JSON.stringify({ commitSha: COMMIT, up: false, lastEnd: { type: WorkloadProcessEndType.OUT_OF_MEMORY, exitCode: 137, message: 'loading the catalogue' }, crashCount: 4 }))
        const crashed = await recordedProcess(process => process.crashCount === 4)

        expect(crashed).toEqual({ commitSha: COMMIT, up: false, lastEnd: { type: WorkloadProcessEndType.OUT_OF_MEMORY, exitCode: 137, message: 'loading the catalogue' }, crashCount: 4 })
        expect(recorded.at(-1)!.status).toBe(WorkloadStatus.RUNNING)
    })

    it('follows the report of a VM a previous process started', async () => {
        await start()
        const file = hostFile()
        report(JSON.stringify({ commitSha: COMMIT, up: true, lastEnd: null, crashCount: 0 }))
        await recordedProcess(process => process.up)

        // the first provider still watches the file, so the second records apart from it
        recorded = []
        const second = newProvider(recorded)
        await second.recover()
        writeFileSync(file, JSON.stringify({ commitSha: COMMIT, up: false, lastEnd: { type: 'EXITED', exitCode: 1, message: null }, crashCount: 1 }))

        await recordedProcess(process => process.crashCount === 1)
        await second.destroy('wl-1')
    })

    it('reads nothing the guest writes but a report', async () => {
        await start()
        const secret = join(baseDir, 'host-secret.json')
        writeFileSync(secret, JSON.stringify({ commitSha: null, up: true, lastEnd: null, crashCount: 7 }))
        symlinkSync(secret, hostFile())
        await Bun.sleep(1_500)
        for (const content of ['not json', 'null', '{"up":"yes","crashCount":1}', '{"up":true,"crashCount":-1}',
                               `{"commitSha":"${'x'.repeat(40)}","up":true,"crashCount":1}`,
                               '{"up":true,"crashCount":1,"lastEnd":{"type":"BORED","exitCode":1,"message":null}}',
                               '{"up":true,"crashCount":1,"lastEnd":{"type":"EXITED","exitCode":999,"message":null}}',
                               `{"up":true,"crashCount":1,"lastEnd":{"type":"EXITED","exitCode":1,"message":"${'m'.repeat(501)}"}}`,
                               `{"up":true,"crashCount":1,"padding":"${'p'.repeat(10_000)}"}`]) {
            report(content)
            await Bun.sleep(1_200)
        }
        expect(recorded.every(workload => !workload.process)).toBe(true)

        // the guest is still followed after all of that
        report(JSON.stringify({ commitSha: null, up: true, lastEnd: null, crashCount: 0 }))
        await recordedProcess(process => process.up)
    }, 20_000)

    it('starts the next run without the report of the last, and leaves nothing behind once destroyed', async () => {
        await start()
        report(JSON.stringify({ commitSha: COMMIT, up: false, lastEnd: { type: 'EXITED', exitCode: 1, message: null }, crashCount: 9 }))
        await recordedProcess(process => process.crashCount === 9)
        const directory = dirname(hostFile())

        await start()
        expect((await provider.getWorkload('wl-1')).process).toBeNull()
        await provider.destroy('wl-1')
        expect(existsSync(directory)).toBe(false)
    })

    it('gives a foreground workload no place to report', async () => {
        mkdirSync(baseDir, { recursive: true })
        await start(false)
        expect(created.HostConfig!.Binds).toEqual([])
        expect(created.Env).toEqual([])
    })
})
