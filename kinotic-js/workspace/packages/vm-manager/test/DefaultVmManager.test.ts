import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { existsSync, mkdirSync, mkdtempSync, readdirSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { Workload, WorkloadFailureType, WorkloadProcessEndType, WorkloadStatus, type WorkloadFailure, type WorkloadProcess } from '@kinotic-ai/management-api'
import type { VmNodeOrchestrationServiceProxy, WorkloadStatusReport } from '@kinotic-ai/system-api'
import { DefaultVmManager } from '@/internal/api/DefaultVmManager'
import type { IVmProvider } from '@/internal/api/providers/IVmProvider'
import { InMemoryWorkloadSecretRepository } from '@/internal/api/storage/InMemoryWorkloadSecretRepository'
import { CheckoutRepository } from '@/internal/api/storage/CheckoutRepository'

// A provider whose VMs are records alone, which passes on every status it records as the real ones do
class RecordingProvider {
    readonly held = new Map<string, Workload>()
    readonly starts: string[] = []
    readonly startedWith: Record<string, string>[] = []
    readonly stops: string[] = []
    failStop = false
    // what a start waits on before its VM is up, as a real one waits on its image
    imagePulled: Promise<void> = Promise.resolve()
    onStatusChanged: (workload: Workload) => void = () => {}

    async start(workload: Workload, secrets: Record<string, string>): Promise<Workload> {
        this.held.set(workload.id!, workload)
        this.record(workload, WorkloadStatus.STARTING, null, null)
        await this.imagePulled
        this.starts.push(workload.id!)
        this.startedWith.push(secrets)
        this.record(workload, WorkloadStatus.RUNNING, null, null)
        return workload
    }

    end(id: string, status: WorkloadStatus, exitCode: number | null, failure: WorkloadFailure | null): void {
        this.record(this.held.get(id)!, status, exitCode, failure)
    }

    reportProcess(id: string, process: WorkloadProcess): void {
        const workload = this.held.get(id)!
        workload.process = process
        this.onStatusChanged(workload)
    }

    async stop(id: string): Promise<void> {
        this.stops.push(id)
        if (this.failStop) {
            throw new Error('the runtime is not answering')
        }
        const workload = this.held.get(id)!
        if (workload.status !== WorkloadStatus.STOPPED && workload.status !== WorkloadStatus.FAILED) {
            this.record(workload, WorkloadStatus.STOPPED, 0, null)
        }
    }

    async destroy(id: string): Promise<void> {
        this.held.delete(id)
    }

    async awaitExit(id: string): Promise<Workload> {
        return this.held.get(id)!
    }

    async getWorkload(id: string): Promise<Workload> {
        return this.held.get(id)!
    }

    async listWorkloads(): Promise<Workload[]> {
        return [...this.held.values()]
    }

    async listTelemetryTargets(): Promise<[]> {
        return []
    }

    private record(workload: Workload, status: WorkloadStatus, exitCode: number | null, failure: WorkloadFailure | null): void {
        Object.assign(workload, { status, exitCode, failure, updated: new Date().toISOString() })
        this.onStatusChanged(workload)
    }
}

describe('DefaultVmManager', () => {

    const exited: WorkloadFailure = { type: WorkloadFailureType.EXITED, message: null }
    let provider: RecordingProvider
    let dataDir: string
    let unused: string[]
    let askedAbout: string[]
    let assigned: Workload[]
    let reports: WorkloadStatusReport[]
    let rejectReports: boolean
    let secrets: InMemoryWorkloadSecretRepository
    let manager: DefaultVmManager

    beforeEach(() => {
        dataDir = mkdtempSync(join(tmpdir(), 'vm-manager-'))
        unused = []
        askedAbout = []
        provider = new RecordingProvider()
        assigned = []
        reports = []
        rejectReports = false
        secrets = new InMemoryWorkloadSecretRepository()
        const server = {
            findAssignedWorkloads: async () => structuredClone(assigned),
            findUnusedCheckouts: async (hostDirs: string[]) => {
                askedAbout.push(...hostDirs)
                return hostDirs.filter(hostDir => unused.includes(hostDir))
            },
            reportWorkloadStatus: async (reported: WorkloadStatusReport[]) => {
                if (rejectReports) {
                    throw new Error('the server is gone')
                }
                reports.push(...reported)
            },
        } as unknown as VmNodeOrchestrationServiceProxy
        manager = new DefaultVmManager('node-1', provider as unknown as IVmProvider, server, secrets, new CheckoutRepository(dataDir))
        provider.onStatusChanged = workload => manager.onStatusChanged(workload)
    })

    // clears the restart timers a test leaves behind
    afterEach(async () => {
        await manager.endAll(10)
        rmSync(dataDir, { recursive: true, force: true })
    })

    function checkout(organizationId: string, projectId: string): string {
        const ret = join(dataDir, 'projects', organizationId, projectId)
        mkdirSync(ret, { recursive: true })
        writeFileSync(join(ret, 'package.json'), '{}')
        return ret
    }

    it('deletes the checkouts of projects that are no longer on the node, and what an earlier removal left', async () => {
        const kept = checkout('acme', 'shop')
        const left = checkout('acme', 'blog')
        unused = [left]
        mkdirSync(join(dataDir, 'removed-projects', 'half-deleted'), { recursive: true })

        await manager.requestPass()

        expect(existsSync(left)).toBe(false)
        expect(existsSync(join(kept, 'package.json'))).toBe(true)
        await until(() => !existsSync(join(dataDir, 'removed-projects')))
        expect(readdirSync(dataDir)).toEqual(['projects'])
    })

    it('keeps the checkout a workload still mounts, and does not ask about it', async () => {
        const mounted = checkout('acme', 'shop')
        const other = checkout('acme', 'blog')
        unused = [mounted, other]
        assign('w1').volumeMounts = [{ hostPath: mounted, guestPath: '/workspace', readOnly: true }]

        await manager.requestPass()

        expect(askedAbout).toEqual([other])
        expect(existsSync(mounted)).toBe(true)
        expect(existsSync(other)).toBe(false)
    })

    function assign(id: string, detached = true): Workload {
        const workload = new Workload('api', 'acme/api:1.0')
        Object.assign(workload, { id, detached, status: WorkloadStatus.STARTING })
        assigned.push(workload)
        return workload
    }

    async function running(id: string, detached = true): Promise<Workload> {
        const workload = assign(id, detached)
        await manager.requestPass()
        await until(() => reports.some(report => report.workloadId === id && report.status === WorkloadStatus.RUNNING))
        workload.status = WorkloadStatus.RUNNING
        reports.length = 0
        return workload
    }

    async function until(condition: () => boolean): Promise<void> {
        const deadline = Date.now() + 2_000
        while (!condition() && Date.now() < deadline) {
            await Bun.sleep(5)
        }
        expect(condition()).toBe(true)
    }

    async function restartWaitOf(id: string): Promise<number> {
        await until(() => reports.some(report => report.status === WorkloadStatus.RESTARTING))
        const report = reports.find(candidate => candidate.workloadId === id && candidate.status === WorkloadStatus.RESTARTING)!
        return report.restartAt! - report.updated
    }

    it('runs what is assigned to the node and removes what no longer is', async () => {
        await running('wl-1')
        expect(provider.starts).toEqual(['wl-1'])

        assigned = []
        await manager.requestPass()

        expect(provider.stops).toEqual(['wl-1'])
        expect(provider.held.size).toBe(0)
    })

    it('removes a workload unassigned while it starts once its start has settled', async () => {
        const pull = Promise.withResolvers<void>()
        provider.imagePulled = pull.promise
        assign('wl-1')
        await manager.requestPass()

        assigned = []
        await manager.requestPass()
        // removed now, the guest the start brings up would be one the node does not know of
        expect([...provider.held.keys()]).toEqual(['wl-1'])

        pull.resolve()
        await until(() => provider.starts.length === 1)
        await manager.requestPass()
        expect(provider.stops).toEqual(['wl-1'])
        expect(provider.held.size).toBe(0)
    })

    // The record of a workload names its secrets and masks their values, as the server saves it
    function assignWithSecrets(id: string, detached = true): Workload {
        const workload = assign(id, detached)
        workload.secrets = { TOKEN: '<redacted>' }
        return workload
    }

    it('starts a workload with the secrets it was handed, and again with them when its run ends', async () => {
        await manager.holdSecrets('wl-1', { TOKEN: 's3cret' })
        assignWithSecrets('wl-1')
        await manager.requestPass()
        await until(() => provider.starts.length === 1)

        provider.end('wl-1', WorkloadStatus.FAILED, null, { type: WorkloadFailureType.NODE_LOST, message: null })
        await until(() => provider.starts.length === 2)

        expect(provider.startedWith).toEqual([{ TOKEN: 's3cret' }, { TOKEN: 's3cret' }])
        expect(reports.some(report => report.status === WorkloadStatus.FAILED)).toBe(false)
    })

    it('hands back a detached workload whose secrets it does not hold, without starting it', async () => {
        assignWithSecrets('wl-1')
        await manager.requestPass()

        expect(provider.starts).toEqual([])
        expect(reports).toHaveLength(1)
        expect(reports[0]).toMatchObject({ workloadId: 'wl-1', status: WorkloadStatus.FAILED,
                                           failure: { type: WorkloadFailureType.NODE_LOST } })
    })

    it('hands back a running workload whose secrets it no longer holds, and removes its VM', async () => {
        await manager.holdSecrets('wl-1', { TOKEN: 's3cret' })
        assignWithSecrets('wl-1')
        await manager.requestPass()
        await until(() => reports.some(report => report.status === WorkloadStatus.RUNNING))
        reports.length = 0

        secrets.delete('wl-1')
        await manager.requestPass()

        // the loss is reported ahead of the stop that removing the VM makes, so it is the outcome the server keeps
        expect(reports[0]).toMatchObject({ workloadId: 'wl-1', status: WorkloadStatus.FAILED,
                                           failure: { type: WorkloadFailureType.NODE_LOST } })
        expect(provider.stops).toEqual(['wl-1'])
        expect(provider.held.size).toBe(0)
    })

    it('keeps a workload it cannot hand back, and hands it back on a later pass', async () => {
        assignWithSecrets('wl-1')
        rejectReports = true
        await manager.requestPass()
        expect(provider.starts).toEqual([])

        rejectReports = false
        await manager.requestPass()
        expect(reports[0]).toMatchObject({ status: WorkloadStatus.FAILED, failure: { type: WorkloadFailureType.NODE_LOST } })
    })

    it('forgets the secrets of a foreground workload once its VM has started, and lets it run', async () => {
        await manager.holdSecrets('wl-1', { TOKEN: 's3cret' })
        assignWithSecrets('wl-1', false)
        await manager.requestPass()
        await until(() => provider.starts.length === 1)
        await until(() => secrets.find('wl-1') === null)

        assigned[0]!.status = WorkloadStatus.RUNNING
        await manager.requestPass()

        expect(provider.startedWith).toEqual([{ TOKEN: 's3cret' }])
        expect(reports.some(report => report.status === WorkloadStatus.FAILED)).toBe(false)
        expect(provider.held.size).toBe(1)
    })

    it('forgets the secrets of a workload that is no longer assigned', async () => {
        await manager.holdSecrets('wl-1', { TOKEN: 's3cret' })
        assignWithSecrets('wl-1')
        await manager.requestPass()
        await until(() => provider.starts.length === 1)

        assigned = []
        await manager.requestPass()

        expect(secrets.find('wl-1')).toBeNull()
    })

    it('waits ten seconds to start a run that exited again', async () => {
        await running('wl-1')

        provider.end('wl-1', WorkloadStatus.FAILED, 1, exited)

        expect(await restartWaitOf('wl-1')).toBeWithin(9_900, 10_100)
        await manager.requestPass()
        expect(provider.starts).toEqual(['wl-1'])
    })

    it('passes on what the guest reports of its process, on the change and on every heartbeat', async () => {
        await running('wl-1')
        const process = { commitSha: 'a'.repeat(40), up: false, lastEnd: { type: WorkloadProcessEndType.EXITED, exitCode: 1, message: 'error: refused' }, crashCount: 6 }

        provider.reportProcess('wl-1', process)

        expect(reports.map(report => [report.status, report.process])).toEqual([[WorkloadStatus.RUNNING, process]])
        expect((await manager.statusReports()).map(report => report.process)).toEqual([process])
        // however often the process crashed, its VM is up and stays
        await manager.requestPass()
        expect(provider.stops).toEqual([])
    })

    it('starts a run lost with the node again at once, counting from a state file without a count', async () => {
        await running('wl-1')
        delete (provider.held.get('wl-1') as Partial<Workload>).restartCount

        provider.end('wl-1', WorkloadStatus.FAILED, null, { type: WorkloadFailureType.NODE_LOST, message: 'The host restarted' })

        await until(() => provider.starts.length === 2)
        await until(() => reports.some(report => report.status === WorkloadStatus.RUNNING))
        expect(reports.find(report => report.status === WorkloadStatus.RUNNING)!.restartCount).toBe(1)
    })

    it('reports the end of a foreground run and does not start it again', async () => {
        await running('wl-1', false)

        provider.end('wl-1', WorkloadStatus.FAILED, 1, exited)
        await manager.requestPass()

        expect(reports.map(report => report.status)).toEqual([WorkloadStatus.FAILED])
        expect(provider.starts).toEqual(['wl-1'])
    })

    it('reports a waiting workload stopped only once its guest is', async () => {
        const workload = await running('wl-1')
        provider.end('wl-1', WorkloadStatus.FAILED, null, { type: WorkloadFailureType.START_REFUSED, message: 'inspect timed out' })
        await restartWaitOf('wl-1')
        reports.length = 0

        workload.status = WorkloadStatus.STOPPING
        provider.failStop = true
        await manager.requestPass()
        expect(provider.stops).toEqual(['wl-1'])
        expect(reports).toEqual([])
        expect(await manager.statusReports()).toEqual([])

        provider.failStop = false
        await manager.requestPass()
        expect(provider.stops).toEqual(['wl-1', 'wl-1'])
        expect(reports.map(report => report.status)).toEqual([WorkloadStatus.STOPPED])
    })

    it('leaves nothing on the node at shutdown when the server is gone, and starts nothing after it', async () => {
        await running('wl-1')
        rejectReports = true

        await manager.endAll(1_000)

        expect(provider.stops).toEqual(['wl-1'])
        expect(provider.held.size).toBe(0)
        await manager.requestPass()
        expect(provider.starts).toEqual(['wl-1'])
    })
})
