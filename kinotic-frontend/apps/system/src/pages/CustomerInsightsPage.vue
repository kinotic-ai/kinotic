<template>
  <div class="flex flex-col">
    <PageHeader title="Customer insights"
                description="How far the organizations that signed up in the period have come with Kinotic and how active they are, from the daily activity rollup.">
      <template #actions>
        <Select checkmark v-model="period" :options="PERIODS" optionLabel="label"
                class="w-60" aria-label="Signed up in" />
      </template>
    </PageHeader>

    <Message v-if="summary && !summary.enabled" severity="info" class="mb-4" :closable="false">
      Customer insights are recorded only while the system's <code>kinotic.cloud</code> feature flag is on.
    </Message>

    <Message v-if="error" severity="error" class="mb-4" :closable="false">{{ error }}</Message>

    <div class="flex flex-col gap-4">
      <!-- the funnel: each card counts the organizations that reached its step -->
      <div class="grid grid-cols-2 gap-4 md:grid-cols-4">
        <StatCard v-for="step in funnel" :key="step.label" :icon="step.icon" :tint="step.tint" :label="step.label"
                  :value="step.count" :detail="step.detail" :loading="step.count === null && !error" />
      </div>

      <!-- where and on what the founders signed up -->
      <div class="grid gap-4 lg:grid-cols-2">
        <DashboardSection v-for="breakdown in breakdowns" :key="breakdown.title" :icon="breakdown.icon" :tint="breakdown.tint"
                          :title="breakdown.title" :description="breakdown.description">
          <ul class="divide-y divide-surface-100 px-5 text-sm dark:divide-surface-800">
            <li v-for="row in breakdown.rows" :key="row.label" class="flex items-center justify-between py-2.5">
              <span class="text-surface-700 dark:text-surface-200">{{ row.label }}</span>
              <span class="tabular-nums font-medium text-surface-950 dark:text-surface-0">{{ row.count }}</span>
            </li>
            <li v-if="breakdown.rows.length === 0" class="py-6 text-center text-muted-color">No sign-ups recorded yet</li>
          </ul>
        </DashboardSection>
      </div>

      <ActiveOrganizationsChart :points="trend" :days="TREND_DAYS" />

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
      @on-row-click="row => { selected = row as OrganizationActivity }"
    >
      <template #item.organizationName="{ item, index }">
        <span class="flex min-w-0 items-center gap-2.5">
          <InitialsTile :name="item.organizationName || item.id" :index="index" />
          <span class="min-w-0">
            <span class="block truncate font-sans text-sm font-semibold text-surface-950 dark:text-surface-0">{{ item.organizationName }}</span>
            <span class="block truncate text-xs text-muted-color">{{ item.founderEmail ?? place(item) }}</span>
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

      <template #item.activeApplicationUsersLast7Days="{ item }">
        <TableChip :icon="Users" v-tooltip.top="`${item.activeMembersLast7Days} of ${item.memberCount} members, ${item.activeApplicationUsersLast7Days} of ${item.applicationUserCount} app users`">
          {{ item.activeMembersLast7Days }} / {{ item.activeApplicationUsersLast7Days }}
        </TableChip>
      </template>

      <template #item.active="{ item }">
        <TableChip :icon="Activity" v-tooltip.top="`${item.deploysLast7Days} deploys, ${item.conversationsLast7Days} assistant chats`">
          <span :class="['h-2 w-2 rounded-full', item.active ? 'bg-green-500' : 'bg-surface-400']" aria-hidden="true" />
          {{ item.active ? 'Active' : 'Idle' }}
        </TableChip>
      </template>

      <template #item.lastSignedIn="{ item }">
        <TimePill v-if="item.lastSignedIn" :date="item.lastSignedIn" />
        <span v-else class="text-xs text-muted-color">Never</span>
      </template>
    </CrudTable>
    </div>

    <OrganizationInsightDrawer :activity="selected" @close="selected = null"
                               @open="id => router.push(organizationPath(id))" />

    <p v-if="summary?.rolledUp" class="mt-3 text-xs text-muted-color">
      Rolled up <TimePill :date="summary.rolledUp" />
    </p>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch, type Component } from 'vue'
import { useRouter } from 'vue-router'
import Message from 'primevue/message'
import Select from 'primevue/select'
import { Activity, BrainCircuit, Building2, Globe, LayoutGrid, MonitorSmartphone, Users } from '@lucide/vue'

import { Direction, FunctionalIterablePage, Kinotic, Order, Pageable, type IterablePage, type Page } from '@kinotic-ai/core'
import { DeviceType, type OrganizationActivity, type OrganizationActivitySummary, type OrganizationActivityTrendPoint } from '@kinotic-ai/system-api'
import {
  CrudTable,
  DashboardSection,
  InitialsTile,
  PageHeader,
  StatCard,
  TableChip,
  TimePill,
  TINTS,
  useCrudTablePage,
  errorMessage,
  type CrudHeader,
  type DescriptiveIdentifiable
} from '@kinotic-ai/frontend-common'

import ActiveOrganizationsChart from '@/components/ActiveOrganizationsChart.vue'
import OrganizationInsightDrawer from '@/components/OrganizationInsightDrawer.vue'
import { organizationPath } from '@/util/scope'

interface FunnelStep {
  label: string
  icon: Component
  tint: string
  /** The organizations that reached the step, or null while the summary loads. */
  count: number | null
  /** The step's share of all organizations, absent for the first step. */
  detail?: string
}

interface Breakdown {
  title: string
  description: string
  icon: Component
  tint: string
  rows: BreakdownRow[]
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

// each period selects the organizations that signed up in its last days; null selects every organization
interface Period {
  label: string
  days: number | null
}

const PERIODS: Period[] = [
  { label: 'Signed up in 7 days', days: 7 },
  { label: 'Signed up in 30 days', days: 30 },
  { label: 'Signed up in 90 days', days: 90 },
  { label: 'Signed up in 12 months', days: 365 },
  { label: 'Signed up any time', days: null }
]

const DAY_MS = 86_400_000

const TREND_DAYS = 30

// the newest organizations first
const DEFAULT_SORT = [new Order('created', Direction.DESC)]

const headers: CrudHeader[] = [
  { field: 'organizationName', header: 'Organization', sortable: true, width: '24%' },
  { field: 'created', header: 'Signed up', sortable: true, optional: true, width: '12%' },
  { field: 'llmFirstConnected', header: 'LLM', sortable: true, optional: true, width: '14%' },
  { field: 'applicationCount', header: 'Apps', sortable: true, optional: true, width: '10%' },
  { field: 'activeApplicationUsersLast7Days', header: 'Members / app users active 7d', sortable: true, optional: true, width: '14%' },
  { field: 'active', header: 'Last 7 days', sortable: true, optional: true, width: '13%' },
  { field: 'lastSignedIn', header: 'Last sign-in', sortable: true, optional: true, width: '13%' }
]

const router = useRouter()
const summary = ref<OrganizationActivitySummary | null>(null)
const error = ref<string | null>(null)
const period = ref<Period>(PERIODS[PERIODS.length - 1]!)
const trend = ref<OrganizationActivityTrendPoint[]>([])
const selected = ref<OrganizationActivity | null>(null)

function signedUpSince(): string | null {
  const days = period.value.days
  return days === null ? null : new Date(Date.now() - days * DAY_MS).toISOString()
}

const { tableSearch, dataSource, refreshTable } = useCrudTablePage(load)

async function load(pageable: Pageable, searchText: string | null): Promise<IterablePage<DescriptiveIdentifiable>> {
  const since = signedUpSince()
  const page = searchText
      ? await Kinotic.organizationActivities.search(searchText, since, pageable)
      : await Kinotic.organizationActivities.findAll(since, pageable)
  const rows: Page<DescriptiveIdentifiable> = { content: page.content ?? [], totalElements: page.totalElements, cursor: undefined }
  return new FunctionalIterablePage(pageable, rows, (next: Pageable) => load(next, searchText))
}

const funnel = computed<FunnelStep[]>(() => {
  const value = summary.value
  const total = value?.organizationCount ?? 0
  const share = (count: number | undefined) => {
    const percent = total > 0 && count !== undefined ? Math.round(count * 100 / total) : 0
    return value ? `${percent}% of sign-ups` : undefined
  }
  return [
    { label: 'Signed up', icon: Building2, tint: TINTS.ink, count: value?.organizationCount ?? null, detail: value ? 'Founders who created an organization' : undefined },
    { label: 'Connected an LLM', icon: BrainCircuit, tint: TINTS.purple, count: value?.llmConnectedCount ?? null, detail: share(value?.llmConnectedCount) },
    { label: 'Created an app', icon: LayoutGrid, tint: TINTS.blue, count: value?.withApplicationCount ?? null, detail: share(value?.withApplicationCount) },
    { label: 'Active in 7 days', icon: Activity, tint: TINTS.green, count: value?.activeLast7DaysCount ?? null, detail: share(value?.activeLast7DaysCount) }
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

const breakdowns = computed<Breakdown[]>(() => [
  { title: 'Signed up from', description: 'The country each founder signed up from.', icon: Globe, tint: TINTS.blue,
    rows: breakdown(summary.value?.countByCountry ?? {}, key => key) },
  { title: 'Signed up on', description: 'The device each founder signed up on.', icon: MonitorSmartphone, tint: TINTS.purple,
    rows: breakdown(summary.value?.countByDeviceType ?? {}, key => DEVICE_LABELS[key as DeviceType] ?? key) }
])

function place(activity: OrganizationActivity): string {
  const parts = [activity.region, activity.country].filter(part => part)
  const where = parts.length > 0 ? parts.join(', ') : 'Location not recorded'
  return activity.deviceType ? `${where} · ${DEVICE_LABELS[activity.deviceType]}` : where
}

async function loadSummary() {
  summary.value = null
  error.value = null
  try {
    summary.value = await Kinotic.organizationActivities.findSummary(signedUpSince())
  } catch (e) {
    error.value = errorMessage(e, 'Failed to load the customer insights')
  }
}

watch(period, () => {
  void loadSummary()
  refreshTable()
})

async function loadTrend() {
  try {
    trend.value = await Kinotic.organizationActivities.findActiveTrend(new Date(Date.now() - TREND_DAYS * DAY_MS).toISOString())
  } catch (e) {
    error.value = errorMessage(e, 'Failed to load the customer insights')
  }
}

onMounted(() => {
  void loadSummary()
  void loadTrend()
})
</script>
