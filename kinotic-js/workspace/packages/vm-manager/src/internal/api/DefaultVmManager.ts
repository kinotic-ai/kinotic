import type { IVmProvider } from '@/internal/api/providers/IVmProvider'
import type { IVmManager } from '@/api/IVmManager'
import type { CheckoutRepository } from '@/internal/api/storage/CheckoutRepository'
import type { AlloyManager } from '@/internal/api/telemetry/AlloyManager'
import type { IWorkloadSecretRepository } from '@/internal/api/storage/IWorkloadSecretRepository'
import { resolve } from 'node:path'
import { Publish, Scope } from '@kinotic-ai/core'
import { WorkloadFailureType, WorkloadStatus, type Workload } from '@kinotic-ai/management-api'
import type { VmNodeOrchestrationServiceProxy, WorkloadStatusReport } from '@kinotic-ai/system-api'

// Kubernetes' CrashLoopBackOff: a run that ended on its own waits 10s before the next start, doubling to 5 minutes
const CRASH_BACKOFF_INITIAL_MS = 10_000
const CRASH_BACKOFF_MAX_MS = 5 * 60_000
// A run lost with the node is no fault of the workload's, so the first loss starts it again at once
const LOSS_BACKOFF_INITIAL_MS = 5_000
const LOSS_BACKOFF_MAX_MS = 30_000
// A run that stayed up this long ends the streak of failures its backoff counts
const BACKOFF_RESET_AFTER_MS = 10 * 60_000
// The server hands a workload's secrets over before it records the workload as assigned, so secrets
// with no assigned workload are kept this long before they are taken for left over
const UNASSIGNED_SECRETS_GRACE_MS = 5 * 60_000
// How often the node looks for checkouts of projects it no longer has
const CHECKOUT_CHECK_INTERVAL_MS = 10 * 60_000

/** A restart the node has scheduled for a detached workload whose run ended. */
interface PendingRestart {
    restartAt: number
    timer: Timer
    /** Set once the backoff has elapsed, so the next pass starts the VM again. */
    due: boolean
}

/** The failures in a row a workload's backoff counts, and when its current run started. */
interface Streak {
    failures: number
    runningSince: number
}

/**
 * The node agent: runs the workloads the server has assigned to this node and nothing else.
 *
 * Each pass reads the node's assigned workloads from the server and makes the node match them:
 * a VM no longer assigned is stopped and removed, an assigned workload being stopped is stopped
 * and its end reported, and an assigned workload with no VM is started with the secrets the
 * server handed this node for it, which the node keeps for as long as the workload is assigned.
 * A detached workload is started again whenever its run ends, after a backoff that grows with
 * the failures in a row: Kubernetes' CrashLoopBackOff for a run that ended on its own or could
 * not start, and a short one for a run lost with the node. It goes on for as long as the workload
 * is assigned: whether a failing workload is worth running is the server's decision, made from
 * what this node reports. A workload whose secrets this node no longer holds is reported ended,
 * lost with its node, for whoever deployed it to deploy again.
 *
 * The {@link Scope} getter registers this service under the node's id, which is where the
 * orchestrator's nudge is addressed.
 */
// Published as 'VmManager', not the class name, so the address matches the orchestrator's
// VmManagerProxy: srv://<nodeId>@system-api~kinotic-ai.vm-manager.VmManager
@Publish('kinotic-ai.vm-manager', 'VmManager')
export class DefaultVmManager implements IVmManager {

    public readonly nodeId: string

    private readonly provider: IVmProvider
    private readonly nodeOrchestrator: VmNodeOrchestrationServiceProxy
    private readonly secrets: IWorkloadSecretRepository
    private readonly checkouts: CheckoutRepository
    private readonly alloyManager: AlloyManager | null

    private readonly restarts = new Map<string, PendingRestart>()
    private readonly streaks = new Map<string, Streak>()
    // Workloads this node is stopping on the server's word, whose end is reported rather than restarted
    private readonly stopping = new Set<string>()

    // Passes run one at a time; a request made while one runs queues a single pass after it
    private queuedPass: Promise<void> | null = null
    private lastPass: Promise<void> = Promise.resolve()
    // The starts a pass made and has not awaited, by workload id. A workload is removed only once its start
    // has settled, and endAll waits for them all before it lists what to stop
    private readonly starts = new Map<string, Promise<void>>()
    // When the checkouts were last looked over, and the removal of the unused ones while it runs
    private checkoutsCheckedAt = 0
    private removingCheckouts: Promise<void> | null = null
    // Set by endAll, after which no pass runs
    private ending = false

    @Scope
    get scope(): string {
        return this.nodeId
    }

    /**
     * @param provider the provider every workload on this node runs on, chosen by the node's
     *        configuration rather than by the workloads it is given
     * @param secrets where this node keeps the secrets of the workloads assigned to it
     * @param checkouts the project checkouts on this node, of which it keeps those its projects use
     */
    constructor(nodeId: string,
                provider: IVmProvider,
                nodeOrchestrator: VmNodeOrchestrationServiceProxy,
                secrets: IWorkloadSecretRepository,
                checkouts: CheckoutRepository,
                alloyManager: AlloyManager | null = null) {
        this.nodeId = nodeId
        this.provider = provider
        this.nodeOrchestrator = nodeOrchestrator
        this.secrets = secrets
        this.checkouts = checkouts
        this.alloyManager = alloyManager
    }

    async reconcile(): Promise<void> {
        console.log('[vm-manager] <- reconcile()')
        // answered at once: the pass can take as long as an image pull, and the server only asks for one
        void this.requestPass()
    }

    async holdSecrets(workloadId: string, secrets: Record<string, string>): Promise<void> {
        console.log(`[vm-manager] <- holdSecrets(${workloadId}) names=${Object.keys(secrets).join(',')}`)
        this.secrets.save(workloadId, secrets)
    }

    /**
     * Runs a pass after any already running, and resolves once it has. Requests made before that
     * pass starts share it. Once {@link endAll} has been called a request resolves at once.
     */
    requestPass(): Promise<void> {
        if (this.ending) {
            return Promise.resolve()
        }
        if (this.queuedPass === null) {
            this.queuedPass = this.lastPass.then(() => {
                this.queuedPass = null
                return this.pass()
            }).catch(error => console.error('Reconcile pass failed:', error))
            this.lastPass = this.queuedPass
        }
        return this.queuedPass
    }

    /**
     * Takes every status change the provider records. A detached workload's run that ended on
     * its own is handed to a pass, which schedules its restart and reports that; every other
     * change is reported as it is.
     */
    onStatusChanged(workload: Workload): void {
        if (this.restartsWhenEnded(workload) && DefaultVmManager.ended(workload.status)) {
            void this.requestPass()
        } else {
            this.report([this.reportOf(workload)])
        }
    }

    /**
     * The status of every workload this node holds, as the server is told it: a workload waiting
     * on its restart reports RESTARTING with when it starts again.
     */
    async statusReports(): Promise<WorkloadStatusReport[]> {
        return (await this.provider.listWorkloads())
            // an ended run is reported by the pass that schedules its restart, and that of a workload being
            // stopped by the pass that made sure no guest is left
            .filter(workload => this.restarts.has(workload.id!)
                                || !DefaultVmManager.ended(workload.status)
                                || !(this.restartsWhenEnded(workload) || this.stopping.has(workload.id!)))
            .map(workload => this.reportOf(workload))
    }

    /**
     * Stops every workload this node holds, reports each one's end, and removes it, leaving
     * nothing for a later vm-manager process to reattach to. From the call on the node runs no
     * more passes and starts nothing again.
     *
     * @param reportTimeoutMs how long a report may wait on a server that may already be gone
     */
    async endAll(reportTimeoutMs: number): Promise<void> {
        this.ending = true
        for (const id of [...this.restarts.keys()]) {
            this.cancelRestart(id)
        }
        // the pass under way and the starts it made finish first, so every VM they bring up is listed below
        await this.lastPass
        await Promise.allSettled(this.starts.values())
        for (const workload of await this.provider.listWorkloads()) {
            const id = workload.id!
            try {
                this.cancelRestart(id)
                this.stopping.add(id)
                if (!DefaultVmManager.ended(workload.status)) {
                    await this.provider.stop(id)
                }
                const reported = this.nodeOrchestrator.reportWorkloadStatus([this.reportOf(await this.provider.getWorkload(id))])
                    .catch(error => console.error(`Failed to report the end of workload ${id}:`, error))
                await Promise.race([reported, Bun.sleep(reportTimeoutMs)])
                await this.destroy(id)
                this.secrets.delete(id)
            } catch (error) {
                console.error(`Failed to end workload ${id}:`, error)
            }
        }
    }

    /**
     * Rebuilds the telemetry shipping pipeline from the workloads currently running on this
     * node, launching the shipper if it is not up yet. Every pass ends in a refresh; calling it
     * once at startup, after the provider has recovered, both resumes shipping for the recovered
     * workloads and pays the shipper's first-run cost off the path of the first start.
     */
    // Shipping must never fail a pass, so errors are logged and swallowed
    async refreshShipping(): Promise<void> {
        if (!this.alloyManager) {
            return
        }
        try {
            await this.alloyManager.applyTargets(await this.provider.listTelemetryTargets())
        } catch (error) {
            console.error('Failed to update telemetry shipping configuration:', error)
        }
    }

    private async pass(): Promise<void> {
        // a pass queued before endAll was called
        if (this.ending) {
            return
        }
        const assigned = await this.nodeOrchestrator.findAssignedWorkloads()
        const assignedById = new Map(assigned.map(workload => [workload.id!, workload]))
        const held = new Map((await this.provider.listWorkloads()).map(workload => [workload.id!, workload]))

        // Stops come first, so the room they free is there for the starts
        for (const [id, workload] of held) {
            // a start under way could bring its guest up after the removal, so a later pass removes it
            if (!assignedById.has(id) && !this.starts.has(id)) {
                await this.remove(workload)
                held.delete(id)
            }
        }
        for (const workload of assigned) {
            if (workload.status === WorkloadStatus.STOPPING) {
                await this.stopAssigned(workload, held.get(workload.id!))
            }
        }
        // Before the starts, so no VM is being given a checkout while this decides which are unused
        await this.removeUnusedCheckouts([...assigned, ...held.values()])
        for (const workload of assigned) {
            if (workload.status !== WorkloadStatus.STOPPING) {
                await this.runAssigned(workload, held.get(workload.id!))
            }
        }
        for (const id of this.secrets.findIdsSavedBefore(Date.now() - UNASSIGNED_SECRETS_GRACE_MS)) {
            if (!assignedById.has(id) && !this.starts.has(id)) {
                this.secrets.delete(id)
            }
        }
        await this.refreshShipping()
    }

    /**
     * Deletes the checkouts of projects that were deleted or moved to another node, looking every
     * {@link CHECKOUT_CHECK_INTERVAL_MS}. One a workload still mounts stays until that workload is gone.
     */
    // Disk left in use must never fail a pass, so errors are logged and the next look tries again
    private async removeUnusedCheckouts(workloads: Workload[]): Promise<void> {
        if (this.removingCheckouts !== null || Date.now() - this.checkoutsCheckedAt < CHECKOUT_CHECK_INTERVAL_MS) {
            return
        }
        this.checkoutsCheckedAt = Date.now()
        try {
            const mounted = new Set(workloads.flatMap(workload => workload.volumeMounts.map(mount => resolve(mount.hostPath))))
            const candidates = this.checkouts.findAll().filter(hostDir => !mounted.has(hostDir))
            const unused = candidates.length > 0 ? await this.nodeOrchestrator.findUnusedCheckouts(candidates) : []
            if (unused.length > 0) {
                console.log(`[vm-manager] removing the checkouts of projects no longer on this node: ${unused.join(', ')}`)
            }
            // not awaited, since deleting a checkout's files can take longer than a start should wait
            this.removingCheckouts = this.checkouts.removeAll(unused)
                .catch(error => console.error('Failed to remove unused checkouts:', error))
                .finally(() => { this.removingCheckouts = null })
        } catch (error) {
            console.error('Failed to look for unused checkouts:', error)
        }
    }

    // The server no longer has the workload open, so it holds the run's outcome and nothing of it stays on the node
    private async remove(workload: Workload): Promise<void> {
        const id = workload.id!
        this.cancelRestart(id)
        this.streaks.delete(id)
        this.stopping.add(id)
        try {
            if (!DefaultVmManager.ended(workload.status)) {
                await this.provider.stop(id)
            }
        } catch (error) {
            console.error(`Failed to stop workload ${id}, which is no longer assigned to this node:`, error)
        }
        try {
            await this.destroy(id)
        } catch (error) {
            console.error(`Failed to remove workload ${id}, which is no longer assigned to this node:`, error)
        }
        this.secrets.delete(id)
    }

    private async stopAssigned(assigned: Workload, held: Workload | undefined): Promise<void> {
        const id = assigned.id!
        this.cancelRestart(id)
        this.stopping.add(id)
        const wasEnded = held === undefined || DefaultVmManager.ended(held.status)
        if (held !== undefined) {
            try {
                // asked of an ended run too: a start that failed can leave its guest running
                await this.provider.stop(id)
            } catch (error) {
                // nothing is reported, so the workload stays assigned and the next pass stops it again
                console.error(`Failed to stop workload ${id}:`, error)
                return
            }
        }
        if (!wasEnded) {
            // the provider recorded STOPPED, which onStatusChanged has reported
            return
        }
        if (held !== undefined && !(held.detached ?? true)) {
            this.report([this.reportOf(held)])
        } else {
            // a detached VM between two runs, or one this node no longer has, is stopped already
            this.report([{
                workloadId: id,
                status: WorkloadStatus.STOPPED,
                exitCode: held?.exitCode ?? null,
                failure: null,
                process: held?.process ?? null,
                restartCount: held?.restartCount ?? assigned.restartCount,
                restartAt: null,
                updated: Date.now(),
            }])
        }
    }

    private async runAssigned(assigned: Workload, held: Workload | undefined): Promise<void> {
        const id = assigned.id!
        // a detached workload is started again whenever its run ends, so this node runs one only while
        // it holds what a start needs; a foreground run needs its secrets for the one start it gets
        const needsSecretsNow = (assigned.detached ?? true) || (held === undefined && assigned.status === WorkloadStatus.STARTING)
        if (needsSecretsNow && Object.keys(assigned.secrets ?? {}).length > 0 && this.secrets.find(id) === null) {
            await this.handBack(assigned, held)
        } else if (held === undefined) {
            if (assigned.status === WorkloadStatus.STARTING) {
                this.start(assigned, assigned.restartCount)
            } else if (assigned.detached) {
                // the VM is gone from the node while it should be running, so it is started again
                this.start(assigned, assigned.restartCount + 1)
            } else {
                // a foreground run happens once; one the node no longer has is reported lost
                this.report([{
                    workloadId: id,
                    status: WorkloadStatus.FAILED,
                    exitCode: null,
                    failure: { type: WorkloadFailureType.NODE_LOST, message: 'The VM is gone from its node' },
                    process: null,
                    restartCount: assigned.restartCount,
                    restartAt: null,
                    updated: Date.now(),
                }])
            }
        } else if (this.restartsWhenEnded(held) && DefaultVmManager.ended(held.status)) {
            const pending = this.restarts.get(id)
            if (pending === undefined) {
                this.scheduleRestart(held)
            } else if (pending.due) {
                this.restarts.delete(id)
                // destroy ships what the ended run's logs still hold before they are removed
                await this.destroy(id)
                this.start(assigned, DefaultVmManager.nextRestart(held))
            }
        }
    }

    // Ends a workload this node cannot start, for want of its secrets: after a host restart, which
    // empties the memory they were kept in, or for a workload assigned before nodes kept them. The end is
    // reported before the VM is removed, so it is the outcome the server records rather than the stop that
    // removing the VM makes; a report that fails leaves everything for the next pass.
    private async handBack(assigned: Workload, held: Workload | undefined): Promise<void> {
        const id = assigned.id!
        try {
            await this.nodeOrchestrator.reportWorkloadStatus([{
                workloadId: id,
                status: WorkloadStatus.FAILED,
                exitCode: held?.exitCode ?? null,
                failure: { type: WorkloadFailureType.NODE_LOST, message: 'The node no longer holds the secrets the workload starts with' },
                process: null,
                restartCount: Math.max(held?.restartCount ?? 0, assigned.restartCount ?? 0),
                restartAt: null,
                updated: Date.now(),
            }])
            console.log(`[vm-manager] workload ${id} handed back: this node no longer holds its secrets`)
            if (held !== undefined) {
                await this.remove(held)
            }
        } catch (error) {
            console.error(`Failed to hand back workload ${id}, whose secrets this node no longer holds:`, error)
        }
    }

    // Not awaited by the pass, so a long image pull holds up no other workload. The provider
    // holds the workload from the call on, so the next pass sees it as starting.
    private start(workload: Workload, restartCount: number): void {
        const id = workload.id!
        const started = this.startVm(workload, restartCount)
        this.starts.set(id, started)
        void started.finally(() => {
            // a start that failed can be followed by the next one before this runs
            if (this.starts.get(id) === started) {
                this.starts.delete(id)
            }
        })
    }

    private async startVm(workload: Workload, restartCount: number): Promise<void> {
        const id = workload.id!
        workload.restartCount = restartCount
        workload.restartAt = null
        this.stopping.delete(id)
        console.log(`[vm-manager] starting ${workload.name} [${id}] image=${workload.image} restart=${restartCount}`)
        try {
            await this.provider.start(workload, this.secrets.find(id) ?? {})
            const streak = this.streaks.get(id) ?? { failures: 0, runningSince: 0 }
            streak.runningSince = Date.now()
            this.streaks.set(id, streak)
            if (!workload.detached) {
                // a foreground run happens once, so nothing starts it again with them
                this.secrets.delete(id)
                // a foreground run's end is reported the moment its guest exits
                this.provider.awaitExit(id).catch(error => console.error(`Failed to watch workload ${id} exit:`, error))
            }
            // the pass that made this start has moved on, and a run that ends before the next one still has its logs shipped
            await this.refreshShipping()
        } catch (error) {
            // the provider recorded the failed start, which onStatusChanged has passed on
            console.error(`Failed to start workload ${id}:`, error)
        }
    }

    private scheduleRestart(ended: Workload): void {
        const id = ended.id!
        const streak = this.streaks.get(id) ?? { failures: 0, runningSince: 0 }
        // measured to the run's end, which this may follow by as long as the server was away
        const endedAt = ended.updated ? new Date(ended.updated).getTime() : Date.now()
        if (streak.runningSince > 0 && endedAt - streak.runningSince >= BACKOFF_RESET_AFTER_MS) {
            streak.failures = 0
        }
        streak.failures++
        streak.runningSince = 0
        this.streaks.set(id, streak)

        const delayMs = Math.max(0, endedAt + DefaultVmManager.restartDelayMs(ended, streak.failures) - Date.now())
        const pending: PendingRestart = {
            restartAt: Date.now() + delayMs,
            due: false,
            timer: setTimeout(() => {
                pending.due = true
                void this.requestPass()
            }, delayMs),
        }
        this.restarts.set(id, pending)
        console.log(`[vm-manager] workload ${id} ended ${ended.status}; restart ${DefaultVmManager.nextRestart(ended)} in ${Math.round(delayMs / 1000)}s`)
        this.report([this.reportOf(ended)])
    }

    private static restartDelayMs(ended: Workload, failures: number): number {
        let ret: number
        if (ended.failure?.type === WorkloadFailureType.NODE_LOST) {
            ret = failures === 1 ? 0 : Math.min(LOSS_BACKOFF_INITIAL_MS * 2 ** (failures - 2), LOSS_BACKOFF_MAX_MS)
        } else {
            ret = Math.min(CRASH_BACKOFF_INITIAL_MS * 2 ** (failures - 1), CRASH_BACKOFF_MAX_MS)
        }
        return ret
    }

    // Whether a pending restart was cancelled
    private cancelRestart(workloadId: string): boolean {
        const pending = this.restarts.get(workloadId)
        if (pending !== undefined) {
            clearTimeout(pending.timer)
            this.restarts.delete(workloadId)
        }
        return pending !== undefined
    }

    private async destroy(workloadId: string): Promise<void> {
        // Destroy deletes the log files, so what the shipper has not read yet goes first
        const target = (await this.provider.listTelemetryTargets()).find(t => t.workloadId === workloadId)
        if (target && this.alloyManager) {
            await this.alloyManager.awaitShipped(target)
        }
        await this.provider.destroy(workloadId)
        if (!this.restarts.has(workloadId)) {
            this.stopping.delete(workloadId)
        }
    }

    private restartsWhenEnded(workload: Workload): boolean {
        return (workload.detached ?? true) && !this.stopping.has(workload.id!)
    }

    private reportOf(workload: Workload): WorkloadStatusReport {
        const pending = this.restarts.get(workload.id!)
        return {
            workloadId: workload.id!,
            status: pending !== undefined ? WorkloadStatus.RESTARTING : workload.status,
            exitCode: workload.exitCode ?? null,
            failure: workload.failure ?? null,
            process: workload.process ?? null,
            restartCount: workload.restartCount ?? 0,
            restartAt: pending?.restartAt ?? null,
            updated: workload.updated ? new Date(workload.updated).getTime() : Date.now(),
        }
    }

    // A failed push is only logged: the next heartbeat reports every workload again
    private report(reports: WorkloadStatusReport[]): void {
        this.nodeOrchestrator.reportWorkloadStatus(reports)
            .catch(error => console.error('Failed to report workload status:', error))
    }

    // A state file of an earlier vm-manager version carries no count
    private static nextRestart(held: Workload): number {
        return (held.restartCount ?? 0) + 1
    }

    private static ended(status: WorkloadStatus): boolean {
        return status === WorkloadStatus.STOPPED || status === WorkloadStatus.FAILED
    }
}
