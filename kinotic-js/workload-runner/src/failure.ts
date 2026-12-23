import { Kinotic } from '@kinotic-ai/core'
import { log, logError } from './log.ts'

/**
 * Reports why a deployment workload failed to the server, which puts the reason in the
 * deployment's failure once the workload's run has ended.
 *
 * Environment:
 * - KINOTIC_PROJECT_ID     the project whose deployment runs the workload
 * - KINOTIC_WORKLOAD_ID    the workload's own id, which the report names
 * - KINOTIC_SERVER_* / KINOTIC_CLIENT_ID / KINOTIC_CLIENT_SECRET — standard Kinotic connection
 *   settings; the report is skipped when no credentials are present
 */

/** The most characters a reason holds, the most the server records. */
const MAX_REASON_LENGTH = 4000

/**
 * The credentials the workload is given. They are read when this module loads, ahead of the
 * entrypoint's own code, which removes GIT_TOKEN from the environment before running anything of
 * the project's.
 */
const CREDENTIALS = ['GIT_TOKEN', 'KINOTIC_CLIENT_SECRET', 'KINOTIC_TOKEN']
    .map(name => process.env[name])
    .filter((value): value is string => !!value)

// CSI sequences, then OSC, DCS, APC and PM strings, then every other escape, as the console's LogView parses them
const ANSI_ESCAPE = /\x1b\[[0-?]*[ -\/]*[@-~]|\x1b[\]P_^X][^\x07\x1b]*(?:\x07|\x1b\\)?|\x1b[ -\/]*[0-~]?/g
// The C0 controls a line can carry besides tab and carriage return, which draw nothing
const INVISIBLE_CONTROLS = /[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]/g

/** A step of the workload that failed, with the end of what it printed. */
export class StepFailure extends Error {

    constructor(message: string, readonly output: string) {
        super(message)
    }
}

/**
 * Why the workload failed, as its deployment shows it: the error's message, then the end of what
 * the failing step printed, as a terminal shows it, with every credential the workload holds
 * replaced by `***`, at most 4,000 characters in all.
 */
export function failureReason(error: unknown): string {
    const message = error instanceof Error ? error.message : String(error)
    const output = error instanceof StepFailure ? plainText(error.output) : ''
    // credentials go before the cut, so the cut cannot leave part of one behind
    const head = redact(plainText(message)).slice(0, MAX_REASON_LENGTH)
    const tail = redact(output)
    const room = MAX_REASON_LENGTH - head.length - 1
    return tail.length > 0 && room > 0 ? `${head}\n${tail.slice(-room)}` : head
}

/**
 * Reports the reason to the server for the workload named in the environment. A report that
 * cannot be made is logged and the workload still exits as it would have, leaving the deployment's
 * failure without the reason.
 */
export async function reportFailure(reason: string): Promise<void> {
    const projectId = process.env.KINOTIC_PROJECT_ID
    const workloadId = process.env.KINOTIC_WORKLOAD_ID
    if (!projectId || !workloadId || (!process.env.KINOTIC_CLIENT_ID && !process.env.KINOTIC_TOKEN)) {
        log('[workload-runner] no project, workload or Kinotic credentials in the environment; skipping the failure report')
        return
    }
    try {
        // bounded so an unreachable server ends the run instead of retrying forever
        await Kinotic.connect({ maxConnectionAttempts: 3 })
        try {
            await Kinotic.projectArtifacts.recordWorkloadFailure(projectId, workloadId, reason)
        } finally {
            await Kinotic.disconnect()
        }
    } catch (error) {
        logError(`[workload-runner] could not report the failure: ${error instanceof Error ? error.message : String(error)}`)
    }
}

// Each line as a terminal shows it: escapes and invisible controls removed, and only what the last
// carriage return redraws, as a progress bar leaves it
function plainText(text: string): string {
    return text.split('\n')
               .map(line => {
                   const redraws = line.replace(ANSI_ESCAPE, '').replace(INVISIBLE_CONTROLS, '').split('\r')
                   return redraws.findLast(redraw => redraw.length > 0) ?? ''
               })
               .join('\n')
}

function redact(text: string): string {
    return CREDENTIALS.reduce((redacted, credential) => redacted.replaceAll(credential, '***'), text)
}
