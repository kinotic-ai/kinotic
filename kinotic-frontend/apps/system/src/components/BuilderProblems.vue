<template>
  <div class="flex flex-col pt-2">
    <div class="mb-4 flex flex-wrap items-center gap-4">
      <SelectButton v-model="days" :options="SPANS" option-label="label" option-value="days" :allow-empty="false" size="small" />
      <span v-if="problems" class="text-sm text-muted-color">
        {{ plural(problems.length, 'problem') }}, the ones that stopped the most turns first.
        The same failure is one problem: the names, paths, ids and numbers in its error are left out.
      </span>
    </div>

    <Message v-if="failure" severity="error" :closable="false">{{ failure }}</Message>
    <p v-else-if="problems && !problems.length" class="m-0 rounded-xl border border-surface-200 px-5 py-8 text-center text-sm text-muted-color dark:border-surface-700">
      Nothing went wrong in a build in the last {{ days }} days.
    </p>

    <article v-for="(summary, index) in problems ?? []" :key="index" class="mb-2 rounded-xl border border-surface-200 dark:border-surface-700">
      <button type="button" class="flex w-full cursor-pointer items-center gap-3 px-5 py-3 text-left" @click="toggle(index)">
        <ChevronRight :size="16" :class="['shrink-0 text-surface-400 transition-transform', open.has(index) ? 'rotate-90' : '']" aria-hidden="true" />
        <span class="min-w-0 flex-1">
          <span class="flex items-center gap-2">
            <Tag :value="named(summary).title" :severity="named(summary).severity" class="shrink-0" />
            <span class="truncate text-sm text-surface-800 dark:text-surface-100" v-tooltip.top="named(summary).text">{{ named(summary).text }}</span>
          </span>
          <span class="mt-1 flex flex-wrap items-center gap-x-4 gap-y-0.5 text-xs text-muted-color">
            <span>{{ plural(summary.turns, 'turn') }} in {{ plural(summary.conversations, 'build') }} of {{ plural(summary.organizations, 'organization') }}</span>
            <span v-if="summary.unrecoveredTurns" class="flex items-center gap-1.5">
              <span class="h-2 w-2 shrink-0 rounded-full bg-red-500" aria-hidden="true" />{{ plural(summary.unrecoveredTurns, 'turn') }} did not get past it
            </span>
            <span v-if="summary.endedConversations" class="flex items-center gap-1.5">
              <span class="h-2 w-2 shrink-0 rounded-full bg-red-500" aria-hidden="true" />{{ plural(summary.endedConversations, 'build') }} stopped on it
            </span>
          </span>
        </span>
        <TimePill :date="summary.lastSeen" class="shrink-0" />
      </button>

      <!-- the latest turns it happened in, each opening its conversation at that turn -->
      <ul v-if="open.has(index)" class="m-0 list-none border-t border-surface-200 p-0 dark:border-surface-700">
        <li v-for="occurrence in summary.occurrences" :key="`${occurrence.conversationId}:${occurrence.turn}`"
            class="border-b border-surface-100 last:border-b-0 dark:border-surface-800">
          <RouterLink :to="builderReviewPath(occurrence.organizationId, occurrence.conversationId, occurrence.turn + 1)"
                      class="flex items-center gap-4 px-5 py-2 text-xs hover:bg-surface-50 dark:hover:bg-surface-800/50">
            <span class="w-56 min-w-0 shrink-0">
              <span class="block truncate text-sm font-medium text-surface-900 dark:text-surface-0">{{ occurrence.title ?? 'Untitled' }}</span>
              <span class="block truncate text-muted-color">{{ occurrence.organizationId }} / {{ occurrence.applicationId }}</span>
            </span>
            <span class="w-14 shrink-0 text-muted-color">Turn {{ occurrence.turn + 1 }}</span>
            <span class="min-w-0 flex-1 truncate text-surface-800 dark:text-surface-100" v-tooltip.top="occurrence.detail ?? undefined">{{ occurrence.detail }}</span>
            <span class="flex w-40 shrink-0 items-center gap-1.5 text-muted-color">
              <span :class="['h-2 w-2 shrink-0 rounded-full', occurrence.recovered ? 'bg-green-500' : 'bg-red-500']" aria-hidden="true" />
              {{ occurrence.recovered ? 'The turn got past it' : occurrence.latestTurn ? 'The build stopped here' : 'The turn did not get past it' }}
            </span>
            <TimePill :date="occurrence.started" class="shrink-0" />
          </RouterLink>
        </li>
        <li v-if="summary.turns > summary.occurrences.length" class="px-5 py-2 text-xs text-muted-color">
          The latest {{ summary.occurrences.length }} of {{ summary.turns }} turns.
        </li>
      </ul>
    </article>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import Message from 'primevue/message'
import SelectButton from 'primevue/selectbutton'
import Tag from 'primevue/tag'
import { ChevronRight } from '@lucide/vue'

import { Kinotic } from '@kinotic-ai/core'
import type { UseProblemSummary } from '@kinotic-ai/system-api'
import { TimePill } from '@kinotic-ai/frontend-common'

import { builderReviewPath, problemName } from '@/util/builderReview'
import { plural } from '@/util/formats'

/**
 * What goes wrong in the turns in which applications are built with Kin, across every organization:
 * one row for each problem with how many turns, builds and organizations it reached, the problems
 * that stopped the most turns first. An opened problem lists the latest turns it happened in.
 */

const SPANS = [
  { label: 'Last 7 days', days: 7 },
  { label: 'Last 30 days', days: 30 }
]
const DAY_MS = 24 * 60 * 60 * 1000

const days = ref(7)
const problems = ref<UseProblemSummary[] | null>(null)
const failure = ref<string | null>(null)
const open = ref(new Set<number>())

function named(summary: UseProblemSummary) {
  return problemName(summary.problem)
}

function toggle(index: number) {
  if (!open.value.delete(index)) {
    open.value.add(index)
  }
}

async function load() {
  problems.value = null
  failure.value = null
  open.value = new Set()
  try {
    problems.value = await Kinotic.useReviews.findProblems(new Date(Date.now() - days.value * DAY_MS).toISOString())
  } catch (err) {
    failure.value = err instanceof Error ? err.message : String(err)
  }
}

defineExpose({ refresh: load })

watch(days, load, { immediate: true })
</script>
