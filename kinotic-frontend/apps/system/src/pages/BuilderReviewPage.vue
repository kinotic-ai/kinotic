<template>
  <div class="flex flex-col">
    <PageHeader :title="opened?.review.title ?? 'Builder conversation'">
      <template #eyebrow>
        <RouterLink to="/builder-reviews" class="hover:underline">Builder conversations</RouterLink>
        <i class="pi pi-chevron-right" :style="{ fontSize: '10px' }" />
        <span class="truncate font-mono">{{ conversationId }}</span>
      </template>
      <template #actions>
        <Button :label="`Open ${organizationId}`" icon="pi pi-building" severity="secondary" outlined
                @click="router.push(organizationPath(organizationId))" />
      </template>
    </PageHeader>

    <Message v-if="failure" severity="error" :closable="false">{{ failure }}</Message>

    <template v-if="opened">
      <!-- what the conversation adds up to, and what answered it -->
      <section class="mb-6 flex flex-wrap gap-x-10 gap-y-3 rounded-xl border border-surface-200 bg-surface-0 px-5 py-4 dark:border-surface-700 dark:bg-surface-800/30">
        <div v-for="fact in summary" :key="fact.label" class="leading-tight">
          <div class="text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">{{ fact.label }}</div>
          <div :class="['mt-0.5 text-sm font-semibold text-surface-950 dark:text-surface-0', fact.mono ? 'font-mono' : 'tabular-nums']">{{ fact.value }}</div>
        </div>
      </section>

      <Message v-if="!opened.conversation" severity="warn" :closable="false" class="mb-4">
        What was said in this conversation is no longer stored; the record of its turns is shown without it.
      </Message>

      <article v-for="(turn, index) in turns" :key="index" class="mb-6 rounded-xl border border-surface-200 dark:border-surface-700">
        <header class="flex flex-wrap items-center gap-x-3 gap-y-2 border-b border-surface-200 px-5 py-3 dark:border-surface-700">
          <span class="text-sm font-semibold text-surface-950 dark:text-surface-0">Turn {{ index + 1 }}</span>
          <Tag :value="outcomeLabel(turn.record.outcome)" :severity="outcomeSeverity(turn.record.outcome)" />
          <Tag v-for="flag in turn.flags" :key="flag" :value="FLAGS[flag].label" :severity="FLAGS[flag].severity"
               v-tooltip.top="FLAGS[flag].description" />
          <span class="ml-auto flex flex-wrap items-center gap-x-4 text-xs text-muted-color">
            <span>{{ DatetimeUtil.formatDate(turn.record.started) }}</span>
            <span>{{ formatDuration(turn.durationMs) }}</span>
            <span>{{ plural(turn.record.modelCalls.length, 'answer') }}, {{ plural(turn.record.toolCalls, 'tool call') }}</span>
            <span v-tooltip.top="tokenBreakdown(turn.record)">{{ formatTokens(totalTokens([turn.record])) }} tokens</span>
            <span class="font-mono">{{ turn.record.model ?? 'no model' }}</span>
            <RouterLink v-if="turn.record.traceId" :to="tracePath(turn.record)" class="text-primary hover:underline">Trace</RouterLink>
          </span>
        </header>

        <div class="flex flex-col gap-3 px-5 py-4">
          <div v-if="turn.message" class="self-end max-w-[80%] whitespace-pre-wrap rounded-xl bg-primary-50 px-4 py-2.5 text-sm text-surface-950 dark:bg-primary-900/30 dark:text-surface-0">{{ turn.message }}</div>

          <!-- the answers of the model and the tool calls between them, in the order they started -->
          <ol class="m-0 flex list-none flex-col gap-1.5 p-0">
            <li v-for="(event, position) in turn.events" :key="position">
              <div v-if="event.call" class="flex flex-wrap items-center gap-x-3 rounded-lg bg-surface-50 px-3 py-1.5 text-xs dark:bg-surface-800/50">
                <BrainCircuit :size="14" :stroke-width="1.75" class="shrink-0 text-surface-400" aria-hidden="true" />
                <span class="font-medium text-surface-800 dark:text-surface-100">Model answered</span>
                <Tag v-if="event.call.cutOff" value="Cut off" severity="warn" />
                <Tag v-else-if="!event.call.finishReason" value="Failed" severity="danger" />
                <span v-else class="font-mono text-muted-color">{{ event.call.finishReason }}</span>
                <span class="ml-auto tabular-nums text-muted-color">
                  {{ formatTokens(event.call.inputTokens) }} in, {{ formatTokens(event.call.cacheReadTokens) }} cached,
                  {{ formatTokens(event.call.cacheWriteTokens) }} written, {{ formatTokens(event.call.outputTokens) }} out
                </span>
                <span class="w-16 text-right tabular-nums text-muted-color">{{ formatDuration(event.call.durationMs) }}</span>
              </div>
              <details v-else-if="event.step" class="rounded-lg border border-surface-200 px-3 py-1.5 text-xs dark:border-surface-700">
                <summary class="flex cursor-pointer flex-wrap items-center gap-x-3">
                  <Wrench :size="14" :stroke-width="1.75" class="shrink-0 text-surface-400" aria-hidden="true" />
                  <span class="font-mono font-medium text-surface-800 dark:text-surface-100">{{ event.step.tool }}</span>
                  <Tag v-if="event.step.failed" value="Failed" severity="danger" />
                  <span class="min-w-0 flex-1 truncate font-mono text-muted-color">{{ event.step.input }}</span>
                  <span v-if="event.step.durationMs !== null" class="w-16 text-right tabular-nums text-muted-color">{{ formatDuration(event.step.durationMs) }}</span>
                </summary>
                <div class="mt-2 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">Arguments</div>
                <pre class="m-0 whitespace-pre-wrap break-words font-mono">{{ event.step.input }}</pre>
                <div class="mt-2 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">Answer</div>
                <pre class="m-0 whitespace-pre-wrap break-words font-mono">{{ event.step.result }}</pre>
              </details>
            </li>
          </ol>

          <div v-if="turn.reply" class="max-w-[80%] whitespace-pre-wrap rounded-xl bg-surface-100 px-4 py-2.5 text-sm text-surface-950 dark:bg-surface-800 dark:text-surface-0">{{ turn.reply }}</div>

          <div class="text-xs text-muted-color">
            Configuration <span class="font-mono">{{ turn.record.llmConfiguration }}</span>,
            prompt <span class="font-mono">{{ turn.record.promptHash }}</span>,
            skills <span class="font-mono">{{ turn.record.skillsVersion }}</span>
          </div>
        </div>
      </article>

      <section class="text-xs text-muted-color">
        <div class="mb-1 text-[0.6875rem] font-semibold uppercase tracking-wider">Opened by</div>
        <div v-for="read in opened.reads" :key="read.id">
          <span class="font-mono">{{ read.readerId }}</span> on {{ DatetimeUtil.formatDate(read.read) }}
        </div>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import { BrainCircuit, Wrench } from '@lucide/vue'

import { Kinotic } from '@kinotic-ai/core'
import type { UseStep } from '@kinotic-ai/app-api'
import type { UseModelCall, UseReviewedConversation, UseTurnRecord } from '@kinotic-ai/system-api'
import { DatetimeUtil, PageHeader } from '@kinotic-ai/frontend-common'
import { formatDuration, traceWindowQuery } from '@kinotic-ai/frontend-common/management'

import { FLAG_ORDER, FLAGS, formatTokens, outcomeLabel, outcomeSeverity, totalTokens } from '@/util/builderReview'
import { organizationPath } from '@/util/scope'

/**
 * One conversation in which an application is built with Kin, opened from the list of them: each
 * turn with the user's message, the answers of the model and the tool calls between them in the
 * order they started, and Kin's reply. Opening the page records that the signed-in system user
 * read the conversation.
 */
const props = defineProps<{
  organizationId: string
  conversationId: string
}>()

/** An answer of the model or a tool call, placed in its turn by when it started. */
interface TurnEvent {
  started: number
  call?: UseModelCall
  step?: UseStep
}

const router = useRouter()

const opened = ref<UseReviewedConversation | null>(null)
const failure = ref<string | null>(null)

const turns = computed(() => (opened.value?.review.turns ?? []).map(record => {
  const messages = opened.value?.conversation?.messages ?? []
  const reply = record.replyIndex !== null ? messages[record.replyIndex] : undefined
  const events: TurnEvent[] = [
    ...record.modelCalls.map(call => ({ started: Date.parse(call.started), call })),
    // a step recorded before calls were timed sorts after the answers
    ...(reply?.steps ?? []).map(step => ({ started: step.started ? Date.parse(step.started) : Number.MAX_SAFE_INTEGER, step }))
  ].sort((a, b) => a.started - b.started)
  return {
    record,
    // the outcome's own flag says what the outcome tag beside it already does
    flags: FLAG_ORDER.filter(flag => record.flags.includes(flag) && flag as string !== record.outcome),
    durationMs: Date.parse(record.ended) - Date.parse(record.started),
    message: messages[record.messageIndex]?.text,
    reply: reply?.text,
    events
  }
}))

const summary = computed(() => {
  const records = opened.value?.review.turns ?? []
  const distinct = (values: Array<string | null>) => [...new Set(values.filter(value => value))].join(', ') || '—'
  return [
    { label: 'Application', value: opened.value?.review.applicationId ?? '', mono: true },
    { label: 'Turns', value: String(records.length) },
    { label: 'Time answering', value: formatDuration(turns.value.reduce((sum, turn) => sum + turn.durationMs, 0)) },
    { label: 'Tokens', value: formatTokens(totalTokens(records)) },
    { label: 'Model', value: distinct(records.map(record => record.model)), mono: true },
    { label: 'Prompt', value: distinct(records.map(record => record.promptHash)), mono: true },
    { label: 'Skills', value: distinct(records.map(record => record.skillsVersion)), mono: true }
  ]
})

function plural(count: number, noun: string): string {
  return `${count} ${noun}${count === 1 ? '' : 's'}`
}

function tokenBreakdown(record: UseTurnRecord): string {
  return `${record.inputTokens} input, ${record.cacheReadTokens} read from the cache, `
      + `${record.cacheWriteTokens} written to the cache, ${record.outputTokens} output`
}

// Kin's turns are traced by the management server, whose traces the system's Observability reads
function tracePath(record: UseTurnRecord) {
  return {
    path: `/observability/traces/${record.traceId}`,
    query: traceWindowQuery({ start: Date.parse(record.started) - 60_000, end: Date.parse(record.ended) + 60_000 })
  }
}

async function open() {
  opened.value = null
  failure.value = null
  try {
    opened.value = await Kinotic.useReviews.readConversation(props.organizationId, props.conversationId)
  } catch (err) {
    failure.value = err instanceof Error ? err.message : String(err)
  }
}

watch(() => [props.organizationId, props.conversationId], open, { immediate: true })
</script>
