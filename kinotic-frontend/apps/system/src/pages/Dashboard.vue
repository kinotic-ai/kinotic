<template>
  <div>
    <PageHeader title="Dashboard" description="The system at a glance, and what needs a system user.">
      <template #actions>
        <Button label="Refresh" icon="pi pi-refresh" severity="secondary" outlined :loading="loading" @click="load" />
      </template>
    </PageHeader>

    <Message v-if="error" severity="error" :closable="false" class="mb-4">{{ error }}</Message>

    <!-- The page reads in order of what a system user acts on: what needs me, the system's vital
         signs, how healthy it has been, then what happened -->
    <div class="flex flex-col gap-4">
      <AttentionList :items="attention" @changed="load" />

      <div class="grid grid-cols-2 gap-4 md:grid-cols-3 xl:grid-cols-5">
        <StatCard v-for="stat in stats" :key="stat.label" :icon="stat.icon" :tint="stat.tint" :label="stat.label"
                  :value="stat.tag ? undefined : stat.value" :detail="stat.detail" :to="stat.to" :loading="loading && stat.value === '—'">
          <template v-if="stat.heartbeat !== undefined" #icon>
            <HeartbeatIcon :state="stat.heartbeat" :size="20" :stroke-width="1.75" />
          </template>
          <template v-if="stat.tag" #default>
            <Tag :value="stat.value" :severity="stat.tag" />
          </template>
        </StatCard>
      </div>

      <div class="grid gap-4 lg:grid-cols-3">
        <WorkloadStateCard :tint="TINTS.ink" :workloads="workloads" description="Every workload in the system." view-all-to="/workloads" />

        <JobRunsByDayChart :tint="TINTS.ink" :runs="runs" view-all-to="/jobs" />

        <DashboardSection :icon="Gauge" :tint="TINTS.ink" title="Worker capacity"
                          description="Allocated on the nodes that are online." link-to="/worker-nodes" link-label="Nodes">
          <div class="p-5">
            <div v-if="nodes.length === 0" class="py-6 text-center text-sm text-muted-color">
              No worker nodes registered
            </div>
            <div v-else-if="onlineNodes.length === 0" class="py-6 text-center text-sm text-muted-color">
              None of the {{ nodes.length }} registered worker nodes are online
            </div>
            <CapacityRows v-else :capacity="capacity" />
            <div class="mt-4 flex flex-wrap gap-x-4 gap-y-1 text-xs text-muted-color">
              <span v-for="state in nodeStates" :key="state.label" class="flex items-center gap-1.5">
                <span class="h-2.5 w-2.5 rounded-full" :style="{ background: state.color }" />
                {{ state.label }} <b class="font-semibold text-color">{{ state.count }}</b>
              </span>
            </div>
          </div>
        </DashboardSection>
      </div>

      <RecentRunsTable :tint="TINTS.ink" :runs="recentRuns" :scope="{}" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, onMounted, ref, type Component } from 'vue'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import { Boxes, Building2, Gauge, LaptopMinimalCheck, Server } from '@lucide/vue'

import { Direction, Kinotic, Order, type Page, Pageable, Sort } from '@kinotic-ai/core'
import { ExecutionStatus, WorkloadStatus, type Alert, type JobRun, type Workload } from '@kinotic-ai/management-api'
import type { KinoticClusterInfo, VmNode } from '@kinotic-ai/system-api'
import { DashboardSection, HeartbeatIcon, DatetimeUtil, PageHeader, StatCard, TINTS, accentColor, errorMessage, isDark,
         HEARTBEAT_TINTS, HeartbeatState } from '@kinotic-ai/frontend-common'
import { scanJobRuns } from '@kinotic-ai/frontend-common/management'

import AttentionList from '@/components/AttentionList.vue'
import CapacityRows from '@/components/CapacityRows.vue'
import JobRunsByDayChart from '@/components/JobRunsByDayChart.vue'
import RecentRunsTable from '@/components/RecentRunsTable.vue'
import WorkloadStateCard from '@/components/WorkloadStateCard.vue'
import { systemAttention } from '@/util/attention'
import { NodeHealth, capacityOf, clusterHeartbeat as clusterHeartbeatOf, loadNodes, nodeHealth } from '@/util/nodes'
import { scanWorkloads } from '@/util/workloads'

const DAY_MS = 24 * 60 * 60 * 1000
/** How far back the runs chart and the recent-runs list look. */
const RUN_WINDOW_DAYS = 7
const RECENT_RUN_COUNT = 5
/** How many of the system's alerts one request reads. */
const ALERT_PAGE_SIZE = 50
const NEWEST_ALERTS_FIRST = new Sort()
// the id orders alerts raised in the same millisecond, so a cursor tells them apart
NEWEST_ALERTS_FIRST.orders = [new Order('created', Direction.DESC), new Order('id', Direction.ASC)]

const cluster = ref<KinoticClusterInfo | null>(null)
const nodes = ref<VmNode[]>([])
const workloads = ref<Workload[]>([])
const runs = ref<JobRun[]>([])
const alerts = ref<Alert[]>([])
const organizationCount = ref<number | null>(null)
const loading = ref(false)
const error = ref<string | null>(null)

// A workload can only be placed on a node in its desired state, so the free capacity of a node
// that is draining or unreachable is not the system's to hand out — counting it reports headroom
// no placement can actually use.
const placeableNodes = computed(() => nodes.value.filter(node => node.state.reconciled))
const capacity = computed(() => capacityOf(placeableNodes.value))
const onlineNodes = computed(() => nodes.value.filter(node => nodeHealth(node) === NodeHealth.ONLINE))

const nodeStates = computed(() => {
  const count = (health: NodeHealth) => nodes.value.filter(node => nodeHealth(node) === health).length
  return [
    { label: 'Online', count: count(NodeHealth.ONLINE), color: accentColor('green', isDark.value) },
    { label: 'Draining', count: count(NodeHealth.DRAINING), color: accentColor('amber', isDark.value) },
    { label: 'Unreachable', count: count(NodeHealth.UNREACHABLE), color: accentColor('red', isDark.value) }
  ]
})

const attention = computed(() => systemAttention(cluster.value, nodes.value, workloads.value, runs.value, alerts.value))

const recentRuns = computed(() => runs.value.slice(0, RECENT_RUN_COUNT))

interface Stat {
  label: string
  value: string
  detail: string
  /** Renders the value as a Tag of this severity instead of a number. */
  tag?: string
  to: string
  icon?: Component
  /** Shows a HeartbeatIcon in this state in place of the icon. */
  heartbeat?: HeartbeatState
  /** One of TINTS. */
  tint: string
}

const clusterHeartbeat = computed(() => clusterHeartbeatOf(cluster.value))

const stats = computed<Stat[]>(() => {
  const running = workloads.value.filter(workload => workload.status === WorkloadStatus.RUNNING).length
  const dayAgo = Date.now() - DAY_MS
  const today = runs.value.filter(run => (DatetimeUtil.toEpochMillis(run.started) ?? 0) >= dayAgo)
  const runningRuns = runs.value.filter(run => run.status === ExecutionStatus.RUNNING).length
  const failed = workloads.value.filter(workload => workload.status === WorkloadStatus.FAILED)
  const failedWorkloads = failed.length
  const failedSystemWorkloads = failed.filter(workload => !workload.organizationId).length
  const failedToday = today.filter(run => run.status === ExecutionStatus.FAILED)
  const warnedToday = today.filter(run => run.status === ExecutionStatus.WARNING)
  const offlineNodes = nodes.value.length - onlineNodes.value.length
  return [
    {
      label: 'Cluster',
      value: cluster.value?.clusterState ?? '—',
      detail: cluster.value ? `${cluster.value.serverNodeCount} server nodes` : 'Whether the cluster is serving requests',
      tag: cluster.value ? (cluster.value.active ? 'success' : 'danger') : 'secondary',
      to: '/cluster',
      heartbeat: clusterHeartbeat.value,
      tint: HEARTBEAT_TINTS[clusterHeartbeat.value]
    },
    {
      label: 'Worker nodes',
      value: nodes.value.length === 0 && !loading.value ? '0' : `${onlineNodes.value.length} / ${nodes.value.length}`,
      detail: offlineNodes > 0 ? `online · ${offlineNodes} not online` : 'online, of those registered',
      to: '/worker-nodes',
      icon: markRaw(Server),
      // none online stops placement altogether; some offline is a warning
      tint: nodes.value.length > 0 && onlineNodes.value.length === 0 ? TINTS.red : offlineNodes > 0 ? TINTS.orange : TINTS.ink
    },
    {
      label: 'Workloads',
      value: `${running}`,
      detail: failedWorkloads > 0 ? `running of ${workloads.value.length} · ${failedWorkloads} failed` : `running of ${workloads.value.length}`,
      to: '/workloads',
      icon: markRaw(Boxes),
      // an organization's failed workload is its own to fix, so only the system's own alarm
      tint: failedSystemWorkloads > 0 ? TINTS.red : TINTS.ink
    },
    {
      label: 'Jobs · 24 h',
      value: `${today.length}`,
      detail: [
        ...(failedToday.length > 0 ? [`${failedToday.length} failed`] : []),
        ...(warnedToday.length > 0 ? [`${warnedToday.length} with a warning`] : []),
        `${runningRuns} running now`
      ].join(' · '),
      to: '/jobs',
      icon: markRaw(LaptopMinimalCheck),
      // only a system job is the system user's to fix
      tint: failedToday.some(run => !run.organizationId) ? TINTS.red
          : warnedToday.some(run => !run.organizationId) ? TINTS.orange : TINTS.ink
    },
    {
      label: 'Organizations',
      value: organizationCount.value?.toString() ?? '—',
      detail: 'registered in the system',
      to: '/organizations',
      icon: markRaw(Building2),
      tint: TINTS.ink
    }
  ]
})

// Read by cursor: an alert that clears between two reads moves no other alert out of the pages still to come
async function loadAlerts(): Promise<Alert[]> {
  const ret: Alert[] = []
  let cursor: string | null = null
  do {
    const page: Page<Alert> = await Kinotic.systemAlerts.findAll(Pageable.createWithCursor(cursor, ALERT_PAGE_SIZE, NEWEST_ALERTS_FIRST))
    ret.push(...(page.content ?? []))
    cursor = page.cursor ?? null
  } while (cursor !== null)
  return ret
}

// Each source loads on its own so one that fails leaves the others standing
async function load() {
  loading.value = true
  error.value = null
  const failures: string[] = []
  await Promise.all([
    Kinotic.clusterInfo.getClusterInfo().then(info => { cluster.value = info })
           .catch(err => failures.push(errorMessage(err, 'Failed to load cluster info'))),
    loadNodes().then(list => { nodes.value = list })
               .catch(err => failures.push(errorMessage(err, 'Failed to load worker nodes'))),
    scanWorkloads({}).then(list => { workloads.value = list })
                     .catch(err => failures.push(errorMessage(err, 'Failed to load workloads'))),
    scanJobRuns({ startedSince: new Date(Date.now() - RUN_WINDOW_DAYS * DAY_MS).toISOString() }).then(list => { runs.value = list })
                                                                  .catch(err => failures.push(errorMessage(err, 'Failed to load job runs'))),
    loadAlerts().then(list => { alerts.value = list })
           .catch(err => failures.push(errorMessage(err, 'Failed to load alerts'))),
    Kinotic.systemOrganizations.countOrganizations().then(count => { organizationCount.value = count })
           .catch(() => { /* the tile shows an em dash */ })
  ])
  error.value = failures.length > 0 ? failures.join('. ') : null
  loading.value = false
}

onMounted(load)
</script>
