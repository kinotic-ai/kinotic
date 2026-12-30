import { renameSync, writeFileSync } from 'node:fs'
import { logError } from './log.ts'

/**
 * What the supervisor knows of the microservice process, which the node passes on to the
 * system server.
 */
export interface ProcessReport {
    /** The commit the process was started from, or null when the checkout names none. */
    commitSha: string | null
    /** Whether the process is up: started, and past the moments in which one that cannot start ends. */
    up: boolean
    /** How the last crash ended, 128 plus the signal number for a signal; null without one. */
    exitCode: number | null
    /** How many times in a row the process has ended soon after it started. */
    crashCount: number
}

const statusFile = process.env.KINOTIC_STATUS_FILE

/**
 * Writes the report to the file the node named in KINOTIC_STATUS_FILE, replacing the last one
 * atomically (write + rename). Does nothing when the node named none.
 */
export function reportProcess(report: ProcessReport): void {
    if (statusFile) {
        try {
            writeFileSync(`${statusFile}.tmp`, JSON.stringify(report))
            renameSync(`${statusFile}.tmp`, statusFile)
        } catch (error) {
            // the microservice runs on whether or not the node can be told
            logError(`[workload-runner] could not report the microservice's state: ${error}`)
        }
    }
}
