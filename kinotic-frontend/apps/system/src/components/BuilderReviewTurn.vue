<template>
  <div class="flex flex-col gap-4 border-t border-surface-200 px-5 py-4 dark:border-surface-700">
    <div v-if="turn.message" class="max-h-40 max-w-[80%] self-end overflow-y-auto whitespace-pre-wrap rounded-xl bg-primary-50 px-4 py-2.5 text-sm text-surface-950 dark:bg-primary-900/30 dark:text-surface-0">{{ turn.message }}</div>

    <!-- where the turn's time went -->
    <div>
      <div class="flex h-2 overflow-hidden rounded-full bg-surface-100 dark:bg-surface-800">
        <div v-for="part in timeParts" :key="part.label" :class="part.bar" :style="{ width: `${part.share}%` }" />
      </div>
      <div class="mt-1.5 flex flex-wrap gap-x-5 gap-y-1 text-xs text-muted-color">
        <span v-for="part in timeParts" :key="part.label" class="flex items-center gap-1.5">
          <span :class="['h-2 w-2 rounded-full', part.bar]" />{{ part.label }} {{ formatSpan(part.ms) }}
        </span>
      </div>
    </div>

    <div>
      <div class="mb-2 flex items-center gap-3 text-xs">
        <span class="font-semibold uppercase tracking-wider text-muted-color">{{ showAll ? 'Every step' : 'Key steps' }}</span>
        <span class="text-muted-color">{{ shown.length }} of {{ turn.events.length }}</span>
        <button v-if="keyEvents.length < turn.events.length" type="button" class="cursor-pointer text-primary hover:underline"
                @click="showAll = !showAll">
          {{ showAll ? 'Show key steps only' : 'Show every step' }}
        </button>
      </div>
      <p v-if="!shown.length" class="m-0 text-xs text-muted-color">The turn made no commit and no call failed.</p>
      <ol class="m-0 flex list-none flex-col gap-1 p-0">
        <li v-for="event in shown" :key="turn.events.indexOf(event)">
          <div v-if="event.call" class="flex items-center gap-x-3 rounded-lg px-3 py-1.5 text-xs">
            <BrainCircuit :size="14" :stroke-width="1.75" class="shrink-0 text-surface-400" aria-hidden="true" />
            <span :class="event.call.cutOff || !event.call.finishReason ? 'font-medium text-red-600 dark:text-red-400' : 'text-muted-color'">
              {{ event.call.cutOff ? 'Answer cut off at the output limit' : event.call.finishReason ? 'Model answered' : 'Model call failed' }}
            </span>
            <span class="ml-auto tabular-nums text-muted-color">{{ formatTokens(event.call.outputTokens) }} out</span>
            <span class="w-16 text-right tabular-nums text-muted-color">{{ formatSpan(event.call.durationMs) }}</span>
          </div>
          <details v-else-if="event.step"
                   :class="['rounded-lg border px-3 py-1.5 text-xs', event.step.problem ? 'border-red-200 bg-red-50/60 dark:border-red-500/30 dark:bg-red-500/10' : 'border-surface-200 dark:border-surface-700']">
            <summary class="flex cursor-pointer items-center gap-x-3">
              <component :is="STEP_ICONS[event.step.type]" :size="14" :stroke-width="1.75" aria-hidden="true"
                         :class="['shrink-0', event.step.problem ? 'text-red-500' : 'text-surface-400']" />
              <span :class="['shrink-0 font-medium', event.step.problem ? 'text-red-700 dark:text-red-300' : 'text-surface-800 dark:text-surface-100']">{{ event.step.label }}</span>
              <a v-if="event.step.type === ReviewStepType.COMMIT && commitUrl(event.step)" :href="commitUrl(event.step) ?? undefined" target="_blank" rel="noopener"
                 class="shrink-0 text-primary hover:underline" @click.stop>View commit</a>
              <span class="min-w-0 flex-1 truncate text-muted-color">{{ event.step.detail }}</span>
              <span v-if="event.step.step.durationMs !== null" class="w-16 shrink-0 text-right tabular-nums text-muted-color">{{ formatSpan(event.step.step.durationMs) }}</span>
            </summary>
            <div class="mt-2 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">
              {{ event.step.step.tool }} arguments{{ event.step.step.input.endsWith('...') ? ', the first 300 characters' : '' }}
            </div>
            <pre class="m-0 max-h-60 overflow-y-auto whitespace-pre-wrap break-words font-mono">{{ formatted(event.step.step.input) }}</pre>
            <div class="mt-2 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">
              Answer{{ event.step.step.result.endsWith('...') ? ', the first 600 characters' : '' }}
            </div>
            <pre class="m-0 max-h-60 overflow-y-auto whitespace-pre-wrap break-words font-mono">{{ event.step.step.result }}</pre>
          </details>
        </li>
      </ol>
    </div>

    <div v-if="turn.reply" class="max-h-60 max-w-[80%] overflow-y-auto whitespace-pre-wrap rounded-xl bg-surface-100 px-4 py-2.5 text-sm text-surface-950 dark:bg-surface-800 dark:text-surface-0">{{ turn.reply }}</div>
    <p v-else class="m-0 text-xs text-muted-color">Kin said nothing in this turn.</p>

    <div class="flex flex-wrap items-center gap-x-5 gap-y-1 text-xs text-muted-color">
      <span>{{ DatetimeUtil.formatDate(turn.record.started) }}</span>
      <span class="font-mono">{{ turn.record.model ?? 'no model' }}</span>
      <span>{{ plural(turn.record.modelCalls.length, 'answer') }}, {{ plural(turn.record.toolCalls, 'tool call') }}</span>
      <span>
        {{ formatTokens(turn.record.inputTokens) }} input, {{ formatTokens(turn.record.cacheReadTokens) }} from cache,
        {{ formatTokens(turn.record.cacheWriteTokens) }} to cache, {{ formatTokens(turn.record.outputTokens) }} output
      </span>
      <span>prompt <span class="font-mono">{{ turn.record.promptHash }}</span></span>
      <span>skills <span class="font-mono">{{ turn.record.skillsVersion }}</span></span>
      <RouterLink v-if="turn.record.traceId" :to="tracePath" class="text-primary hover:underline">Trace</RouterLink>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, type Component } from 'vue'
import { BookOpen, BrainCircuit, FileText, GitCommitHorizontal, Rocket, Wrench } from '@lucide/vue'

import { DatetimeUtil } from '@kinotic-ai/frontend-common'
import { traceWindowQuery } from '@kinotic-ai/frontend-common/management'

import { formatSpan, formatTokens, plural, ReviewStepType, type ReviewedEvent, type ReviewedStep, type ReviewedTurn } from '@/util/builderReview'

/**
 * One turn of a builder conversation, opened: the user's message, where the turn's time went, its
 * steps and Kin's reply. It shows the steps that decide how a turn went, which are its commits,
 * its deployments, its failed calls and its answers cut off, until the reviewer asks for every step.
 */
const props = defineProps<{
  turn: ReviewedTurn
  /** The page of a commit on the repository's host, or null when the host has none to link. */
  commitUrl: (step: ReviewedStep) => string | null
}>()

const STEP_ICONS: Record<ReviewStepType, Component> = {
  [ReviewStepType.READ]: FileText,
  [ReviewStepType.GUIDE]: BookOpen,
  [ReviewStepType.COMMIT]: GitCommitHorizontal,
  [ReviewStepType.DEPLOYMENT]: Rocket,
  [ReviewStepType.SERVICE]: Wrench
}

const showAll = ref(false)

function isKey(event: ReviewedEvent): boolean {
  const step = event.step
  return step ? step.problem || step.type === ReviewStepType.COMMIT || step.type === ReviewStepType.DEPLOYMENT
      : !!event.call && (event.call.cutOff || !event.call.finishReason)
}

const keyEvents = computed(() => props.turn.events.filter(isKey))
const shown = computed(() => showAll.value ? props.turn.events : keyEvents.value)

const timeParts = computed(() => {
  const time = props.turn.time
  // calls that ran side by side add up to more than the turn took, so the shares are of their sum
  const total = time.model + time.tools + time.deployment + time.other
  return [
    { label: 'Model', ms: time.model, bar: 'bg-primary-500' },
    { label: 'Tools', ms: time.tools, bar: 'bg-teal-400' },
    { label: 'Waiting on deployments', ms: time.deployment, bar: 'bg-purple-400' },
    { label: 'Between calls', ms: time.other, bar: 'bg-surface-300 dark:bg-surface-600' }
  ].filter(part => part.ms > 0).map(part => ({ ...part, share: total ? part.ms / total * 100 : 0 }))
})

// Kin's turns are traced by the management server, whose traces the system's Observability reads
const tracePath = computed(() => ({
  path: `/observability/traces/${props.turn.record.traceId}`,
  query: traceWindowQuery({ start: Date.parse(props.turn.record.started) - 60_000, end: Date.parse(props.turn.record.ended) + 60_000 })
}))

function formatted(input: string): string {
  let ret = input
  try {
    ret = JSON.stringify(JSON.parse(input), null, 2)
  } catch {
    // arguments cut off at their limit are no longer JSON, and are shown as they were kept
  }
  return ret
}
</script>
