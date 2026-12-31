import { getJsBoxlite } from '@boxlite-ai/boxlite'
import { Kinotic, type ConnectOptions } from '@kinotic-ai/core'
import { ensureNodeWebSocket } from '@kinotic-ai/core/node'
import { VmNodeRegistration } from '@kinotic-ai/system-api'
import { VmNodeOrchestrationServiceProxy } from '@kinotic-ai/system-api'
import { DefaultVmManager } from '@/internal/api/DefaultVmManager'
import { BoxliteProvider } from '@/internal/api/providers/BoxliteProvider'
import { CloudHypervisorProvider } from '@/internal/api/providers/CloudHypervisorProvider'
import { EgressPolicyManager } from '@/internal/api/EgressPolicyManager'
import type { IVmProvider } from '@/internal/api/providers/IVmProvider'
import { VmManagerConfig } from '@/api/VmManagerConfig'
import { AlloyManager } from '@/internal/api/telemetry/AlloyManager'
import { SYSTEM_API_ZONE, VmProviderType } from '@kinotic-ai/system-api'
import { WorkloadStatus, type Workload } from '@kinotic-ai/management-api'
import type { WorkloadStatusReport } from '@kinotic-ai/system-api'
import Docker from 'dockerode'
import os from 'node:os'
import { join } from 'node:path'

const config = new VmManagerConfig()

// Created once the server has said which machine this node is, whose id labels what it ships
let alloyManager: AlloyManager | null = null
if (!config.lokiUrl) {
    console.warn('KINOTIC_LOKI_URL is not set — workload log shipping is disabled')
}
if (!config.tempoUrl) {
    console.warn('KINOTIC_TEMPO_URL is not set — workload trace shipping is disabled')
}
if (!config.mimirUrl) {
    console.warn('KINOTIC_MIMIR_URL is not set — workload metric shipping is disabled')
}

let heartbeatTimer: Timer | null = null
let shuttingDown = false
// The node's service and its link to the server, once registration has made them, for shutdown to end its workloads
let registered: { vmManager: DefaultVmManager, nodeOrchestrator: VmNodeOrchestrationServiceProxy } | null = null
let reconnecting = false

// The reconnect delay doubles from the initial value up to the maximum. The jitter is added
// after that clamp, so a fleet of nodes that lost the server together stays spread out even
// once every one of them has settled at the maximum delay. The server counts a node's silence
// from its own start, so the maximum and the jitter are kept well inside its heartbeat timeout:
// a node is heard again soon after a server restart, however long the server was down.
const RECONNECT_INITIAL_DELAY_MS = 2000
const RECONNECT_MAX_DELAY_MS = 15000
const RECONNECT_MIN_JITTER_MS = 1000
const RECONNECT_MAX_JITTER_MS = 5000

// How long a graceful disconnect may take before the process exits with the socket still open. A
// half-open socket answers neither the DISCONNECT frame nor the close, so a graceful disconnect on
// one lasts the heartbeat timeout plus the WebSocket close timeout; the exit closes it instead.
const DISCONNECT_TIMEOUT_MS = 5000

// Server and credentials resolve from the environment: KINOTIC_SERVER_HOST/PORT/USE_SSL
// and KINOTIC_CLIENT_ID/KINOTIC_CLIENT_SECRET (or KINOTIC_TOKEN), the node's machine.
const CONNECT_OPTIONS: ConnectOptions = { maxReconnectDelay: RECONNECT_MAX_DELAY_MS }

// The node runs whichever provider it is configured for and nothing else, so a provider it
// cannot construct is a fatal misconfiguration rather than a capability to omit
function createProvider(reportStatus: (workload: Workload) => void): IVmProvider {
    let ret: IVmProvider
    if (config.providerType === VmProviderType.BOXLITE) {
        // boxlite's runtime is a process-wide singleton that resolves its own home; pointing
        // it at the configured one makes the store it writes boxes to and the directory the
        // provider reads them from a single value, without a node having to set BOXLITE_HOME.
        // One-shot, so it must run before anything asks for the runtime.
        getJsBoxlite().initDefault({ homeDir: config.boxliteHome })
        ret = new BoxliteProvider(config.boxliteHome, config.vmLogsDir, config.vmStateDir,
                                  config.workloadDataDir, reportStatus, alloyManager)
    } else if (config.providerType === VmProviderType.CLOUD_HYPERVISOR) {
        const egress = new EgressPolicyManager(config.workloadDns ?? null)
        if (!egress.enforces()) {
            console.warn('This node does not deny workload egress by default — a workload can reach '
                         + 'anything its address can route to. See deployment/vm-node/README.md')
        }
        ret = new CloudHypervisorProvider(join(config.vmStateDir, 'cloud-hypervisor'),
                                          new Docker(),
                                          config.workloadDataDir,
                                          egress,
                                          config.workloadDns ?? null,
                                          reportStatus,
                                          alloyManager)
    } else {
        throw new Error(`No provider implementation for ${config.providerType}`)
    }
    return ret
}

/**
 * Removes what a run that has ended still occupies on the node — its VM, log files and state —
 * once the server holds the run's outcome, so the node keeps nothing of a workload that is not
 * running and the server's record is the run's history.
 */
async function cleanUpIfEnded(vmManager: DefaultVmManager, workload: Workload): Promise<void> {
    if (workload.status === WorkloadStatus.STOPPED || workload.status === WorkloadStatus.FAILED) {
        try {
            await vmManager.destroyWorkload(workload.id!)
        } catch (error) {
            console.error(`Failed to clean up ended workload ${workload.id}:`, error)
        }
    }
}

function toStatusReport(workload: Workload): WorkloadStatusReport {
    return {
        workloadId: workload.id!,
        status: workload.status,
        exitCode: workload.exitCode ?? null,
        updated: workload.updated ? new Date(workload.updated).getTime() : Date.now(),
    }
}

/**
 * Why this node cannot ship the telemetry of the workloads it runs, if it cannot. A workload
 * whose output goes nowhere is not one this node should be given, so this joins the invariants
 * the provider checks — the node keeps what it is running and stops being offered more.
 *
 * Only a node that was asked to ship can fail to: one started without KINOTIC_LOKI_URL,
 * KINOTIC_TEMPO_URL, and KINOTIC_MIMIR_URL has already said so at startup.
 */
function shippingProblems(): string[] {
    const problem = alloyManager?.shippingProblem() ?? null
    return problem !== null ? [problem] : []
}

/**
 * Rejoins the server after a connection the event bus will not retry. An ordinary dropped connection
 * is the STOMP client's own reconnect; a failure — a server ERROR frame, credentials that no longer
 * resolve — ends the connection for good instead, so without this the node keeps running its
 * workloads while the orchestrator sees it go offline. Retries until it connects: the workloads
 * outlive the server being down.
 */
function reconnectWhenTheBusStopsRetrying() {
    Kinotic.eventBus.connectionEnded.subscribe(async (reason: Error | null) => {
        // Each failed reconnect ends another connection, which lands back here
        if (reconnecting || shuttingDown || Kinotic.eventBus.isConnectionActive()) {
            return
        }
        reconnecting = true
        console.error('Kinotic connection ended, reconnecting:', reason)
        try {
            let delayMs = RECONNECT_INITIAL_DELAY_MS
            while (!shuttingDown && !Kinotic.eventBus.isConnectionActive()) {
                const jitterMs = RECONNECT_MIN_JITTER_MS
                                 + Math.random() * (RECONNECT_MAX_JITTER_MS - RECONNECT_MIN_JITTER_MS)
                await new Promise(resolve => setTimeout(resolve, delayMs + jitterMs))
                try {
                    // Published services and observed destinations re-subscribe with the new
                    // connection, and the next heartbeat marks the node online again
                    await Kinotic.connect(CONNECT_OPTIONS)
                    console.log('Reconnected to the Kinotic server')
                } catch (e) {
                    delayMs = Math.min(delayMs * 2, RECONNECT_MAX_DELAY_MS)
                    console.error(`Reconnect failed, retrying in ~${delayMs / 1000}s:`, e)
                }
            }
        } finally {
            reconnecting = false
        }
    })
}

function startHeartbeat(nodeOrchestrator: VmNodeOrchestrationServiceProxy,
                        vmManager: DefaultVmManager,
                        provider: IVmProvider) {
    // The next beat is scheduled once this one has finished, so a heartbeat that outlives its
    // interval while the server is slow or unreachable never overlaps the one after it
    let beating = false
    let beatOnceDone = false
    const beat = async () => {
        beating = true
        try {
            // A node that stopped enforcing something keeps its workloads but takes no more
            await nodeOrchestrator.heartbeat([...await provider.checkNodeHealth(),
                                             ...shippingProblems()])
            // Snapshot reconciliation: re-reporting everything converges any transition
            // whose push was lost while the server was unreachable
            const workloads = await vmManager.listWorkloads()
            if (workloads.length > 0) {
                await nodeOrchestrator.reportWorkloadStatus(workloads.map(toStatusReport))
                for (const workload of workloads) {
                    await cleanUpIfEnded(vmManager, workload)
                }
            }
        } catch (error) {
            console.error('Heartbeat failed:', error)
        } finally {
            beating = false
            if (!shuttingDown) {
                heartbeatTimer = setTimeout(beat, beatOnceDone ? 0 : config.heartbeatIntervalMs)
            }
            beatOnceDone = false
        }
    }
    // A new connection is heard at once rather than at the next interval. The beat runs on a timer
    // because the event bus reports the connection before it counts as connected, and a beat still
    // running from before is followed at once by another, since it may have failed on the old one.
    Kinotic.eventBus.connectionEstablished.subscribe(() => {
        if (beating) {
            beatOnceDone = true
        } else if (!shuttingDown) {
            if (heartbeatTimer) {
                clearTimeout(heartbeatTimer)
            }
            heartbeatTimer = setTimeout(beat, 0)
        }
    })
    heartbeatTimer = setTimeout(beat, config.heartbeatIntervalMs)
}

async function start() {
    // The vm-manager runs as a system participant, so its VmManager service registers in the
    // system zone. Must be set before DefaultVmManager is instantiated (@Publish registers there).
    Kinotic.zonePrefix = SYSTEM_API_ZONE

    ensureNodeWebSocket()
    const connected = await Kinotic.connect(CONNECT_OPTIONS)
    // The node is the system machine the server authenticated: its id is the node's id, the scope the
    // VmManager service is hosted under, and the label on what the node ships
    const nodeId = connected.participant.id
    if (config.lokiUrl || config.tempoUrl || config.mimirUrl) {
        alloyManager = new AlloyManager({
            lokiUrl: config.lokiUrl || null,
            tempoUrl: config.tempoUrl || null,
            mimirUrl: config.mimirUrl || null,
            nodeId,
            dataDir: config.alloyDataDir,
        })
    }
    const server = Kinotic.eventBus.serverInfo
    console.log(`Connected to Kinotic server at ${server?.host}:${server?.port}`)

    // Installed after the first connect so a failure there still fails startup
    reconnectWhenTheBusStopsRetrying()

    const nodeOrchestrator = new VmNodeOrchestrationServiceProxy(Kinotic)

    // Reattach to workloads a previous vm-manager process left running before the
    // VmManager service is published and can receive new workload operations. Every
    // node-side status transition is pushed so the server tracks the workload's real
    // state; a failed push is only logged — the heartbeat snapshot reconciles it, and
    // cleans up what ended meanwhile.
    let vmManager: DefaultVmManager | null = null
    const reportStatus = (workload: Workload) => {
        nodeOrchestrator.reportWorkloadStatus([toStatusReport(workload)])
                        .then(() => vmManager ? cleanUpIfEnded(vmManager, workload) : undefined)
                        .catch(error => console.error('Failed to report workload status:', error))
    }
    const provider = createProvider(reportStatus)
    await provider.recover()

    // Create and register the VmManager service (automatically registered via @Publish + @Scope)
    vmManager = new DefaultVmManager(nodeId, provider, alloyManager)

    // Resume shipping the recovered workloads' telemetry, which also downloads and launches
    // Alloy here rather than inside whichever startWorkload call arrives first
    await vmManager.refreshShipping()

    // Build registration info from system resources
    const registration = new VmNodeRegistration(os.hostname())
    registration.providerType = provider.type
    registration.totalCpus = os.cpus().length
    registration.totalMemoryMb = Math.floor(os.totalmem() / (1024 * 1024))
    registration.totalDiskMb = await provider.totalDiskMb()
    registration.workloadDataDir = config.workloadDataDir

    // Register this node with the VmNodeOrchestrationService on the server
    await nodeOrchestrator.registerNode(registration)

    console.log(`VM Manager registered on node: ${nodeId} (provider ${provider.type})`)
    console.log(`  CPUs: ${registration.totalCpus}, Memory: ${registration.totalMemoryMb}MB, `
                + `Disk: ${registration.totalDiskMb}MB`)

    registered = { vmManager, nodeOrchestrator }

    // Start sending periodic heartbeats
    startHeartbeat(nodeOrchestrator, vmManager, provider)
    console.log(`Heartbeat started (every ${config.heartbeatIntervalMs / 1000}s)`)
}

/**
 * Stops every workload still running, reports each one's end to the server, then destroys every workload, leaving
 * nothing on the node for a later vm-manager process to reattach to.
 */
async function endWorkloads(vmManager: DefaultVmManager, nodeOrchestrator: VmNodeOrchestrationServiceProxy) {
    const workloads = await vmManager.listWorkloads()
    for (const workload of workloads) {
        try {
            if (workload.status !== WorkloadStatus.STOPPED && workload.status !== WorkloadStatus.FAILED) {
                await vmManager.stopWorkload(workload.id!)
                // a server already gone answers no report, so the wait is capped as the disconnect's is
                await Promise.race([nodeOrchestrator.reportWorkloadStatus([toStatusReport(await vmManager.getWorkload(workload.id!))]),
                                    Bun.sleep(DISCONNECT_TIMEOUT_MS)])
            }
            await vmManager.destroyWorkload(workload.id!)
        } catch (error) {
            console.error(`Failed to end workload ${workload.id}:`, error)
        }
    }
}

// Graceful shutdown
async function shutdown() {
    console.log('Shutting down VM Manager...')
    shuttingDown = true
    if (heartbeatTimer) {
        clearTimeout(heartbeatTimer)
    }
    // Before the shipper stops, so destroying a workload first ships what its logs still hold
    if (config.stopWorkloadsOnShutdown && registered) {
        await endWorkloads(registered.vmManager, registered.nodeOrchestrator)
    }
    await alloyManager?.stop()
    await Promise.race([Kinotic.disconnect(), Bun.sleep(DISCONNECT_TIMEOUT_MS)])
    process.exit(0)
}

process.on('SIGINT', shutdown)
process.on('SIGTERM', shutdown)

start().catch(error => {
    console.error('Failed to start VM Manager:', error)
    process.exit(1)
})

export type { IVmManager } from '@/api/IVmManager'
export type { IVmProvider } from '@/internal/api/providers/IVmProvider'
export type { VolumeMount } from '@kinotic-ai/management-api'
export { VmManagerConfig } from '@/api/VmManagerConfig'
