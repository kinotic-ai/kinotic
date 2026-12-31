import { markRaw, type Component } from 'vue'
import { Ban, Check, CircleCheck, CircleDot, CircleSlash, CircleX, Clock, LoaderCircle, TriangleAlert, X } from '@lucide/vue'
import { ExecutionStatus } from '@kinotic-ai/management-api'

/**
 * Maps an ExecutionStatus to the PrimeVue Tag severity it renders with.
 */
export function executionStatusSeverity(status: ExecutionStatus): string {
  let ret: string
  if (status === ExecutionStatus.COMPLETED) {
    ret = 'success'
  } else if (status === ExecutionStatus.RUNNING) {
    ret = 'info'
  } else if (status === ExecutionStatus.FAILED) {
    ret = 'danger'
  } else if (status === ExecutionStatus.WARNING || status === ExecutionStatus.CANCELLED) {
    ret = 'warn'
  } else {
    ret = 'secondary'
  }
  return ret
}

/**
 * How a task or run of each status renders: the badge on its pipeline tile, the circled icon of
 * its ledger row, and the tile behind that icon in a run's summary.
 */
export interface TaskStatusStyle {
  /** The icon inside the status badge on the tile's corner. */
  icon: Component
  /** Classes of the status badge on the tile's corner, null for a task with nothing to report. */
  badge: string | null
  /** The circled icon beside the task's row in the ledger. */
  rowIcon: Component
  /** Classes of the ledger row's icon. */
  row: string
  /** Classes of the tinted tile holding the row icon in a run's summary. */
  tile: string
  /** The class of the task's tile in the pipeline. */
  pipelineTile: string
}

const TASK_STATUS_STYLE: Record<ExecutionStatus, TaskStatusStyle> = {
  [ExecutionStatus.PENDING]: {
    icon: markRaw(Clock),
    badge: null,
    rowIcon: markRaw(CircleDot),
    row: 'text-surface-300 dark:text-surface-600',
    tile: 'bg-surface-100 dark:bg-surface-800',
    pipelineTile: 'tile--pending'
  },
  [ExecutionStatus.RUNNING]: {
    icon: markRaw(LoaderCircle),
    badge: 'bg-surface-0 text-primary-600 dark:bg-surface-900 dark:text-primary-300',
    rowIcon: markRaw(LoaderCircle),
    row: 'animate-spin text-primary-500',
    tile: 'bg-primary-50 dark:bg-primary-500/15',
    pipelineTile: 'tile--running'
  },
  [ExecutionStatus.COMPLETED]: {
    icon: markRaw(Check),
    badge: 'bg-emerald-500 text-white',
    rowIcon: markRaw(CircleCheck),
    row: 'text-emerald-500',
    tile: 'bg-emerald-50 dark:bg-emerald-500/15',
    pipelineTile: 'tile--completed'
  },
  [ExecutionStatus.WARNING]: {
    icon: markRaw(TriangleAlert),
    badge: 'bg-amber-500 text-white',
    rowIcon: markRaw(TriangleAlert),
    row: 'text-amber-500',
    tile: 'bg-amber-50 dark:bg-amber-500/15',
    pipelineTile: 'tile--warning'
  },
  [ExecutionStatus.FAILED]: {
    icon: markRaw(X),
    badge: 'bg-red-500 text-white',
    rowIcon: markRaw(CircleX),
    row: 'text-red-500',
    tile: 'bg-red-50 dark:bg-red-500/15',
    pipelineTile: 'tile--failed'
  },
  [ExecutionStatus.CANCELLED]: {
    icon: markRaw(Ban),
    badge: 'bg-amber-500 text-white',
    rowIcon: markRaw(CircleSlash),
    row: 'text-amber-500',
    tile: 'bg-amber-50 dark:bg-amber-500/15',
    pipelineTile: 'tile--cancelled'
  }
}

/**
 * How a task or run of the given status renders. A status this console does not know, which a newer
 * server can send, renders in the gray of a pending one.
 */
export function taskStatusStyle(status: ExecutionStatus): TaskStatusStyle {
  return TASK_STATUS_STYLE[status] ?? TASK_STATUS_STYLE[ExecutionStatus.PENDING]
}
