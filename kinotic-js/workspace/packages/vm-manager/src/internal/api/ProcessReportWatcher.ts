import { closeSync, constants, fstatSync, openSync, readSync, type StatsListener, unwatchFile, watchFile } from 'node:fs'
import { type Workload, type WorkloadProcess, WorkloadStatus } from '@kinotic-ai/management-api'

const POLL_MS = 1_000

// Several times what a report takes, so a guest cannot have the node read a file of any size
const MAX_REPORT_BYTES = 4_096

const COMMIT_SHA = /^[0-9a-f]{7,64}$/

interface WatchedReport {
    file: string
    listener: StatsListener
}

/**
 * Follows what the software in each guest reports of its process, through a file the guest writes in a
 * directory of its own on the host, and records it on the workload as {@link Workload#process}.
 *
 * The guest is untrusted: a file that is not a plain one, is longer than a report, or holds anything but
 * a report is read as no report.
 */
export class ProcessReportWatcher {

    private readonly watched = new Map<string, WatchedReport>()
    private readonly onRecorded: (workload: Workload) => void

    /**
     * @param onRecorded called with a workload once a new report has been recorded on it
     */
    constructor(onRecorded: (workload: Workload) => void) {
        this.onRecorded = onRecorded
    }

    /**
     * Records the workload's latest report, and every later one while its VM runs, until
     * {@link unwatch}. Watching a workload again replaces the file it was watched through.
     *
     * @param workload the workload whose guest reports
     * @param file host path of the file the guest writes, which need not exist yet
     */
    public watch(workload: Workload, file: string): void {
        this.unwatch(workload.id!)
        const listener = (): void => this.record(workload, file)
        this.watched.set(workload.id!, { file, listener })
        // polled, since not every filesystem shared with a guest raises events on the host
        watchFile(file, { interval: POLL_MS }, listener)
        this.record(workload, file)
    }

    /**
     * Stops following the workload's report. Does nothing for a workload that is not watched.
     */
    public unwatch(workloadId: string): void {
        const watched = this.watched.get(workloadId)
        if (watched !== undefined) {
            unwatchFile(watched.file, watched.listener)
            this.watched.delete(workloadId)
        }
    }

    private record(workload: Workload, file: string): void {
        const live = workload.status === WorkloadStatus.STARTING || workload.status === WorkloadStatus.RUNNING
        const report = live ? ProcessReportWatcher.read(file) : null
        if (report !== null && JSON.stringify(report) !== JSON.stringify(workload.process ?? null)) {
            workload.process = report
            this.onRecorded(workload)
        }
    }

    private static read(file: string): WorkloadProcess | null {
        let ret: WorkloadProcess | null = null
        let descriptor: number | null = null
        try {
            // the guest could have put a symlink to a host file there, or a pipe that never answers
            descriptor = openSync(file, constants.O_RDONLY | constants.O_NOFOLLOW | constants.O_NONBLOCK)
            if (fstatSync(descriptor).isFile()) {
                const buffer = Buffer.alloc(MAX_REPORT_BYTES)
                ret = ProcessReportWatcher.parse(buffer.toString('utf-8', 0, readSync(descriptor, buffer, 0, MAX_REPORT_BYTES, 0)))
            }
        } catch {
            // no report yet, or nothing that can be read as one
        } finally {
            if (descriptor !== null) {
                closeSync(descriptor)
            }
        }
        return ret
    }

    private static parse(content: string): WorkloadProcess | null {
        const { commitSha = null, up, exitCode = null, crashCount } = JSON.parse(content)
        const valid = (commitSha === null || (typeof commitSha === 'string' && COMMIT_SHA.test(commitSha)))
            && typeof up === 'boolean'
            && (exitCode === null || (Number.isInteger(exitCode) && exitCode >= 0 && exitCode <= 255))
            && Number.isInteger(crashCount) && crashCount >= 0 && crashCount <= 1_000_000
        return valid ? { commitSha, up, exitCode, crashCount } : null
    }
}
