<template>
  <div class="flex flex-col">
    <PageHeader title="Customer insights"
                description="How far the organizations that signed up in the period have come with Kinotic and how active they are, from the hourly activity rollup.">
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
      <!-- the funnel: each card counts the organizations that reached its step, and lists them in the table below -->
      <div class="grid grid-cols-2 gap-4 md:grid-cols-3 xl:grid-cols-6">
        <StatCard v-for="step in funnel" :key="step.label" :icon="step.icon" :tint="step.tint" :label="step.label"
                  :value="step.count" :detail="step.detail" :loading="step.count === null && !error"
                  :to="{ query: { ...route.query, step: step.type ?? undefined } }"
                  :class="step.type === stepFilter ? 'ring-2 ring-primary-400' : ''" />
      </div>

      <!-- the same columns as the funnel, so the cards line up under its steps -->
      <div class="grid grid-cols-2 gap-4 md:grid-cols-3 xl:grid-cols-6">
        <StatCard :icon="Repeat" :tint="TINTS.orange" :label="RETURNED_LABEL" :value="summary?.returningBuilderCount ?? null"
                  :detail="returnedDetail" :loading="!summary && !error"
                  :to="{ query: { ...route.query, step: ActivityFunnelStepType.RETURNED_TO_BUILD } }"
                  :class="stepFilter === ActivityFunnelStepType.RETURNED_TO_BUILD ? 'ring-2 ring-primary-400' : ''" />
        <StatCard :icon="Database" :tint="TINTS.primary" label="Entities" :value="summary?.entityDefinitionCount ?? null"
                  :detail="entitiesDetail" :loading="!summary && !error" />
      </div>

      <SignUpsChart v-if="summary" :counts="summary.signUpsByDay" />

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

      <!-- which ads brought the founders, and how far each ad's organizations got -->
      <DashboardSection :icon="Megaphone" :tint="TINTS.orange" title="By campaign"
                        description="The organizations whose founders first came to the website through each ad, from its UTM tags.">
        <table class="w-full text-sm">
          <thead class="text-left text-xs text-muted-color">
            <tr>
              <th class="px-5 py-2 font-medium">Ad</th>
              <th class="px-3 py-2 text-right font-medium">Sign-ups</th>
              <th class="px-3 py-2 text-right font-medium">App</th>
              <th class="px-3 py-2 text-right font-medium">Project</th>
              <th class="px-3 py-2 text-right font-medium">Kin build</th>
              <th class="px-3 py-2 text-right font-medium">Own LLM</th>
              <th class="px-5 py-2 text-right font-medium">Active</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-surface-100 dark:divide-surface-800">
            <tr v-for="ad in summary?.funnelByCampaign ?? []" :key="adLabel(ad)">
              <td class="px-5 py-2.5 text-surface-700 dark:text-surface-200">{{ adLabel(ad) }}</td>
              <td class="px-3 py-2.5 text-right tabular-nums font-medium text-surface-950 dark:text-surface-0">{{ ad.funnel.organizationCount }}</td>
              <td class="px-3 py-2.5 text-right tabular-nums">{{ percentOf(ad.funnel.withApplicationCount, ad.funnel) }}</td>
              <td class="px-3 py-2.5 text-right tabular-nums">{{ percentOf(ad.funnel.withProjectCount, ad.funnel) }}</td>
              <td class="px-3 py-2.5 text-right tabular-nums">{{ percentOf(ad.funnel.builtWithKinCount, ad.funnel) }}</td>
              <td class="px-3 py-2.5 text-right tabular-nums">{{ percentOf(ad.funnel.llmConnectedCount, ad.funnel) }}</td>
              <td class="px-5 py-2.5 text-right tabular-nums">{{ percentOf(ad.funnel.activeLast7DaysCount, ad.funnel) }}</td>
            </tr>
            <tr v-if="(summary?.funnelByCampaign ?? []).length === 0">
              <td colspan="7" class="py-6 text-center text-muted-color">No sign-ups recorded yet</td>
            </tr>
          </tbody>
        </table>
      </DashboardSection>

      <ActiveOrganizationsChart :points="trend" :days="TREND_DAYS" />

    <div ref="organizations" class="flex scroll-mt-4 flex-col gap-3">
    <div v-if="stepFilter" class="flex items-center gap-2 text-sm">
      <span class="text-muted-color">Only the organizations that reached</span>
      <Chip :label="stepFilterLabel" removable @remove="stepFilter = null" />
    </div>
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
          <InitialsTile :name="organizationLabel(item)" :index="index" />
          <span class="min-w-0">
            <span class="block truncate font-sans text-sm font-semibold text-surface-950 dark:text-surface-0">{{ organizationLabel(item) }}</span>
            <span class="block truncate text-xs text-muted-color">{{ item.founderEmail ?? place(item) }}</span>
          </span>
        </span>
      </template>

      <template #item.created="{ item }">
        <TimePill :date="item.created" />
      </template>

      <template #item.milestones="{ item }">
        <TableChip :icon="Milestone" v-tooltip.top="'Milestones reached after signing up'">{{ milestonesReached(item) }}</TableChip>
      </template>

      <template #item.llmFirstConnected="{ item }">
        <TableChip v-if="item.llmConnectionCount > 0" :icon="BrainCircuit">
          <span class="h-2 w-2 rounded-full bg-green-500" aria-hidden="true" />
          {{ item.llmConnectionCount }} connected
        </TableChip>
        <span v-else class="text-xs text-muted-color">None</span>
      </template>

      <template #item.applicationCount="{ item }">
        <TableChip :icon="LayoutGrid"
                   v-tooltip.top="`${item.projectCount} ${item.projectCount === 1 ? 'project' : 'projects'} with code, ${item.entityDefinitionCount} entities`">
          {{ item.applicationCount }} {{ item.applicationCount === 1 ? 'app' : 'apps' }}
        </TableChip>
      </template>

      <template #item.builderTurnsLast7Days="{ item }">
        <RouterLink v-if="item.firstBuiltWithKin || item.builderCount > 0" class="hover:underline" @click.stop
                    :to="item.flaggedBuilderTurnsLast7Days > 0 ? flaggedBuilderReviewsPath(item.id) : builderReviewsPath(item.id)">
          <TableChip :icon="Hammer"
                     v-tooltip.top="`${formatTokens(item.builderTokensLast7Days)} tokens in 7 days, ${formatDollars(item.buildSpendThisWeekMicroDollars)} this week. ${item.returningBuilderCount} of ${item.builderCount} builders came back for another session. Opens its ${item.flaggedBuilderTurnsLast7Days > 0 ? 'flagged ' : ''}builder conversations.`">
            {{ item.builderTurnsLast7Days }} {{ item.builderTurnsLast7Days === 1 ? 'turn' : 'turns' }}
            <span v-if="item.flaggedBuilderTurnsLast7Days > 0" class="inline-flex items-center gap-1 font-semibold text-red-600 dark:text-red-400">
              · <Flag :size="12" :stroke-width="2" class="fill-red-500 text-red-500" aria-hidden="true" />{{ item.flaggedBuilderTurnsLast7Days }} flagged
            </span>
          </TableChip>
        </RouterLink>
        <span v-else class="text-xs text-muted-color">None</span>
      </template>

      <template #item.active="{ item }">
        <TableChip :icon="Activity"
                   v-tooltip.top="`In the last 7 days: ${item.memberCallsLast7Days} calls by its ${item.memberCount} members, ${item.applicationUserCallsLast7Days} by its ${item.applicationUserCount} app users, ${item.llmCallsLast7Days} LLM tool calls`">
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
    </div>

    <OrganizationInsightDrawer :activity="selected" @close="selected = null"
                               @open="id => router.push(organizationPath(id))"
                               @reviews="id => router.push(builderReviewsPath(id))" />

    <p v-if="summary?.rolledUp" class="mt-3 text-xs text-muted-color">
      Rolled up <TimePill :date="summary.rolledUp" />
    </p>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch, type Component } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import Chip from 'primevue/chip'
import Message from 'primevue/message'
import Select from 'primevue/select'
import { Activity, BrainCircuit, Building2, Database, Flag, FolderGit2, Globe, Hammer, LayoutGrid, Megaphone, Milestone, MonitorSmartphone, Repeat } from '@lucide/vue'

import { Direction, FunctionalIterablePage, Kinotic, Order, Pageable, type IterablePage, type Page } from '@kinotic-ai/core'
import { ActivityFunnelStepType, DeviceType, type ActivityFunnel, type CampaignFunnel, type OrganizationActivity, type OrganizationActivitySummary, type OrganizationActivityTrendPoint } from '@kinotic-ai/system-api'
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
import SignUpsChart from '@/components/SignUpsChart.vue'
import OrganizationInsightDrawer from '@/components/OrganizationInsightDrawer.vue'
import { builderReviewsPath, flaggedBuilderReviewsPath } from '@/util/builderReview'
import { formatDollars, formatTokens, organizationLabel } from '@/util/formats'
import { milestonesReached } from '@/util/organizationMilestones'
import { organizationPath } from '@/util/scope'

interface FunnelStep {
  /** The step the card lists the organizations of, or null for every organization that signed up. */
  type: ActivityFunnelStepType | null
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

const RETURNED_LABEL = 'Came back to build'

const TREND_DAYS = 30

// the organizations signed in to most recently first
const DEFAULT_SORT = [new Order('lastSignedIn', Direction.DESC)]

// eight columns are what fit beside the sidebar with every label and pill on one line
const headers: CrudHeader[] = [
  { field: 'organizationName', header: 'Organization', sortable: true, width: '19%' },
  { field: 'created', header: 'Signed up', sortable: true, optional: true, width: '15%' },
  { field: 'milestones', header: 'Milestones', sortable: false, width: '9%' },
  { field: 'applicationCount', header: 'Apps', sortable: true, optional: true, width: '8%' },
  { field: 'builderTurnsLast7Days', header: 'Kin builds 7d', sortable: true, optional: true, width: '14%' },
  { field: 'llmFirstConnected', header: 'Own LLM', sortable: true, optional: true, width: '12%' },
  { field: 'active', header: 'Activity', sortable: true, optional: true, width: '8%' },
  { field: 'lastSignedIn', header: 'Last sign-in', sortable: true, optional: true, width: '15%' }
]

const route = useRoute()
const router = useRouter()
const organizations = ref<HTMLElement | null>(null)

// the funnel step whose organizations the table lists, kept in the address so a card links to it
const stepFilter = computed<ActivityFunnelStepType | null>({
  get: () => Object.values(ActivityFunnelStepType).includes(route.query.step as ActivityFunnelStepType)
      ? route.query.step as ActivityFunnelStepType : null,
  set: value => { router.replace({ query: { ...route.query, step: value ?? undefined } }) }
})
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
      ? await Kinotic.organizationActivities.search(searchText, since, stepFilter.value, pageable)
      : await Kinotic.organizationActivities.findAll(since, stepFilter.value, pageable)
  const rows: Page<DescriptiveIdentifiable> = { content: page.content ?? [], totalElements: page.totalElements, cursor: undefined }
  return new FunctionalIterablePage(pageable, rows, (next: Pageable) => load(next, searchText))
}

const funnel = computed<FunnelStep[]>(() => {
  const value = summary.value?.funnel
  const share = (count: number | undefined) => value ? `${percentOf(count ?? 0, value)} of sign-ups` : undefined
  return [
    { type: null, label: 'Signed up', icon: Building2, tint: TINTS.ink, count: value?.organizationCount ?? null, detail: value ? 'Founders who created an organization' : undefined },
    { type: ActivityFunnelStepType.WITH_APPLICATION, label: 'Created an app', icon: LayoutGrid, tint: TINTS.blue, count: value?.withApplicationCount ?? null, detail: share(value?.withApplicationCount) },
    { type: ActivityFunnelStepType.WITH_PROJECT, label: 'Project with code', icon: FolderGit2, tint: TINTS.sky, count: value?.withProjectCount ?? null, detail: share(value?.withProjectCount) },
    { type: ActivityFunnelStepType.BUILT_WITH_KIN, label: 'Built with Kin', icon: Hammer, tint: TINTS.orange, count: value?.builtWithKinCount ?? null, detail: share(value?.builtWithKinCount) },
    { type: ActivityFunnelStepType.LLM_CONNECTED, label: 'Connected own LLM', icon: BrainCircuit, tint: TINTS.purple, count: value?.llmConnectedCount ?? null, detail: share(value?.llmConnectedCount) },
    { type: ActivityFunnelStepType.ACTIVE_LAST_7_DAYS, label: 'Active in 7 days', icon: Activity, tint: TINTS.green, count: value?.activeLast7DaysCount ?? null, detail: share(value?.activeLast7DaysCount) }
  ]
})

const stepFilterLabel = computed<string | undefined>(() => stepFilter.value === ActivityFunnelStepType.RETURNED_TO_BUILD
    ? RETURNED_LABEL
    : funnel.value.find(step => step.type === stepFilter.value)?.label)

// counts people, where the funnel counts organizations
const returnedDetail = computed<string | undefined>(() => {
  const value = summary.value
  let ret: string | undefined
  if (value) {
    const percent = value.builderCount > 0 ? Math.round(value.returningBuilderCount * 100 / value.builderCount) : 0
    ret = `${percent}% of ${value.builderCount} Kin ${value.builderCount === 1 ? 'builder' : 'builders'}`
  }
  return ret
})

const entitiesDetail = computed<string | undefined>(() => {
  const value = summary.value
  let ret: string | undefined
  if (value) {
    const organizations = value.funnel.organizationCount
    const perOrganization = organizations > 0 ? (value.entityDefinitionCount / organizations).toFixed(1) : '0'
    ret = `Entity definitions, ${perOrganization} per organization`
  }
  return ret
})

function percentOf(count: number, funnel: ActivityFunnel): string {
  const percent = funnel.organizationCount > 0 ? Math.round(count * 100 / funnel.organizationCount) : 0
  return `${percent}%`
}

// an ad is named by its utm_content within utm_source / utm_campaign, or by Meta's ids when its link had no tags;
// sign-ups with neither came from no ad
function adLabel(ad: CampaignFunnel): string {
  const parts = [ad.source, ad.campaign, ad.content].filter(part => part)
  const metaIds = [ad.metaCampaignId && `Meta campaign ${ad.metaCampaignId}`, ad.metaAdId && `ad ${ad.metaAdId}`].filter(part => part)
  // an organization lands in a campaign row only once its sign-up recorded an ad, so a row with neither UTM tags nor
  // Meta ids is the organizations whose founder came from a Meta ad link that carried only Meta's click id
  let ret = 'Meta ad (campaign unknown)'
  if (parts.length > 0) {
    ret = parts.join(' / ')
  } else if (metaIds.length > 0) {
    ret = metaIds.join(' / ')
  }
  return ret
}

// the organizations whose sign-up was not recorded are counted as unknown
function breakdown(counts: Record<string, number | undefined>, label: (key: string) => string): BreakdownRow[] {
  const total = summary.value?.funnel.organizationCount ?? 0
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

// a period picked while an earlier one loads makes the earlier response stale, so only the latest request's is kept
let summaryRequest = 0

async function loadSummary() {
  const request = ++summaryRequest
  summary.value = null
  error.value = null
  try {
    const loaded = await Kinotic.organizationActivities.findSummary(signedUpSince(), Intl.DateTimeFormat().resolvedOptions().timeZone)
    if (request === summaryRequest) {
      summary.value = loaded
    }
  } catch (e) {
    if (request === summaryRequest) {
      error.value = errorMessage(e, 'Failed to load the customer insights')
    }
  }
}

watch(period, () => {
  void loadSummary()
  refreshTable()
})

// a card lists its organizations in the table, which is below the charts, so bring it into view
watch(() => route.query.step, async () => {
  refreshTable()
  await nextTick()
  organizations.value?.scrollIntoView({ behavior: 'smooth' })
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
