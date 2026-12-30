import { type ChildProcess, spawn } from 'node:child_process'
import { watchFile } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { sentinelPath } from './sentinel.ts'
import { FORCED_COLOR_ENV, forwardOutput, log, logError } from './log.ts'

/**
 * Long-lived entrypoint of the runtime workload: runs the project's microservice process
 * with the telemetry preload of instrumentation.ts and restarts it whenever the reload
 * sentinel changes or the process ends. A process that keeps ending as soon as it is started,
 * whatever its exit code, ends the workload with CRASH_LOOP_EXIT_CODE, which tells the node
 * and the system server that the microservice itself is what fails.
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
 * - KINOTIC_LOG_*           see log.ts
 */

const appDir = process.env.KINOTIC_APP_DIR ?? '/app'
const entry = process.env.KINOTIC_APP_ENTRY ?? 'packages/microservices/main/src/main.ts'
const pollMs = Number(process.env.KINOTIC_RELOAD_POLL_MS ?? '1000')

// Absolute so bun resolves it, and its SDK imports, from this install rather than the checkout
const instrumentation = fileURLToPath(new URL('./instrumentation.ts', import.meta.url))

// Crash respawns back off doubling from 1s to 30s; a run that survives 30s resets it
const INITIAL_BACKOFF_MS = 1_000
const MAX_BACKOFF_MS = 30_000
const STABLE_RUN_MS = 30_000

// With the backoff above, fifteen short runs in a row take at least five minutes, so a dependency that
// is briefly down while the microservice starts does not end the workload. MicroserviceDeployOrchestrator
// relies on those five minutes, and on the twelve and a half that runs of just under 30s take
const MAX_SHORT_RUNS = 15
// The vm-manager waits an hour to start a VM that ended with this code again, and
// MicroserviceDeployOrchestrator reports it as a failure of the microservice, not of its node
const CRASH_LOOP_EXIT_CODE = 70
// The end of the last run's output may still be in the pipes when the process is reported dead
const OUTPUT_DRAIN_MS = 1_000

let child: ChildProcess | null = null
let startedAt = 0
let backoffMs = INITIAL_BACKOFF_MS
let shortRuns = 0
let pendingRespawn: Timer | null = null
let reloading = false
let shuttingDown = false

function startChild(): void {
    pendingRespawn = null
    reloading = false
    startedAt = Date.now()
    log(`[workload-runner] starting ${entry}`)
    child = spawn('bun', ['--preload', instrumentation, entry],
                  { cwd: appDir, env: { ...FORCED_COLOR_ENV, ...process.env }, stdio: ['inherit', 'pipe', 'pipe'] })
    forwardOutput(child)
    child.on('exit', (code, signal) => {
        child = null
        if (shuttingDown) {
            process.exit(0)
        } else if (reloading) {
            startChild()
        } else {
            if (Date.now() - startedAt >= STABLE_RUN_MS) {
                backoffMs = INITIAL_BACKOFF_MS
                shortRuns = 0
            }
            shortRuns++
            const exited = `[workload-runner] microservice exited (code ${code}, signal ${signal})`
            if (shortRuns < MAX_SHORT_RUNS) {
                logError(`${exited}; restarting in ${backoffMs / 1000}s`)
                pendingRespawn = setTimeout(startChild, backoffMs)
                backoffMs = Math.min(backoffMs * 2, MAX_BACKOFF_MS)
            } else {
                logError(`${exited}; it ended right after starting ${shortRuns} times in a row and is not restarted again`)
                pendingRespawn = setTimeout(() => process.exit(CRASH_LOOP_EXIT_CODE), OUTPUT_DRAIN_MS)
            }
        }
    })
}

function reload(): void {
    backoffMs = INITIAL_BACKOFF_MS
    shortRuns = 0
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
