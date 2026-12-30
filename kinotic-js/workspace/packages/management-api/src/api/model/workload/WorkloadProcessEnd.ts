import type { WorkloadProcessEndType } from '@/api/model/workload/WorkloadProcessEndType'

/**
 * How the process a workload's VM exists to run ended, as the software in the guest reports it.
 */
export interface WorkloadProcessEnd {

    /** What ended it. */
    type: WorkloadProcessEndType

    /** The code it ended with, 128 plus the signal number for a signal. */
    exitCode: number

    /** The last error it printed, or its last line when it printed none, or null when it printed nothing. */
    message: string | null
}
