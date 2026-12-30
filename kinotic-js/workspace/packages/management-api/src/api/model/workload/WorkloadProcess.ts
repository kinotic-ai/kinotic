import type { WorkloadProcessEnd } from '@/api/model/workload/WorkloadProcessEnd'

/**
 * What the process a workload's VM exists to run is doing, as the software in the guest reports it: one
 * VM may run a process many times over.
 */
export interface WorkloadProcess {

    /** The commit the process was started from, or null when the guest names none. */
    commitSha: string | null

    /** Whether the process is up; false while it starts and while it waits to be started again. */
    up: boolean

    /** How the process last ended on its own, or null when it has not since it last stayed up for ten minutes. */
    lastEnd: WorkloadProcessEnd | null

    /** How many times in a row the process has ended without staying up for ten minutes. */
    crashCount: number
}
