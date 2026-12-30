<template>
  <div class="flex flex-col">
    <PageHeader title="Builder conversations"
                description="Every conversation in which an organization builds an application with Kin, and what goes wrong across them.">
      <template #actions>
        <Button label="Refresh" icon="pi pi-refresh" severity="secondary" outlined @click="refresh" />
      </template>
    </PageHeader>

    <Tabs v-model:value="view" lazy>
      <TabList>
        <Tab :value="ReviewView.CONVERSATIONS"><span class="flex items-center gap-2"><MessagesSquare :size="18" :stroke-width="1.75" aria-hidden="true" />Conversations</span></Tab>
        <Tab :value="ReviewView.PROBLEMS"><span class="flex items-center gap-2"><CircleAlert :size="18" :stroke-width="1.75" aria-hidden="true" />Problems</span></Tab>
      </TabList>
      <TabPanels>
        <TabPanel :value="ReviewView.CONVERSATIONS">
          <div v-if="organizationFilter" class="mb-3 mt-2 flex items-center gap-2 text-sm">
            <span class="text-muted-color">Only the conversations of</span>
            <Chip :label="organizationFilter" removable @remove="organizationFilter = null" />
          </div>

          <StatusChips v-model="reviewFilter" :chips="chips" class="mb-4 mt-2" />

          <CrudTable
            ref="crudTable"
            :headers="headers"
            :data-source="dataSource"
            :search="tableSearch"
            @update:search="tableSearch = $event"
            :is-show-add-new="false"
            :disable-modifications="true"
            empty-state-text="No builder conversations"
            @on-row-click="row => router.push(builderReviewPath((row as ReviewRow).organizationId, row.id))"
          >
            <template #item.title="{ item }">
              <span class="flex min-w-0 items-center gap-2.5">
                <Flag :size="15" :stroke-width="2" aria-hidden="true"
                      :class="['shrink-0', item.flaggedTurns ? 'fill-red-500 text-red-500' : 'invisible']" />
                <span class="block min-w-0">
                  <span class="block truncate font-sans text-sm font-semibold text-surface-950 dark:text-surface-0" v-tooltip.top="item.title">{{ item.title }}</span>
                  <span class="block truncate text-xs text-muted-color">{{ item.organizationId }} / {{ item.applicationId }}</span>
                </span>
              </span>
            </template>

            <template #item.turns="{ item }">
              <TableChip :icon="MessagesSquare">
                {{ plural(item.turns, 'turn') }}
                <span v-if="item.flaggedTurns" class="font-semibold text-red-600 dark:text-red-400">· {{ item.flaggedTurns }} flagged</span>
              </TableChip>
            </template>

            <template #item.lastOutcome="{ item }">
              <span class="inline-flex items-center gap-1.5">
                <Tag :value="outcomeLabel(item.lastOutcome)" :severity="outcomeSeverity(item.lastOutcome)" />
                <Flag v-if="item.endedFlagged" :size="14" :stroke-width="2" class="shrink-0 fill-red-500 text-red-500"
                      v-tooltip.top="'The conversation ended on a flagged turn'" aria-label="Ended on a flagged turn" />
              </span>
            </template>

            <template #item.flags="{ item }">
              <span class="flex flex-wrap gap-1">
                <Tag v-for="flag in item.flags" :key="flag" :value="FLAGS[flag as UseTurnFlagType].label"
                     :severity="FLAGS[flag as UseTurnFlagType].severity" v-tooltip.top="FLAGS[flag as UseTurnFlagType].description" />
              </span>
            </template>

            <template #item.tokens="{ item }">
              <span class="tabular-nums">{{ formatTokens(item.tokens) }}</span>
            </template>

            <template #item.updated="{ item }">
              <TimePill :date="item.updated" />
            </template>
          </CrudTable>
        </TabPanel>
        <TabPanel :value="ReviewView.PROBLEMS">
          <BuilderProblems ref="problems" />
        </TabPanel>
      </TabPanels>
    </Tabs>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Chip from 'primevue/chip'
import Tab from 'primevue/tab'
import TabList from 'primevue/tablist'
import TabPanel from 'primevue/tabpanel'
import TabPanels from 'primevue/tabpanels'
import Tabs from 'primevue/tabs'
import Tag from 'primevue/tag'
import { CircleAlert, Flag, MessagesSquare } from '@lucide/vue'

import { Kinotic, Pageable, type Page } from '@kinotic-ai/core'
import type { UseTurnOutcome } from '@kinotic-ai/app-api'
import { UseTurnFlagType, type UseConversationReview } from '@kinotic-ai/system-api'
import {
  CrudTable,
  filteredPageLoader,
  pageNumberOf,
  PageHeader,
  StatusChips,
  TableChip,
  TimePill,
  useCrudTablePage,
  type CrudHeader,
  type DescriptiveIdentifiable,
  type StatusChip
} from '@kinotic-ai/frontend-common'

import BuilderProblems from '@/components/BuilderProblems.vue'
import { builderReviewPath, FLAG_ORDER, FLAGGED_FILTER, FLAGS, isFlagged, outcomeLabel, outcomeSeverity, totalTokens } from '@/util/builderReview'
import { formatTokens, plural } from '@/util/formats'

/**
 * The conversations in which applications are built with Kin, across every organization, for the
 * system users who improve the builder, and beside them what goes wrong across those conversations.
 * A conversation in which something went wrong is listed under a red flag. A chip narrows the list
 * to the flagged conversations, to those whose member left after one message, or to those with a
 * turn that carries its flag, and the {@code organization} query parameter to one organization's.
 * The {@code view} query parameter names the tab that is open.
 */

/** The tabs of the page. */
enum ReviewView {
  CONVERSATIONS = 'conversations',
  PROBLEMS = 'problems'
}

/** One row: a conversation with what its turns add up to. */
interface ReviewRow extends DescriptiveIdentifiable {
  id: string
  organizationId: string
  applicationId: string
  title: string
  turns: number
  /** How many of the turns carry a flag that says something went wrong. */
  flaggedTurns: number
  /** Whether the conversation's latest turn is one of the flagged ones. */
  endedFlagged: boolean
  lastOutcome: UseTurnOutcome
  flags: UseTurnFlagType[]
  tokens: number
  updated: string
}

const headers: CrudHeader[] = [
  { field: 'title', header: 'Conversation', sortable: false, width: '30%' },
  { field: 'turns', header: 'Turns', sortable: false, optional: true, width: '14%' },
  { field: 'lastOutcome', header: 'Last turn', sortable: false, width: '10%' },
  { field: 'flags', header: 'Flags', sortable: false, width: '20%' },
  { field: 'tokens', header: 'Tokens', sortable: false, optional: true, width: '8%' },
  { field: 'updated', header: 'Updated', sortable: false, optional: true, width: '18%' }
]

const route = useRoute()
const router = useRouter()

const view = computed<ReviewView>({
  get: () => route.query.view === ReviewView.PROBLEMS ? ReviewView.PROBLEMS : ReviewView.CONVERSATIONS,
  set: value => { router.replace({ query: { ...route.query, view: value === ReviewView.PROBLEMS ? value : undefined } }) }
})
const problems = ref<InstanceType<typeof BuilderProblems> | null>(null)

// the filter for the conversations whose member sent one message, got nothing built and did not come back
const LEFT_FILTER = 'left'

/** What the chips narrow the list by: every flagged conversation, those whose member left, or those that carry one flag. */
type ReviewFilter = UseTurnFlagType | typeof FLAGGED_FILTER | typeof LEFT_FILTER

const REVIEW_FILTERS: ReviewFilter[] = [FLAGGED_FILTER, LEFT_FILTER, ...FLAG_ORDER]

const reviewFilter = computed<ReviewFilter | null>({
  get: () => REVIEW_FILTERS.includes(route.query.flag as ReviewFilter) ? route.query.flag as ReviewFilter : null,
  set: value => { router.replace({ query: { ...route.query, flag: value ?? undefined } }) }
})

const organizationFilter = computed<string | null>({
  get: () => typeof route.query.organization === 'string' && route.query.organization ? route.query.organization : null,
  set: value => { router.replace({ query: { ...route.query, organization: value ?? undefined } }) }
})

/** How many conversations there are in all, and under each filter. */
const counts = ref<{ total: number, byFilter: Record<string, number> } | null>(null)

const chips = computed<StatusChip[]>(() => [
  { label: 'All', value: null, count: counts.value?.total },
  { label: 'Flagged', value: FLAGGED_FILTER, count: counts.value?.byFilter[FLAGGED_FILTER], severity: 'danger' },
  { label: 'Left after one message', value: LEFT_FILTER, count: counts.value?.byFilter[LEFT_FILTER], severity: 'warn' },
  ...FLAG_ORDER.map(flag => ({
    label: FLAGS[flag].label,
    value: flag,
    count: counts.value?.byFilter[flag],
    severity: FLAGS[flag].severity
  }))
])

// a page of the conversations that pass a filter
function findReviews(filter: ReviewFilter | null, page: Pageable): Promise<Page<UseConversationReview>> {
  const organization = organizationFilter.value
  let ret: Promise<Page<UseConversationReview>>
  if (filter === null) {
    ret = Kinotic.useReviews.findReviews(organization, [], page)
  } else if (filter === LEFT_FILTER) {
    ret = Kinotic.useReviews.findAbandonedReviews(organization, page)
  } else if (filter === FLAGGED_FILTER) {
    ret = Kinotic.useReviews.findReviews(organization, FLAG_ORDER, page)
  } else {
    ret = Kinotic.useReviews.findReviews(organization, [filter], page)
  }
  return ret
}

// The search narrows the page the server returned; the server orders the reviews itself, the most recently
// continued first
const { tableSearch, dataSource, refreshTable } = useCrudTablePage(
  filteredPageLoader((pageable: Pageable) => findReviews(reviewFilter.value, Pageable.create(pageNumberOf(pageable), pageable.pageSize)),
                     toRow,
                     row => [row.title, row.organizationId, row.applicationId])
)

function toRow(review: UseConversationReview): ReviewRow {
  const lastTurn = review.turns[review.turns.length - 1]
  return {
    id: review.id,
    organizationId: review.organizationId,
    applicationId: review.applicationId,
    title: review.title ?? 'Untitled',
    turns: review.turns.length,
    flaggedTurns: review.turns.filter(turn => isFlagged(turn.flags)).length,
    endedFlagged: isFlagged(lastTurn.flags),
    lastOutcome: lastTurn.outcome,
    flags: FLAG_ORDER.filter(flag => review.flags.includes(flag)),
    tokens: totalTokens(review.turns),
    updated: review.updated
  }
}

// One-row pages, whose totalElements carries the whole count
async function count() {
  const firstPage = Pageable.create(0, 1)
  try {
    const [total, ...byFilter] = await Promise.all([null, ...REVIEW_FILTERS].map(
        filter => findReviews(filter, firstPage).then(page => page.totalElements ?? 0)))
    counts.value = { total, byFilter: Object.fromEntries(REVIEW_FILTERS.map((filter, index) => [filter, byFilter[index]])) }
  } catch {
    // The chips keep their last counts; the table reports the failure itself
  }
}

function refresh() {
  refreshTable()
  count()
  problems.value?.refresh()
}

watch(reviewFilter, refreshTable)
watch(organizationFilter, refresh)
onMounted(count)
</script>
