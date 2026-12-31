import { Kinotic } from '@kinotic-ai/core'
import { AlertType, ExecutionStatus, WatchedType, WorkloadStatus, type Alert, type JobRun, type Organization, type Workload } from '@kinotic-ai/management-api'
import type { KinoticClusterInfo, VmNode } from '@kinotic-ai/system-api'
import { DatetimeUtil, shortSha, withoutExceptionPrefix } from '@kinotic-ai/frontend-common'
import { AttentionType } from './AttentionType'
import { NodeHealth, nodeHealth, nodeUnreachable as nodeMark } from './nodes'
import { scopePath, type Scope } from './scope'
import { nodeUnreachable } from './workloads'

/** What a system user can do about an item from the list itself. */
export interface AttentionAction {
    label: string
    /** What the list says once the action is done. */
    done: string
    run: () => Promise<unknown>
}

/** One thing a system user has to look at, and where it is handled. */
export interface AttentionItem {
    kind: AttentionType
    /** What it is, in a few words: the project, workload or node it concerns. */
    title: string
    /** A short tag beside the title, such as the commit a deploy run was for. */
    badge: string | null
    /** Whose it is: the organization, application and project it belongs to, when the scope shown is wider. */
    owner: string | null
    /** Why it needs looking at, in one line. */
    reason: string | null
    /** When it happened, relative to now. */
    when: string
    to: string
    /** The fix the list offers for it, or null when it is handled only on its page. */
    action: AttentionAction | null
}

// A full commit sha reads as noise in a one-line title; its first characters identify it
const FULL_SHA = /\b[0-9a-f]{40}\b/

/** How many runs and workloads of each kind a list names before it stops. */
const MAX_PER_KIND = 5

function relative(timestamp: string | null): string {
    return timestamp ? DatetimeUtil.formatRelativeDate(timestamp) : ''
}

/** The short form of the commit sha a run's description names, or null when it names none. */
function shortShaIn(description: string | null): string | null {
    const sha = description?.match(FULL_SHA)?.[0]
    return sha ? shortSha(sha) : null
}

function ownerOf(run: { organizationId: string | null; applicationId: string | null; projectId?: string | null }, scope: Scope): string {
    const parts: string[] = []
    if (!scope.organizationId && run.organizationId) parts.push(run.organizationId)
    if (!scope.applicationId && run.applicationId) parts.push(run.applicationId)
    if (!scope.projectId && run.projectId) parts.push(run.projectId)
    return parts.length > 0 ? parts.join(' / ') : (run.organizationId ? 'organization' : 'system')
}

// A job's latest run supersedes its earlier ones, so only a job whose latest run ended in the status still has it to
// look at; runs arrive newest first, and a job is its name within the organization, application and project it runs for
function runsEndedIn(status: ExecutionStatus, kind: AttentionType, runs: JobRun[], scope: Scope): AttentionItem[] {
    const latest = new Map<string, JobRun>()
    for (const run of runs) {
        const job = [run.organizationId, run.applicationId, run.projectId, run.name].map(part => part ?? '').join('/')
        if (!latest.has(job)) {
            latest.set(job, run)
        }
    }
    return [...latest.values()]
               .filter(run => run.status === status)
               .slice(0, MAX_PER_KIND)
               .map(run => ({
                   kind,
                   // the run concerns its project; the commit it deployed rides beside it
                   title: run.projectId ?? (run.description ?? run.name).replace(FULL_SHA, sha => shortSha(sha)),
                   badge: run.projectId ? shortShaIn(run.description) : null,
                   // the title already names the project, so the owner stops at its application
                   owner: ownerOf({ ...run, projectId: null }, scope),
                   reason: run.error ? withoutExceptionPrefix(run.error) : null,
                   when: relative(run.started),
                   to: `${scopePath(scope)}/jobs/${encodeURIComponent(run.id ?? '')}`,
                   // a system job is started by name; an organization's run is started by what it deploys
                   action: run.organizationId ? null : {
                       label: 'Run again',
                       done: `Started ${run.name} again`,
                       run: () => Kinotic.systemJobs.startSystemJob(run.name)
                   }
               }))
}

// A deploy run waits on the foreground workloads it starts for its project and reports their failure as its own
function reportedByDeployRun(workload: Workload): boolean {
    return !workload.detached && (workload.state?.parent?.startsWith(`${WatchedType.PROJECT_DEPLOYMENT}:`) ?? false)
}

function failedWorkloads(workloads: Workload[], scope: Scope): AttentionItem[] {
    return workloads.filter(workload => workload.status === WorkloadStatus.FAILED && !reportedByDeployRun(workload))
                    .slice(0, MAX_PER_KIND)
                    .map(workload => ({
                        kind: AttentionType.FAILED_WORKLOAD,
                        title: workload.name,
                        badge: null,
                        owner: ownerOf(workload, scope),
                        reason: workload.exitCode !== null ? `Exited with code ${workload.exitCode}` : null,
                        when: relative(workload.created),
                        to: `${scopePath(scope)}/workloads/${encodeURIComponent(workload.id ?? '')}`,
                        action: null
                    }))
}

function unreachableWorkloads(workloads: Workload[], scope: Scope): AttentionItem[] {
    return workloads.map(workload => ({ workload, unreachable: nodeUnreachable(workload) }))
                    .filter(({ unreachable }) => unreachable !== undefined)
                    .slice(0, MAX_PER_KIND)
                    .map(({ workload, unreachable }) => ({
                        kind: AttentionType.WORKLOAD_ON_SILENT_NODE,
                        title: workload.name,
                        badge: null,
                        owner: ownerOf(workload, scope),
                        reason: unreachable?.message ?? null,
                        when: unreachable ? relative(unreachable.since) : '',
                        to: `${scopePath(scope)}/workloads/${encodeURIComponent(workload.id ?? '')}`,
                        action: null
                    }))
}

function unfitNodes(nodes: VmNode[]): AttentionItem[] {
    const ret: AttentionItem[] = []
    for (const node of nodes) {
        const health = nodeHealth(node)
        if (health === NodeHealth.UNREACHABLE) {
            ret.push({
                kind: AttentionType.UNREACHABLE_NODE,
                title: node.name,
                badge: null,
                owner: null,
                reason: nodeMark(node)?.message ?? 'Missed its heartbeat; nothing new is placed on it',
                when: node.lastSeen ? `last seen ${relative(node.lastSeen)}` : '',
                to: `/worker-nodes/${encodeURIComponent(node.id)}`,
                action: null
            })
        } else if (health === NodeHealth.DRAINING) {
            ret.push({
                kind: AttentionType.DRAINING_NODE,
                title: node.name,
                badge: null,
                owner: null,
                reason: node.healthMessage ?? 'Nothing new is placed on it',
                when: '',
                to: `/worker-nodes/${encodeURIComponent(node.id)}`,
                action: null
            })
        }
    }
    return ret
}

// An alert stays listed while its problem lasts; one a system user acknowledged says so and offers nothing more
function refusedPlacements(alerts: Alert[], nodes: VmNode[]): AttentionItem[] {
    return alerts.filter(alert => alert.type === AlertType.PLACEMENT_REFUSED)
                 .map(alert => ({
                     kind: AttentionType.PLACEMENT_REFUSED,
                     title: alert.subjectId
                         ? (nodes.find(node => node.id === alert.subjectId)?.name ?? alert.subjectId)
                         : 'No worker node has room',
                     badge: alert.acknowledged ? 'acknowledged' : null,
                     owner: null,
                     reason: alert.reason,
                     when: relative(alert.created),
                     to: alert.subjectId ? `/worker-nodes/${encodeURIComponent(alert.subjectId)}` : '/worker-nodes',
                     action: alert.acknowledged ? null : {
                         label: 'Acknowledge',
                         done: 'Alert acknowledged',
                         run: () => Kinotic.systemAlerts.acknowledge(alert.id)
                     }
                 }))
}

// A rolling upgrade that stalls leaves a node on another version than the rest
function versionSkew(cluster: KinoticClusterInfo | null): AttentionItem[] {
    const ret: AttentionItem[] = []
    if (cluster) {
        const byVersion = new Map<string | null, number>()
        for (const node of cluster.nodes) {
            byVersion.set(node.version, (byVersion.get(node.version) ?? 0) + 1)
        }
        const common = [...byVersion.entries()].sort((a, b) => b[1] - a[1])[0]?.[0]
        for (const node of cluster.nodes) {
            if (common !== undefined && node.version !== common) {
                ret.push({
                    kind: AttentionType.VERSION_SKEW,
                    title: `${node.serverName} node ${node.nodeId}`,
                    badge: null,
                    owner: null,
                    reason: `Runs ${node.version ?? 'an unknown version'}; the other server nodes run ${common ?? 'an unknown version'}`,
                    when: '',
                    to: '/cluster',
                    action: null
                })
            }
        }
    }
    return ret
}

/**
 * What a system user can act on across the system, failures first: the system jobs whose latest run failed, the
 * system's own failed workloads and alerts, the system jobs whose latest run ended with a warning, and the worker
 * nodes, the workloads they strand and the server nodes that need a system user.
 */
export function systemAttention(cluster: KinoticClusterInfo | null, nodes: VmNode[], workloads: Workload[],
                                  runs: JobRun[], alerts: Alert[]): AttentionItem[] {
    const scope: Scope = {}
    // an organization's runs and failed workloads are its own to fix, and its overview shows them
    const systemRuns = runs.filter(run => !run.organizationId)
    return [
        ...runsEndedIn(ExecutionStatus.FAILED, AttentionType.FAILED_RUN, systemRuns, scope),
        ...failedWorkloads(workloads.filter(workload => !workload.organizationId), scope),
        ...refusedPlacements(alerts, nodes),
        ...runsEndedIn(ExecutionStatus.WARNING, AttentionType.RUN_WITH_WARNING, systemRuns, scope),
        ...unreachableWorkloads(workloads, scope),
        ...unfitNodes(nodes),
        ...versionSkew(cluster)
    ]
}

/**
 * What needs looking at within one organization, failures first: its jobs whose latest run failed, its failed
 * workloads, its jobs whose latest run ended with a warning, and its workloads on unresponsive nodes.
 */
export function organizationAttention(organization: Organization, workloads: Workload[], runs: JobRun[]): AttentionItem[] {
    const scope: Scope = { organizationId: organization.id ?? '' }
    return [
        ...runsEndedIn(ExecutionStatus.FAILED, AttentionType.FAILED_RUN, runs, scope),
        ...failedWorkloads(workloads, scope),
        ...runsEndedIn(ExecutionStatus.WARNING, AttentionType.RUN_WITH_WARNING, runs, scope),
        ...unreachableWorkloads(workloads, scope)
    ]
}
