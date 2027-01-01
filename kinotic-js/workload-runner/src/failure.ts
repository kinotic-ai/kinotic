import { Kinotic } from '@kinotic-ai/core'
import { log, logError, readableText } from './log.ts'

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
    // credentials go before the cut, so the cut cannot leave part of one behind
    const head = readableText(message).slice(0, MAX_REASON_LENGTH)
    const tail = error instanceof StepFailure ? readableText(error.output) : ''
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
