import { type ChildProcess, spawn } from 'node:child_process'
import { watchFile } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { countMemoryKills, describeEnd, type ProcessEnd } from './processEnd.ts'
import { reportProcess } from './processReport.ts'
import { readSentinel, sentinelPath } from './sentinel.ts'
import { FORCED_COLOR_ENV, forwardOutput, log, logError } from './log.ts'

/**
 * Long-lived entrypoint of the runtime workload: runs the project's microservice process
 * with the telemetry preload of instrumentation.ts and restarts it whenever the reload
 * sentinel changes or the process ends, for as long as the VM runs. What the process does, and why it
 * ended, is reported to the node through the file of processReport.ts; the system server decides from it
 * whether a microservice that keeps ending is worth running.
 *
 * The sentinel is polled with fs.watchFile rather than watched: the sync workload writes
 * it from another VM sharing the checkout mount, and inotify events do not cross the VM
 * boundary — only polling observes the change. A full process restart gives the
 * microservices a fresh module graph, which is what a code update requires.
 *
 * Environment:
 * - KINOTIC_APP_DIR         the read-only checkout mount (default /app)
 * - KINOTIC_APP_ENTRY       entry file relative to the checkout
 *                           (default packages/microservices/main/src/main.ts)
 * - KINOTIC_RELOAD_POLL_MS  sentinel poll interval (default 1000)
 * - KINOTIC_STATUS_FILE     see processReport.ts
 * - KINOTIC_LOG_*           see log.ts
 */

const appDir = process.env.KINOTIC_APP_DIR ?? '/app'
const entry = process.env.KINOTIC_APP_ENTRY ?? 'packages/microservices/main/src/main.ts'
const pollMs = Number(process.env.KINOTIC_RELOAD_POLL_MS ?? '1000')

// Absolute so bun resolves it, and its SDK imports, from this install rather than the checkout
const instrumentation = fileURLToPath(new URL('./instrumentation.ts', import.meta.url))

// The backoff of Kubernetes' kubelet: the first crash is respawned at once, later ones after 10s doubled
// by each crash in a row up to 5 minutes, and a run of 10 minutes starts the count over
const INITIAL_BACKOFF_MS = 10_000
const MAX_BACKOFF_MS = 300_000
const STABLE_RUN_MS = 600_000

// A process that fails while it loads or connects ends within this, so one that outlives it is up. One
// that has crashed is given longer, so that it is not up between two crashes soon after each start
const UP_AFTER_MS = 3_000
const UP_AFTER_CRASH_MS = 30_000

// What a process printed last can arrive just after its exit
const OUTPUT_DRAIN_MS = 200

let child: ChildProcess | null = null
let commitSha: string | null = null
let crashCount = 0
let lastEnd: ProcessEnd | null = null
// Counts crashes and reloads, so that the end of a crash is told apart from every later one
let changes = 0
let pendingRespawn: Timer | null = null
let reloading = false
let shuttingDown = false

function startChild(): void {
    pendingRespawn = null
    reloading = false
    commitSha = readSentinel(appDir)
    log(`[workload-runner] starting ${entry}`)
    report(false)
    const memoryKills = countMemoryKills()
    const started = child = spawn('bun', ['--preload', instrumentation, entry],
                  { cwd: appDir, env: { ...FORCED_COLOR_ENV, ...process.env }, stdio: ['inherit', 'pipe', 'pipe'] })
    const output = forwardOutput(started)
    const drained = new Promise<void>(resolve => started.once('close', () => resolve()))
    const up = setTimeout(() => report(true), crashCount === 0 ? UP_AFTER_MS : UP_AFTER_CRASH_MS)
    const stable = setTimeout(() => {
        crashCount = 0
        lastEnd = null
        report(true)
    }, STABLE_RUN_MS)
    started.on('exit', (code, signal) => {
        child = null
        clearTimeout(up)
        clearTimeout(stable)
        if (shuttingDown) {
            process.exit(0)
        } else if (reloading) {
            startChild()
        } else {
            crashCount++
            const backoffMs = crashCount === 1 ? 0 : Math.min(INITIAL_BACKOFF_MS * 2 ** (crashCount - 2), MAX_BACKOFF_MS)
            logError(`[workload-runner] microservice exited (code ${code}, signal ${signal}); restarting in ${backoffMs / 1000}s`)
            pendingRespawn = setTimeout(startChild, backoffMs)
            const change = ++changes
            const killed = countMemoryKills() - memoryKills
            void Promise.race([drained, Bun.sleep(OUTPUT_DRAIN_MS)]).then(() => {
                // after a reload or another crash meanwhile, this end is not the last one of the commit reported
                if (changes === change) {
                    lastEnd = describeEnd(code, signal, output.lines(), killed)
                    report(false)
                }
            })
        }
    })
}

function report(up: boolean): void {
    reportProcess({ commitSha, up, lastEnd, crashCount })
}

function reload(): void {
    changes++
    crashCount = 0
    lastEnd = null
    if (child !== null) {
        reloading = true
        child.kill('SIGTERM')
    } else if (pendingRespawn !== null) {
        // Crashed and waiting out a backoff — the new code may be the fix, start it now
        clearTimeout(pendingRespawn)
        startChild()
    }
}

function shutdown(): void {
    shuttingDown = true
    if (pendingRespawn !== null) {
        clearTimeout(pendingRespawn)
    }
    if (child !== null) {
        child.kill('SIGTERM')
    } else {
        process.exit(0)
    }
}

process.on('SIGTERM', shutdown)
process.on('SIGINT', shutdown)

watchFile(sentinelPath(appDir), { interval: pollMs }, (curr, prev) => {
    // Creation and every rewrite change the mtime; deletion (curr gone) is not a reload
    if (curr.mtimeMs !== prev.mtimeMs && curr.mtimeMs !== 0) {
        log('[workload-runner] reload sentinel changed; restarting microservice')
        reload()
    }
})

startChild()
