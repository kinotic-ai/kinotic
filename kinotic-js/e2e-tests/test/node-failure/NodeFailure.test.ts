import {BasicCredentialsResolver, type ConnectOptions, Kinotic, KinoticSingleton, RpcError, type ServerInfo} from '@kinotic-ai/core'
import {ManagementApiPlugin} from '@kinotic-ai/management-api'
import {execFile} from 'node:child_process'
import {promisify} from 'node:util'
import {firstValueFrom, lastValueFrom, take, toArray} from 'rxjs'
import {afterAll, beforeAll, describe, expect, it} from 'vitest'
import {
    buildConnectOptions,
    E2E_FIXTURE_PASSWORD,
    E2E_ORG_USER_EMAIL,
    E2E_ORGANIZATION_ID,
    grantRuntime,
    kinoticServer
} from '../TestHelpers.js'
import {ProbeService, type ProbeEvent} from './ProbeService.js'
// the probe's definition, which carries the unchecked mark the system serves it by
import '../generated/ServiceDefinitions.js'

const execFileAsync = promisify(execFile)

// The host publishes the probe in the zone of an application the suite creates in the e2e organization, whose
// runtime role it grants the organization's runtime machine
const APPLICATION_ID = 'node-failure'
const ZONE = `app.${E2E_ORGANIZATION_ID}.${APPLICATION_ID}`
const PROBE_SERVICE = `${ZONE}~e2e.nodefailure.ProbeService`

/** The organization's runtime machine V4__e2e_app_fixtures seeds, which connects to app server nodes (clientSecret: kinotic). */
const RUNTIME_MACHINE_ID = '00000000-0000-0000-0000-000000000013'

/** The compose container name of the second node, the one every test here kills. */
const NODE_2 = 'kinotic-server-app-2'

/**
 * How long a lost call may take to fail once its node is gone: Ignite's failure detection (10s by default)
 * plus the cluster-membership hop to the gateway that answers the caller.
 */
const FAILURE_DETECTION_MS = 60_000

/** How long a cancel may take to reach the producer, across nodes. */
const CANCEL_PROPAGATION_MS = 15_000

/** How long a restarted node may take to answer its health check. */
const NODE_RESTART_MS = 180_000

/** How long one request to a node's health check may take. */
const HEALTH_ANSWER_MS = 5_000

/** How long a client may take to reconnect to a restarted node; its backoff between attempts grows to two minutes. */
const CLIENT_RECONNECT_MS = 240_000

/** Every event the hosted probe reported, in order. */
const probeEvents: ProbeEvent[] = []

/**
 * Runs the suite's kill-and-restart scenarios against the two app server nodes the node-failure setup starts:
 * kinotic-server-app (node 1) and kinotic-server-app-2 (node 2). The probe host is the global Kinotic client;
 * callers are separate clients so each side of a call can be placed on the node the scenario needs. The
 * organization's administrator, on a client of its own, creates the probe's application and grants the runtime
 * machine the runtime role on it, so the host may register the probe.
 */
describe('Node failure handling for service proxies', () => {
    const admin = new KinoticSingleton()
    const callers: KinoticSingleton[] = []
    let runtimeGrantId: string | undefined

    beforeAll(async () => {
        admin.use(ManagementApiPlugin)
        await admin.connect(buildConnectOptions(new BasicCredentialsResolver(E2E_ORG_USER_EMAIL, E2E_FIXTURE_PASSWORD,
                                                                             E2E_ORGANIZATION_ID)))
        await admin.applications.createApplicationIfNotExist(APPLICATION_ID, 'e2e fixture application for the node-failure suite')
        runtimeGrantId = await grantRuntime(admin, RUNTIME_MACHINE_ID, APPLICATION_ID)

        Kinotic.zonePrefix = ZONE
        new ProbeService(event => probeEvents.push(event))
        await Kinotic.connect(runtimeConnectOptions(node2()))
    }, 120_000)

    afterAll(async () => {
        for (const caller of callers) {
            await caller.disconnect(true)
        }
        await Kinotic.disconnect(true)
        Kinotic.zonePrefix = null
        if (runtimeGrantId !== undefined) {
            await admin.permissions.revoke({type: 'application', id: APPLICATION_ID}, runtimeGrantId).catch(() => undefined)
        }
        await admin.applications.deleteById(APPLICATION_ID)
        await admin.disconnect()
    }, 120_000)

    /** Connects a new caller to the node; the suite disconnects it at the end. */
    async function connectCaller(node: ServerInfo): Promise<KinoticSingleton> {
        const caller = new KinoticSingleton()
        await caller.connect(runtimeConnectOptions(node))
        callers.push(caller)
        return caller
    }

    it('fails a call whose host disconnects before replying', async () => {
        const caller = await connectCaller(node1())
        const started = eventCount('hang-started')

        const pending = caller.serviceProxy(PROBE_SERVICE).invoke('hang')
        await waitFor(() => eventCount('hang-started') > started, 10_000, 'the probe to receive hang()')

        // Expectations attach before the failure is triggered: the rejection can land while the trigger
        // is still being awaited, and a rejection nothing has handled yet is an unhandled-rejection error
        const callFailed = expectServiceUnavailable(pending, 'the lost call to fail')
        await Kinotic.disconnect(true)
        try {
            await callFailed
        } finally {
            await Kinotic.connect(runtimeConnectOptions(node2()))
        }

        await waitForProbe(caller, 'after host reconnect')
    })

    it('cancels the producer when a caller on another node unsubscribes its stream', async () => {
        const caller = await connectCaller(node1())
        const cancelled = eventCount('ticks-cancelled')

        const values = await firstValueFrom(caller.serviceProxy(PROBE_SERVICE)
                                                  .invokeStream('ticks', [100])
                                                  .pipe(take(3), toArray()))
        expect(values).toEqual([0, 1, 2])

        await waitFor(() => eventCount('ticks-cancelled') > cancelled, CANCEL_PROPAGATION_MS,
                      'the producer to be cancelled')
    })

    it('cancels the producer when the caller of a stream disconnects', async () => {
        const caller = await connectCaller(node1())
        const cancelled = eventCount('ticks-cancelled')

        const first = await firstValueFrom(caller.serviceProxy(PROBE_SERVICE).invokeStream('ticks', [100]))
        expect(first).toBe(0)

        await caller.disconnect(true)

        await waitFor(() => eventCount('ticks-cancelled') > cancelled, CANCEL_PROPAGATION_MS,
                      'the producer to be cancelled')
    })

    it('fails the pending call and stream of a serving node that is killed, and serves again once it is back', {timeout: 600_000}, async () => {
        const caller = await connectCaller(node1())
        const hangStarted = eventCount('hang-started')
        const ticksStarted = eventCount('ticks-started')

        const pendingCall = caller.serviceProxy(PROBE_SERVICE).invoke('hang')
        const pendingStream = lastValueFrom(caller.serviceProxy(PROBE_SERVICE).invokeStream('ticks', [100]))
        await waitFor(() => eventCount('hang-started') > hangStarted && eventCount('ticks-started') > ticksStarted,
                      10_000, 'the probe to receive hang() and ticks()')

        const callFailed = expectServiceUnavailable(pendingCall, 'the lost call to fail')
        const streamFailed = expectServiceUnavailable(pendingStream, 'the lost stream to fail')
        await killNode(NODE_2)

        try {
            await Promise.all([callFailed, streamFailed])
        } finally {
            await startNode(NODE_2, node2())
        }

        // the host reconnects on its own and registers the probe with the restarted node again
        await waitFor(() => Kinotic.eventBus.isConnected(), CLIENT_RECONNECT_MS, 'the host to reconnect')
        await waitForProbe(caller, 'after node restart')
    })

    it('fails the pending call and stream of a caller whose own node is killed, and cancels the producer', async () => {
        // The host moves to node 1 so that killing node 2 takes out the caller's gateway alone
        await Kinotic.disconnect(true)
        await Kinotic.connect(runtimeConnectOptions(node1()))
        const caller = await connectCaller(node2())
        const hangStarted = eventCount('hang-started')
        const ticksStarted = eventCount('ticks-started')
        const cancelled = eventCount('ticks-cancelled')

        const pendingCall = caller.serviceProxy(PROBE_SERVICE).invoke('hang')
        const pendingStream = lastValueFrom(caller.serviceProxy(PROBE_SERVICE).invokeStream('ticks', [100]))
        await waitFor(() => eventCount('hang-started') > hangStarted && eventCount('ticks-started') > ticksStarted,
                      10_000, 'the probe to receive hang() and ticks()')

        // the caller's client sees its connection drop, so it fails what it had in flight itself
        const callLost = expect(withTimeout(pendingCall, FAILURE_DETECTION_MS, 'the lost call to fail'))
            .rejects.toThrow('Connection lost')
        const streamLost = expect(withTimeout(pendingStream, FAILURE_DETECTION_MS, 'the lost stream to fail'))
            .rejects.toThrow('Connection lost')
        await killNode(NODE_2)
        await Promise.all([callLost, streamLost])

        // the surviving node learns the requester's node is gone and cancels the stream it was relaying
        await waitFor(() => eventCount('ticks-cancelled') > cancelled, FAILURE_DETECTION_MS,
                      'the producer to be cancelled')
    })
})

/** The first app server node, which every caller not moved to node 2 connects to. */
function node1(): ServerInfo {
    return kinoticServer('kinotic-server-app')
}

/** The second app server node, the probe host's and the one every test kills. */
function node2(): ServerInfo {
    return kinoticServer('kinotic-server-app-2')
}

/** Connects as the e2e organization's runtime machine to the node. */
function runtimeConnectOptions(node: ServerInfo): ConnectOptions {
    return buildConnectOptions(new BasicCredentialsResolver(RUNTIME_MACHINE_ID, E2E_FIXTURE_PASSWORD), node)
}

/** Asserts the pending call or stream fails with the platform's RpcServiceUnavailableException within the failure-detection budget. */
async function expectServiceUnavailable(pending: Promise<unknown>, description: string): Promise<void> {
    const error = await withTimeout(pending, FAILURE_DETECTION_MS, description)
        .then(value => new Error(`Expected ${description} but it produced ${JSON.stringify(value)}`),
              e => e)
    expect(error).toBeInstanceOf(RpcError)
    expect((error as RpcError).exceptionName).toBe('RpcServiceUnavailableException')
}

/**
 * Waits until the probe answers the caller's echo again: a host that has just reconnected registers the
 * probe with its node a moment after its connection is up, and a call in that window has no handler yet.
 */
async function waitForProbe(caller: KinoticSingleton, value: string): Promise<void> {
    let lastError: unknown = null
    await waitFor(async () => {
        try {
            expect(await caller.serviceProxy(PROBE_SERVICE).invoke('echo', [value])).toBe(value)
            return true
        } catch (e) {
            lastError = e
            return false
        }
    }, CLIENT_RECONNECT_MS, () => `the probe to answer echo(); last error: ${lastError}`)
}

function eventCount(event: ProbeEvent): number {
    return probeEvents.filter(e => e === event).length
}

/** Kills the node's container outright, the way a crashed or evicted node leaves the cluster. */
async function killNode(containerName: string): Promise<void> {
    console.log(`Killing ${containerName}...`)
    await execFileAsync('docker', ['kill', containerName])
}

/**
 * Starts the node's container again and waits until its gateway answers its health check. The output of a node that
 * does not, with a dump of its threads, is printed before the wait fails.
 */
async function startNode(containerName: string, node: ServerInfo): Promise<void> {
    console.log(`Starting ${containerName}...`)
    await execFileAsync('docker', ['start', containerName])
    const healthUrl = `http://${node.host}:${node.port}/health`
    let lastAnswer = 'no answer'
    try {
        await waitFor(async () => {
            try {
                const response = await fetch(healthUrl, {signal: AbortSignal.timeout(HEALTH_ANSWER_MS)})
                lastAnswer = `${response.status} ${await response.text()}`
                return response.ok
            } catch (e) {
                lastAnswer = String(e)
                return false
            }
        }, NODE_RESTART_MS, () => `${containerName} to answer ${healthUrl}; last answer: ${lastAnswer}`)
    } catch (e) {
        await printOutput(containerName)
        throw e
    }
    console.log(`${containerName} is up.`)
}

/** Prints what the container wrote since it was last started, ending with the stack of every thread of its JVM. */
async function printOutput(containerName: string): Promise<void> {
    const {stdout: startedAt} = await execFileAsync('docker', ['inspect', '--format', '{{.State.StartedAt}}', containerName])
    // a JVM answers SIGQUIT by writing its threads to its output
    await execFileAsync('docker', ['kill', '--signal', 'QUIT', containerName])
    await new Promise(resolve => setTimeout(resolve, 2_000))
    const {stdout, stderr} = await execFileAsync('docker', ['logs', '--since', startedAt.trim(), containerName],
                                                 {maxBuffer: 64 * 1024 * 1024})
    console.error(`${containerName} since it was started:\n${stdout}${stderr}`)
}

/** Polls the condition until it holds, failing with the description when the timeout passes first. */
async function waitFor(condition: () => boolean | Promise<boolean>,
                       timeoutMs: number,
                       description: string | (() => string)): Promise<void> {
    const deadline = Date.now() + timeoutMs
    while (!(await condition())) {
        if (Date.now() > deadline) {
            throw new Error(`Timed out after ${timeoutMs}ms waiting for ${typeof description === 'string' ? description : description()}`)
        }
        await new Promise(resolve => setTimeout(resolve, 250))
    }
}

/** Rejects with a descriptive error when the promise is still pending after the timeout. */
function withTimeout<T>(promise: Promise<T>, timeoutMs: number, description: string): Promise<T> {
    let timer: ReturnType<typeof setTimeout>
    const timedOut = new Promise<never>((_, reject) => {
        timer = setTimeout(() => reject(new Error(`Timed out after ${timeoutMs}ms waiting for ${description}`)), timeoutMs)
    })
    return Promise.race([promise, timedOut]).finally(() => clearTimeout(timer))
}
