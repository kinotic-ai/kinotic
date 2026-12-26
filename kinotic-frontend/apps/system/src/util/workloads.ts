import { Direction, Kinotic, Order, Pageable, Sort } from '@kinotic-ai/core'
import { StatusConditionType, WorkloadFailureType, WorkloadStatus, findStatusCondition, type StatusCondition, type Workload } from '@kinotic-ai/management-api'
import type { Scope } from './scope'

/**
 * How many workloads a scan reads. A system with more is undercounted until a server-side
 * aggregation exists.
 */
export const WORKLOAD_SCAN_LIMIT = 1000

const SCAN_PAGE_SIZE = 100

/** The organization filter value that keeps the system's own workloads, the ones with no organization. */
export const SYSTEM_ONLY = 'system'

/** The states in the order every breakdown lists them. */
export const WORKLOAD_STATES: WorkloadStatus[] = [
    WorkloadStatus.RUNNING,
    WorkloadStatus.STARTING,
    WorkloadStatus.RESTARTING,
    WorkloadStatus.PENDING,
    WorkloadStatus.STOPPING,
    WorkloadStatus.STOPPED,
    WorkloadStatus.FAILED
]

/** What narrows a scan beyond its scope. */
export interface WorkloadScanOptions {
    /** Keeps only the workloads that belong to no organization, the system's own. */
    systemOnly?: boolean
    /** Keeps only the workloads placed on this node. */
    nodeId?: string
}

/** Maps a workload status to the PrimeVue Tag severity it renders with. */
export function workloadSeverity(status: WorkloadStatus): string {
    let ret: string
    if (status === WorkloadStatus.RUNNING) {
        ret = 'success'
    } else if (status === WorkloadStatus.STARTING || status === WorkloadStatus.PENDING) {
        ret = 'info'
    } else if (status === WorkloadStatus.RESTARTING || status === WorkloadStatus.STOPPING) {
        ret = 'warn'
    } else if (status === WorkloadStatus.FAILED) {
        ret = 'danger'
    } else {
        ret = 'secondary'
    }
    return ret
}

/** Whether a workload is still assigned to its node: started and not yet ended, a pending stop included. */
export function runOpen(status: WorkloadStatus): boolean {
    return status === WorkloadStatus.STARTING || status === WorkloadStatus.RUNNING
        || status === WorkloadStatus.RESTARTING || status === WorkloadStatus.STOPPING
}

/** Whether a workload can be asked to stop: assigned to its node and not already stopping. */
export function canStopRun(status: WorkloadStatus): boolean {
    return runOpen(status) && status !== WorkloadStatus.STOPPING
}

/**
 * The mark the orchestrator left on a workload whose node stopped answering, or undefined when the
 * node has answered for it since. The status is then the last the node reported, not what it is doing.
 */
export function nodeUnreachable(workload: Workload): StatusCondition | undefined {
    return findStatusCondition(workload.state.conditions, StatusConditionType.NODE_UNREACHABLE)
}

const FAILURE_LABELS: Record<WorkloadFailureType, string> = {
    [WorkloadFailureType.EXITED]: 'The VM exited with a failure',
    [WorkloadFailureType.IMAGE_PULL]: 'The image could not be pulled',
    [WorkloadFailureType.START_REFUSED]: 'The node could not start the VM',
    [WorkloadFailureType.NODE_LOST]: 'The VM ended with its node'
}

/**
 * Why a restarting workload's last run ended and when its node starts it again, e.g. "The VM exited
 * with a failure with code 1; restart 3 at 10:42:07"; null for a workload that is not restarting.
 */
export function workloadRestart(workload: Workload): string | null {
    let ret: string | null = null
    if (workload.status === WorkloadStatus.RESTARTING) {
        ret = describeFailure(workload)
        if (workload.restartAt !== null) {
            ret += `; restart ${workload.restartCount + 1} at ${new Date(workload.restartAt).toLocaleTimeString()}`
        }
    }
    return ret
}

/**
 * Why a failed run failed, as a sentence with the exit code and the workload's own reason or the
 * node's detail where the run has them, e.g. "The image could not be pulled: pull access denied for acme/api"; null for a run that
 * has not failed.
 */
export function workloadFailure(workload: Workload): string | null {
    let ret: string | null = null
    if (workload.status === WorkloadStatus.FAILED) {
        ret = describeFailure(workload)
    }
    return ret
}

function describeFailure(workload: Workload): string {
    const failure = workload.failure
    let ret = failure ? FAILURE_LABELS[failure.type] : 'The VM failed'
    if (workload.exitCode !== null) {
        ret += ` with code ${workload.exitCode}`
    }
    // what the workload said of itself before it exited tells more than what its node saw
    const detail = workload.failureReason ?? failure?.message
    if (detail) {
        ret += `: ${detail}`
    }
    return ret
}

/** A state's name as a word, e.g. Running. */
export function workloadStateLabel(status: WorkloadStatus): string {
    return status.charAt(0) + status.slice(1).toLowerCase()
}

export function countByStatus(workloads: Workload[]): Record<WorkloadStatus, number> {
    const ret = Object.fromEntries(WORKLOAD_STATES.map(state => [state, 0])) as Record<WorkloadStatus, number>
    for (const workload of workloads) {
        ret[workload.status] += 1
    }
    return ret
}

/**
 * Whether the deployment job started the workload for the project. ProjectDeployJobDefinitionFactory
 * names the sync, publish and runtime workloads it starts after the project, which is the only
 * record of the project a workload carries.
 */
export function belongsToProject(workload: Workload, projectId: string): boolean {
    return workload.name === `project-sync-${projectId}`
        || workload.name === `project-ui-publish-${projectId}`
        || workload.name.startsWith(`project-runtime-${projectId}-`)
}

/** The image without its registry host, as the tables show it. */
export function shortImage(image: string): string {
    return image.replace(/^[^/]+\.[^/]+\//, '')
}

function term(field: string, value: string): string {
    return `${field}:"${value.replace(/["\\]/g, '\\$&')}"`
}

/**
 * Every workload in the scope, newest first, narrowed further by the options. The organization,
 * application and node narrow the search server-side; the project is matched by name on what
 * comes back.
 */
export async function scanWorkloads(scope: Scope, options: WorkloadScanOptions = {}): Promise<Workload[]> {
    const terms: string[] = []
    if (scope.organizationId) terms.push(term('organizationId', scope.organizationId))
    if (scope.applicationId) terms.push(term('applicationId', scope.applicationId))
    if (options.nodeId) terms.push(term('nodeId', options.nodeId))
    if (options.systemOnly) terms.push('NOT _exists_:organizationId')
    // a query_string of negative clauses alone matches nothing, so the match-all anchors it
    const query = terms.length > 0 ? ['*:*', ...terms].join(' AND ') : null
    const sort = new Sort()
    sort.orders = [new Order('created', Direction.DESC)]
    const ret: Workload[] = []
    for (let pageNumber = 0; ret.length < WORKLOAD_SCAN_LIMIT; pageNumber++) {
        const pageable = Pageable.create(pageNumber, SCAN_PAGE_SIZE, sort)
        const page = query
            ? await Kinotic.workloads.search(query, pageable)
            : await Kinotic.workloads.findAll(pageable)
        const content = page.content ?? []
        ret.push(...content)
        if (content.length < SCAN_PAGE_SIZE) {
            break
        }
    }
    const projectId = scope.projectId
    return projectId ? ret.filter(workload => belongsToProject(workload, projectId)) : ret
}
