<template>
  <div class="flex flex-col gap-5 border-t border-surface-200 px-5 py-5 dark:border-surface-700">
    <div class="flex items-start justify-between gap-4">
      <Button v-if="turn.record" label="Copy as a fix brief" icon="pi pi-copy" size="small" severity="secondary" outlined class="shrink-0"
              v-tooltip.top="'The turn written out for whoever fixes it: the message, what Kin said and did, each failed call in full, and the prompt and skills it ran with'"
              @click="emit('copyBrief')" />
      <!-- the member's side of the turn, on the right as in the chat they typed it in -->
      <div v-if="turn.message" class="ml-auto flex min-w-0 max-w-[80%] flex-col items-end gap-1.5">
        <div class="text-xs text-muted-color">
          <span class="font-semibold text-surface-900 dark:text-surface-0">{{ memberName }}</span>
          <span v-if="turn.sent" class="ml-2">{{ DatetimeUtil.formatDate(turn.sent) }}</span>
        </div>
        <div class="max-h-48 overflow-y-auto whitespace-pre-wrap rounded-2xl rounded-tr-md bg-primary-50 px-4 py-2.5 text-sm text-surface-950 dark:bg-primary-500/15 dark:text-surface-0">{{ turn.message }}</div>
      </div>
    </div>

    <!-- why the turn is flagged, and what else is told about it -->
    <ul v-if="turn.findings.length || turn.notes.length" class="m-0 flex list-none flex-col gap-1.5 rounded-xl border border-surface-200 px-4 py-3 text-xs dark:border-surface-700">
      <li v-for="(finding, index) in turn.findings" :key="`finding-${index}`" class="flex items-start gap-2">
        <Flag :size="13" :stroke-width="2" class="mt-0.5 shrink-0 fill-red-500 text-red-500" aria-hidden="true" />
        <span class="min-w-0"><span class="font-semibold text-surface-900 dark:text-surface-0">{{ finding.title }}</span>
          <span class="ml-2 break-words text-surface-700 dark:text-surface-200">{{ finding.detail }}</span></span>
      </li>
      <li v-for="(note, index) in turn.notes" :key="`note-${index}`" class="flex items-start gap-2 text-muted-color">
        <Info :size="13" :stroke-width="2" class="mt-0.5 shrink-0" aria-hidden="true" />
        <span class="min-w-0"><span class="font-semibold">{{ note.label }}</span><span class="ml-2 break-words">{{ note.detail }}. Not a flag.</span></span>
      </li>
    </ul>

    <!-- Kin's side: what it did, then what it answered -->
    <div class="flex max-w-[88%] flex-col gap-2">
      <div class="text-xs text-muted-color">
        <span class="font-semibold text-surface-900 dark:text-surface-0">Kin</span>
        <span v-if="turn.record" class="ml-2">worked {{ formatSpan(turn.durationMs) }}, {{ plural(turn.record.modelCalls.length, 'answer') }}, {{ plural(turn.record.toolCalls, 'tool call') }}</span>
      </div>

      <div v-if="turn.record || turn.events.length" class="rounded-xl border border-surface-200 px-3 py-3 dark:border-surface-700">
        <!-- where the turn's time went -->
        <div v-if="timeParts.length" class="flex h-2 overflow-hidden rounded-full bg-surface-100 dark:bg-surface-800">
          <div v-for="part in timeParts" :key="part.label" :class="part.bar" :style="{ width: `${part.share}%` }" />
        </div>
        <div v-if="timeParts.length" class="mt-1.5 flex flex-wrap gap-x-5 gap-y-1 text-xs text-muted-color">
          <span v-for="part in timeParts" :key="part.label" class="flex items-center gap-1.5">
            <span :class="['h-2 w-2 rounded-full', part.bar]" />{{ part.label }} {{ formatSpan(part.ms) }}
          </span>
        </div>

        <div :class="['mb-2 flex items-center gap-3 text-xs', timeParts.length ? 'mt-4' : '']">
          <span class="font-semibold uppercase tracking-wider text-muted-color">{{ showAll ? 'Every step' : 'Key steps' }}</span>
          <span class="text-muted-color">{{ shown.length }} of {{ turn.events.length }}</span>
          <button v-if="keyEvents.length < turn.events.length" type="button" class="cursor-pointer text-primary hover:underline"
                  @click="showAll = !showAll">
            {{ showAll ? 'Show key steps only' : 'Show every step' }}
          </button>
          <span v-if="loading" class="ml-auto text-muted-color">Reading the full transcript</span>
        </div>
        <p v-if="!shown.length" class="m-0 text-xs text-muted-color">The turn made no commit, and no call failed or was repeated.</p>
        <ol class="m-0 flex list-none flex-col gap-1 p-0">
          <li v-for="event in shown" :key="turn.events.indexOf(event)">
            <template v-if="event.call">
              <div class="flex items-center gap-x-3 rounded-lg px-3 py-1.5 text-xs">
                <BrainCircuit :size="14" :stroke-width="1.75" class="shrink-0 text-surface-400" aria-hidden="true" />
                <span :class="event.call.cutOff || !event.call.finishReason ? 'font-medium text-red-700 dark:text-red-400' : 'text-muted-color'">
                  {{ event.call.cutOff ? 'Answer cut off at the output limit' : !event.call.finishReason ? 'Model call failed' : event.said ? 'Kin said' : 'Model answered' }}
                </span>
                <span class="ml-auto tabular-nums text-muted-color">{{ formatTokens(event.call.outputTokens) }} out</span>
                <span class="w-16 text-right tabular-nums text-muted-color">{{ formatSpan(event.call.durationMs) }}</span>
              </div>
              <!-- what Kin said before the calls that follow, as it reads in the chat -->
              <KinReply v-if="event.said" :text="event.said" class="mb-1 ml-[26px] max-h-40 w-fit max-w-full overflow-y-auto rounded-2xl rounded-tl-md bg-surface-100 px-3 py-2 text-xs text-surface-950 dark:bg-surface-800 dark:text-surface-0" />
            </template>
            <details v-else-if="event.step"
                     :class="['rounded-lg border px-3 py-1.5 text-xs', hasProblem(event.step) ? FAILED_STEP : 'border-surface-200 dark:border-surface-700']">
              <summary class="flex cursor-pointer flex-col gap-1">
                <div class="flex items-center gap-x-3">
                  <component :is="STEP_ICONS[event.step.type]" :size="14" :stroke-width="1.75" aria-hidden="true"
                             :class="['shrink-0', hasProblem(event.step) ? 'text-red-500' : 'text-surface-400']" />
                  <span :class="['shrink-0 font-medium', event.step.problem ? 'text-red-700 dark:text-red-400' : 'text-surface-800 dark:text-surface-100']">{{ event.step.label }}</span>
                  <span v-if="event.step.type === ReviewStepType.DEPLOYMENT && event.step.commitSha" class="shrink-0 font-mono text-muted-color">{{ shortSha(event.step.commitSha) }}</span>
                  <span v-if="event.step.repeated" class="shrink-0 rounded-full bg-surface-100 px-2 py-0.5 text-[0.6875rem] font-medium text-muted-color dark:bg-surface-800"
                        v-tooltip.top="'An earlier call of this turn named the same tool with the same arguments'">repeated</span>
                  <span class="min-w-0 flex-1 truncate text-muted-color">{{ event.step.detail }}</span>
                  <span v-if="event.step.deployment" class="flex shrink-0 items-center gap-1.5 text-muted-color">
                    <span :class="['h-2 w-2 rounded-full', event.step.deployment.problem ? 'bg-red-500' : 'bg-green-500']" />
                    {{ deploymentStatus(event.step.deployment) }}
                  </span>
                  <a v-if="event.step.type === ReviewStepType.COMMIT && commitUrl(event.step)" :href="commitUrl(event.step) ?? undefined" target="_blank" rel="noopener"
                     class="shrink-0 text-primary hover:underline" @click.stop>View commit</a>
                  <span v-if="!event.step.deployment && event.step.step.durationMs !== null" class="w-16 shrink-0 text-right tabular-nums text-muted-color">{{ formatSpan(event.step.step.durationMs) }}</span>
                </div>
                <!-- why a commit's deployment went wrong, which the row's own line gives to the commit's message -->
                <div v-if="event.step.deployment?.problem && event.step.deployment.detail" class="line-clamp-2 pl-[26px] text-red-700 dark:text-red-400">{{ event.step.deployment.detail }}</div>
              </summary>
              <dl class="m-0 mt-2 grid grid-cols-[max-content_minmax(0,1fr)] gap-x-4 gap-y-1.5 border-t border-surface-200 pt-2 dark:border-surface-700">
                <dt class="text-muted-color">Tool</dt>
                <dd class="m-0 font-mono text-surface-800 dark:text-surface-100">{{ event.step.step.tool }}</dd>
                <template v-for="field in fields(event.step)" :key="field.name">
                  <dt :class="field.wide ? 'col-span-2 mt-1 break-all font-mono text-surface-800 dark:text-surface-100' : 'text-muted-color'">{{ field.name }}</dt>
                  <dd :class="['m-0 max-h-48 overflow-y-auto whitespace-pre-wrap break-words text-surface-800 dark:text-surface-100',
                               field.wide ? 'col-span-2 rounded-lg bg-surface-50 px-3 py-2 dark:bg-surface-800/60' : '']">
                    <template v-for="(part, index) in linked(field.value)" :key="index">
                      <a v-if="part.url" :href="part.text" target="_blank" rel="noopener noreferrer" class="text-primary hover:underline">{{ part.text }}</a>
                      <template v-else>{{ part.text }}</template>
                    </template>
                  </dd>
                </template>
              </dl>
              <p v-if="isCutOff(event.step)" class="m-0 mt-2 text-muted-color">
                Only the start of this call is kept: the first 300 characters of its arguments and the first 600 of its answer.
              </p>
            </details>
          </li>
        </ol>
      </div>

      <KinReply v-if="turn.reply" :text="turn.reply" class="max-h-72 self-start overflow-y-auto rounded-2xl rounded-tl-md bg-surface-100 px-4 py-2.5 text-sm text-surface-950 dark:bg-surface-800 dark:text-surface-0" />
      <p v-else class="m-0 text-sm font-medium text-red-700 dark:text-red-400">The turn ended without a closing reply from Kin.</p>
    </div>

    <div v-if="turn.record" class="flex flex-wrap items-center gap-x-5 gap-y-1 border-t border-surface-100 pt-3 text-xs text-muted-color dark:border-surface-800">
      <span class="font-mono">{{ turn.record.model ?? 'no model' }}</span>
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
import Button from 'primevue/button'
import { BookOpen, BrainCircuit, FileText, Flag, GitCommitHorizontal, Info, Rocket, Wrench } from '@lucide/vue'

import { DatetimeUtil } from '@kinotic-ai/frontend-common'
import { traceWindowQuery } from '@kinotic-ai/frontend-common/management'

import KinReply from '@/components/KinReply.vue'
import type { ReviewedEvent, ReviewedTurn } from '@/util/builderReview'
import { ReviewStepType, shortSha, type ReviewedArgument, type ReviewedStep } from '@/util/builderSteps'
import { formatSpan, formatTokens, plural } from '@/util/formats'

/**
 * One turn of a builder conversation, opened and laid out as the chat it was: the member's message
 * on the right, and on the left what Kin said and did and what it replied. It leads with why the
 * turn is flagged. It shows the steps that decide how a turn went, which are its commits, its
 * deployments, its reports of a missing feature, its repeated calls, its failed calls with what Kin
 * said before them and its answers cut off, until the reviewer asks for every step.
 */
const props = defineProps<{
  turn: ReviewedTurn
  /** The name shown over the member's message. */
  memberName: string
  /** The page of a commit on the repository's host, or null when the host has none to link. */
  commitUrl: (step: ReviewedStep) => string | null
  /** Whether the turn's full transcript is being read. */
  loading: boolean
}>()

const emit = defineEmits<{
  /** The reviewer asked for the turn as a fix brief. */
  copyBrief: []
}>()

const STEP_ICONS: Record<ReviewStepType, Component> = {
  [ReviewStepType.READ]: FileText,
  [ReviewStepType.GUIDE]: BookOpen,
  [ReviewStepType.COMMIT]: GitCommitHorizontal,
  [ReviewStepType.DEPLOYMENT]: Rocket,
  [ReviewStepType.REPORT]: Flag,
  [ReviewStepType.SERVICE]: Wrench
}

// the tinted row the console's job and trace views give a failure
const FAILED_STEP = 'border-red-100 bg-red-50/60 dark:border-red-500/25 dark:bg-red-500/[0.07]'

// the steps that decide how a turn went whether or not they failed
const KEY_STEP_TYPES = [ReviewStepType.COMMIT, ReviewStepType.DEPLOYMENT, ReviewStepType.REPORT]

const showAll = ref(false)

function isKey(event: ReviewedEvent): boolean {
  const step = event.step
  return step ? step.problem || step.repeated || KEY_STEP_TYPES.includes(step.type)
      : !!event.call && (event.call.cutOff || !event.call.finishReason)
}

// what Kin said right before a call that went wrong is the reason it gave for making the call
const keyEvents = computed(() => props.turn.events.filter((event, index, events) => {
  const next = events[index + 1]?.step
  return isKey(event) || !!event.said && !!next && hasProblem(next)
}))
const shown = computed(() => showAll.value ? props.turn.events : keyEvents.value)

const timeParts = computed(() => {
  const time = props.turn.time
  // calls that ran side by side add up to more than the turn took, so the shares are of their sum
  const total = time.model + time.tools + time.deployment + time.other
  return [
    { label: 'Model', ms: time.model, bar: 'bg-primary-500' },
    { label: 'Tools', ms: time.tools, bar: 'bg-primary-300 dark:bg-primary-300/70' },
    { label: 'Waiting on deployments', ms: time.deployment, bar: 'bg-surface-400 dark:bg-surface-500' },
    { label: 'Between calls', ms: time.other, bar: 'bg-surface-200 dark:bg-surface-700' }
  ].filter(part => part.ms > 0).map(part => ({ ...part, share: total ? part.ms / total * 100 : 0 }))
})

// Kin's turns are traced by the management server, whose traces the system's Observability reads
const tracePath = computed(() => ({
  path: `/observability/traces/${props.turn.record?.traceId}`,
  query: traceWindowQuery({ start: Date.parse(props.turn.record?.started ?? '') - 60_000, end: Date.parse(props.turn.record?.ended ?? '') + 60_000 })
}))

function hasProblem(step: ReviewedStep): boolean {
  return step.problem || !!step.deployment?.problem
}

function deploymentStatus(deployment: ReviewedStep): string {
  const took = deployment.step.durationMs
  return deployment.problem || took === null ? deployment.label : `Deployed in ${formatSpan(took)}`
}

// a call's arguments by name, then what the tool answered and what the wait for its deployment answered
function fields(step: ReviewedStep): ReviewedArgument[] {
  return [
    ...step.arguments,
    { name: 'Answer', value: step.step.result },
    ...(step.deployment ? [{ name: 'Deployment', value: step.deployment.step.result }] : [])
  ].filter(field => field.value)
}

function isCutOff(step: ReviewedStep): boolean {
  return !step.whole && [step.step, step.deployment?.step].some(kept => !!kept && (kept.input.endsWith('...') || kept.result.endsWith('...')))
}

// the addresses in a tool's answer, such as where a deployment serves, open as links
function linked(text: string): { text: string, url: boolean }[] {
  return text.split(/(https?:\/\/[^\s,)"']+)/).filter(part => part).map(part => ({ text: part, url: /^https?:\/\//.test(part) }))
}
</script>
