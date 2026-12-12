import type { WorkloadFailureType } from '@/api/model/workload/WorkloadFailureType'

/**
 * Why a workload's run failed.
 */
export interface WorkloadFailure {

    /** What sort of failure it was. */
    type: WorkloadFailureType

    /** The error the node or the server met, in its own words, or null when the type says all there is. */
    message: string | null
}
