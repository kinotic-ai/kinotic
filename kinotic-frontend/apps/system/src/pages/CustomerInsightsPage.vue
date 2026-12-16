<template>
  <div class="flex flex-col">
    <PageHeader title="Customer insights"
                description="How far each organization has come with Kinotic and how active it is, from the daily activity rollup." />

    <Message v-if="summary && !summary.enabled" severity="info" class="mb-4" :closable="false">
      Customer insights are recorded only while the system's <code>kinotic.cloud</code> feature flag is on.
    </Message>

    <!-- the funnel: each step counts the organizations that reached it -->
    <section v-if="summary"
             class="mb-4 grid grid-cols-2 gap-3 rounded-xl border border-surface-200 bg-surface-0 px-5 py-4 md:grid-cols-4 dark:border-surface-700 dark:bg-surface-800/30">
      <div v-for="step in funnel" :key="step.label" class="flex items-center gap-3">
        <span :class="['flex h-10 w-10 shrink-0 items-center justify-center rounded-lg', step.tint]">
          <component :is="step.icon" :size="18" :stroke-width="1.75" aria-hidden="true" />
        </span>
        <div class="leading-tight">
          <div class="text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">{{ step.label }}</div>
          <div class="mt-0.5 text-lg font-semibold tabular-nums text-surface-950 dark:text-surface-0">
            {{ step.count }}
            <span v-if="step.share !== null" class="ml-1 text-xs font-medium text-muted-color">{{ step.share }}%</span>
          </div>
        </div>
      </div>
    </section>

    <!-- where and on what the founders signed up -->
    <section v-if="summary" class="mb-4 grid gap-3 md:grid-cols-2">
      <div class="rounded-xl border border-surface-200 bg-surface-0 px-5 py-4 dark:border-surface-700 dark:bg-surface-800/30">
        <div class="mb-2 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">Signed up from</div>
        <ul class="flex flex-col gap-1.5">
          <li v-for="row in countries" :key="row.label" class="flex items-center justify-between text-sm">
            <span class="text-surface-700 dark:text-surface-200">{{ row.label }}</span>
            <span class="tabular-nums text-surface-950 dark:text-surface-0">{{ row.count }}</span>
          </li>
        </ul>
      </div>
      <div class="rounded-xl border border-surface-200 bg-surface-0 px-5 py-4 dark:border-surface-700 dark:bg-surface-800/30">
        <div class="mb-2 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">Signed up on</div>
        <ul class="flex flex-col gap-1.5">
          <li v-for="row in devices" :key="row.label" class="flex items-center justify-between text-sm">
            <span class="text-surface-700 dark:text-surface-200">{{ row.label }}</span>
            <span class="tabular-nums text-surface-950 dark:text-surface-0">{{ row.count }}</span>
          </li>
        </ul>
      </div>
    </section>

    <CrudTable
      ref="crudTable"
      :headers="headers"
      :data-source="dataSource"
      :search="tableSearch"
      :is-show-add-new="false"
      :disable-modifications="true"
      :enable-row-hover="true"
      :default-sort="DEFAULT_SORT"
      empty-state-text="No activity recorded yet"
      @update:search="tableSearch = $event"
      @on-row-click="row => router.push(organizationPath((row as OrganizationActivity).id))"
    >
      <template #item.organizationName="{ item, index }">
        <span class="flex min-w-0 items-center gap-2.5">
          <InitialsTile :name="item.organizationName || item.id" :index="index" />
          <span class="min-w-0">
            <span class="block truncate font-sans text-sm font-semibold text-surface-950 dark:text-surface-0">{{ item.organizationName }}</span>
            <span class="block truncate text-xs text-muted-color">{{ place(item) }}</span>
          </span>
        </span>
      </template>

      <template #item.created="{ item }">
        <TimePill :date="item.created" />
      </template>

      <template #item.llmFirstConnected="{ item }">
        <TableChip :icon="BrainCircuit">
          <span :class="['h-2 w-2 rounded-full', item.llmConnectionCount > 0 ? 'bg-green-500' : 'bg-surface-400']" aria-hidden="true" />
          {{ item.llmConnectionCount > 0 ? item.llmConnectionCount + ' connected' : 'Not connected' }}
        </TableChip>
      </template>

      <template #item.applicationCount="{ item }">
        <TableChip :icon="LayoutGrid">{{ item.applicationCount }} {{ item.applicationCount === 1 ? 'app' : 'apps' }}</TableChip>
      </template>

      <template #item.memberCount="{ item }">
        <TableChip :icon="Users">{{ item.memberCount }} / {{ item.applicationUserCount }}</TableChip>
      </template>

      <template #item.deploysLast7Days="{ item }">
        <TableChip :icon="CloudUpload">{{ item.deploysLast7Days }} / {{ item.deploysLast30Days }}</TableChip>
      </template>

      <template #item.lastSignedIn="{ item }">
        <TimePill v-if="item.lastSignedIn" :date="item.lastSignedIn" />
        <span v-else class="text-xs text-muted-color">Never</span>
      </template>
    </CrudTable>

    <p v-if="summary?.rolledUp" class="mt-3 text-xs text-muted-color">
      Rolled up <TimePill :date="summary.rolledUp" />
    </p>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, type Component } from 'vue'
import { useRouter } from 'vue-router'
import Message from 'primevue/message'
import { Activity, BrainCircuit, Building2, CloudUpload, LayoutGrid, Users } from '@lucide/vue'

import { Direction, FunctionalIterablePage, Kinotic, Order, Pageable, type IterablePage, type Page } from '@kinotic-ai/core'
import { DeviceType, type OrganizationActivity, type OrganizationActivitySummary } from '@kinotic-ai/system-api'
import {
  CrudTable,
  InitialsTile,
  PageHeader,
  TableChip,
  TimePill,
  TINTS,
  useCrudTablePage,
  type CrudHeader,
  type DescriptiveIdentifiable
} from '@kinotic-ai/frontend-common'

import { organizationPath } from '@/util/scope'

interface FunnelStep {
  label: string
  icon: Component
  tint: string
  count: number
  /** The step's share of all organizations, or null for the first step. */
  share: number | null
}

interface BreakdownRow {
  label: string
  count: number
}

const DEVICE_LABELS: Record<DeviceType, string> = {
  [DeviceType.DESKTOP]: 'Desktop',
  [DeviceType.MOBILE]: 'Mobile',
  [DeviceType.TABLET]: 'Tablet',
  [DeviceType.UNKNOWN]: 'No user agent'
}

// the newest organizations first
const DEFAULT_SORT = [new Order('created', Direction.DESC)]

const headers: CrudHeader[] = [
  { field: 'organizationName', header: 'Organization', sortable: true, width: '24%' },
  { field: 'created', header: 'Signed up', sortable: true, optional: true, width: '12%' },
  { field: 'llmFirstConnected', header: 'LLM', sortable: true, optional: true, width: '14%' },
  { field: 'applicationCount', header: 'Apps', sortable: true, optional: true, width: '10%' },
  { field: 'memberCount', header: 'Members / app users', sortable: true, optional: true, width: '14%' },
  { field: 'deploysLast7Days', header: 'Deploys 7d / 30d', sortable: true, optional: true, width: '13%' },
  { field: 'lastSignedIn', header: 'Last sign-in', sortable: true, optional: true, width: '13%' }
]

const router = useRouter()
const summary = ref<OrganizationActivitySummary | null>(null)

const { tableSearch, dataSource } = useCrudTablePage(load)

async function load(pageable: Pageable, searchText: string | null): Promise<IterablePage<DescriptiveIdentifiable>> {
  const page = searchText
      ? await Kinotic.organizationActivities.search(searchText, pageable)
      : await Kinotic.organizationActivities.findAll(pageable)
  const rows: Page<DescriptiveIdentifiable> = { content: page.content ?? [], totalElements: page.totalElements, cursor: undefined }
  return new FunctionalIterablePage(pageable, rows, (next: Pageable) => load(next, searchText))
}

const funnel = computed<FunnelStep[]>(() => {
  const value = summary.value
  if (!value) {
    return []
  }
  const share = (count: number) => value.organizationCount > 0 ? Math.round(count * 100 / value.organizationCount) : 0
  return [
    { label: 'Signed up', icon: Building2, tint: TINTS.ink, count: value.organizationCount, share: null },
    { label: 'Connected an LLM', icon: BrainCircuit, tint: TINTS.purple, count: value.llmConnectedCount, share: share(value.llmConnectedCount) },
    { label: 'Created an app', icon: LayoutGrid, tint: TINTS.blue, count: value.withApplicationCount, share: share(value.withApplicationCount) },
    { label: 'Active in 7 days', icon: Activity, tint: TINTS.green, count: value.activeLast7DaysCount, share: share(value.activeLast7DaysCount) }
  ]
})

// the organizations whose sign-up was not recorded are counted as unknown
function breakdown(counts: Record<string, number | undefined>, label: (key: string) => string): BreakdownRow[] {
  const total = summary.value?.organizationCount ?? 0
  const rows = Object.entries(counts)
                     .filter((entry): entry is [string, number] => entry[1] !== undefined)
                     .map(([key, count]) => ({ label: label(key), count }))
                     .sort((a, b) => b.count - a.count)
  const unknown = total - rows.reduce((sum, row) => sum + row.count, 0)
  if (unknown > 0) {
    rows.push({ label: 'Not recorded', count: unknown })
  }
  return rows
}

const countries = computed(() => breakdown(summary.value?.countByCountry ?? {}, key => key))
const devices = computed(() => breakdown(summary.value?.countByDeviceType ?? {}, key => DEVICE_LABELS[key as DeviceType] ?? key))

function place(activity: OrganizationActivity): string {
  const parts = [activity.region, activity.country].filter(part => part)
  const where = parts.length > 0 ? parts.join(', ') : 'Location not recorded'
  return activity.deviceType ? `${where} · ${DEVICE_LABELS[activity.deviceType]}` : where
}

onMounted(async () => {
  try {
    summary.value = await Kinotic.organizationActivities.findSummary()
  } catch {
    // the summary stays hidden; the table still lists
  }
})
</script>
