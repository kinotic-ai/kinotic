<template>
  <div class="flex flex-col">
    <PageHeader :title="opened?.review.title ?? 'Builder conversation'">
      <template #eyebrow>
        <RouterLink to="/builder-reviews" class="hover:underline">Builder conversations</RouterLink>
        <i class="pi pi-chevron-right" :style="{ fontSize: '10px' }" />
        <RouterLink :to="builderReviewsPath(organizationId)" class="hover:underline">{{ organization?.name ?? organizationId }}</RouterLink>
      </template>
      <template #actions>
        <Button v-if="application?.primaryUiUrl" label="Open the app" icon="pi pi-external-link" severity="secondary" outlined
                as="a" :href="application.primaryUiUrl" target="_blank" rel="noopener" />
        <Button label="Organization" icon="pi pi-building" severity="secondary" outlined
                @click="router.push(organizationPath(organizationId))" />
      </template>
    </PageHeader>

    <Message v-if="failure" severity="error" :closable="false">{{ failure }}</Message>

    <template v-if="opened">
      <!-- who built what, and where it lives -->
      <div class="-mt-3 mb-5 flex flex-wrap items-center gap-x-6 gap-y-1 text-sm text-muted-color">
        <span>Application
          <RouterLink :to="applicationPath(organizationId, opened.review.applicationId)" class="font-medium text-primary hover:underline">{{ application?.name ?? opened.review.applicationId }}</RouterLink>
        </span>
        <span>Built by <span class="font-medium text-surface-900 dark:text-surface-0">{{ ownerName }}</span></span>
        <span v-for="project in projects" :key="project.id ?? project.name">Repository
          <a v-if="repositoryUrl(project)" :href="repositoryUrl(project) ?? undefined" target="_blank" rel="noopener" class="font-mono text-primary hover:underline">{{ project.repoFullName }}</a>
          <span v-else class="font-mono">{{ project.repoFullName }}</span>
        </span>
        <span>{{ DatetimeUtil.formatDate(opened.review.created) }} to {{ DatetimeUtil.formatDate(opened.review.updated) }}</span>
      </div>

      <!-- what the conversation adds up to -->
      <section class="mb-4 grid grid-cols-2 gap-x-8 gap-y-4 rounded-xl border border-surface-200 bg-surface-0 px-5 py-4 md:grid-cols-3 lg:grid-cols-6 dark:border-surface-700 dark:bg-surface-800/30">
        <div v-for="fact in summary" :key="fact.label" class="leading-tight">
          <div class="text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">{{ fact.label }}</div>
          <div class="mt-1 text-xl font-semibold tabular-nums text-surface-950 dark:text-surface-0">{{ fact.value }}</div>
          <div class="mt-0.5 flex items-center gap-1.5 text-xs text-muted-color">
            <span v-if="fact.alert" class="h-2 w-2 shrink-0 rounded-full bg-red-500" aria-hidden="true" />{{ fact.detail }}
          </div>
        </div>
      </section>

      <!-- every turn as a block as wide as the time it took, tinted when it has something to look at -->
      <section v-if="turns.length > 1" class="mb-4">
        <div class="flex h-7 gap-0.5">
          <button v-for="turn in turns" :key="turn.number" type="button"
                  :class="['flex min-w-5 cursor-pointer items-center justify-center rounded text-[0.6875rem] font-semibold hover:opacity-75', TURN_TINTS[turn.severity]]"
                  :style="{ flexGrow: Math.max(turn.durationMs, 1) }"
                  v-tooltip.top="`Turn ${turn.number}${turn.record ? `: ${formatSpan(turn.durationMs)}` : ''}${turn.findings.length ? `, ${turn.findings.map(finding => finding.title).join(', ')}` : ''}`"
                  @click="show(turn.number)">{{ turn.number }}</button>
        </div>
        <div class="mt-1 text-xs text-muted-color">Each turn is as wide as the time it took, and opens when chosen. A tinted turn has something that went wrong in it.</div>
      </section>

      <div class="mb-2 flex items-center gap-4">
        <h2 class="m-0 text-base font-semibold text-surface-950 dark:text-surface-0">Turns</h2>
        <SelectButton v-if="flaggedTurns.length && flaggedTurns.length < turns.length" v-model="onlyFlagged" :options="turnFilters"
                      option-label="label" option-value="value" :allow-empty="false" size="small" />
        <button type="button" class="ml-auto cursor-pointer text-sm text-primary hover:underline" @click="toggleAll">
          {{ open.size ? 'Collapse all' : 'Expand all' }}
        </button>
      </div>

      <article v-for="turn in listedTurns" :id="`turn-${turn.number}`" :key="turn.number"
               class="mb-2 scroll-mt-4 rounded-xl border border-surface-200 dark:border-surface-700">
        <button type="button" class="flex w-full cursor-pointer items-center gap-3 px-5 py-3 text-left" @click="toggle(turn.number)">
          <ChevronRight :size="16" :class="['shrink-0 text-surface-400 transition-transform', open.has(turn.number) ? 'rotate-90' : '']" aria-hidden="true" />
          <span class="flex w-9 shrink-0 items-center gap-1.5 text-sm font-semibold tabular-nums text-surface-950 dark:text-surface-0">
            {{ turn.number }}
            <Flag v-if="turn.flagged" :size="14" :stroke-width="2" class="fill-red-500 text-red-500" aria-label="Flagged" v-tooltip.top="'Something went wrong in this turn'" />
          </span>
          <span class="min-w-0 flex-1">
            <span class="block truncate text-sm text-surface-800 dark:text-surface-100">{{ turn.message || 'No message' }}</span>
            <span v-if="turn.problem" class="mt-0.5 flex items-center gap-1.5 text-xs text-muted-color">
              <CircleAlert :size="13" :stroke-width="2" class="shrink-0 text-red-500" aria-hidden="true" />
              <span class="truncate">{{ turn.problem }}</span>
            </span>
          </span>
          <Tag v-if="turn.record && turn.record.outcome !== UseTurnOutcome.ANSWERED" :value="outcomeLabel(turn.record.outcome)"
               :severity="outcomeSeverity(turn.record.outcome)" class="shrink-0" />
          <Tag v-for="flag in turn.flags" :key="flag" :value="FLAGS[flag].label" :severity="FLAGS[flag].severity" class="shrink-0"
               v-tooltip.top="FLAGS[flag].description" />
          <span v-if="turn.commits.length" class="shrink-0 text-xs text-muted-color">{{ plural(turn.commits.length, 'commit') }}</span>
          <span class="w-16 shrink-0 text-right text-xs tabular-nums text-muted-color">{{ turn.record ? formatSpan(turn.durationMs) : '' }}</span>
          <span v-if="hasCost" class="w-14 shrink-0 text-right text-xs tabular-nums text-muted-color">{{ turn.record?.costMicroDollars != null ? formatDollars(turn.record.costMicroDollars) : '' }}</span>
        </button>
        <BuilderReviewTurn v-if="open.has(turn.number)" :turn="turn" :member-name="ownerName" :commit-url="commitUrl"
                           :loading="turn.position !== null && reading.has(turn.position)" @copy-brief="copyBrief(turn)" />
      </article>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import SelectButton from 'primevue/selectbutton'
import Tag from 'primevue/tag'
import { useToast } from 'primevue/usetoast'
import { ChevronRight, CircleAlert, Flag } from '@lucide/vue'

import { Kinotic, Pageable } from '@kinotic-ai/core'
import { UseTurnOutcome } from '@kinotic-ai/app-api'
import { RepoHostType, type Application, type Organization, type OrganizationParticipantIdentity, type Project } from '@kinotic-ai/management-api'
import { UseTurnFlagType, type UseReviewedConversation, type UseTranscriptEntry } from '@kinotic-ai/system-api'
import { DatetimeUtil, PageHeader, showErrorToast, TINTS } from '@kinotic-ai/frontend-common'

import BuilderReviewTurn from '@/components/BuilderReviewTurn.vue'
import { fixBrief } from '@/util/builderFixBrief'
import {
  builderReviewPath, builderReviewsPath, countCommits, FLAGS, outcomeLabel, outcomeSeverity, reviewTurns, totalTokens, type ReviewedTurn
} from '@/util/builderReview'
import type { ReviewedStep } from '@/util/builderSteps'
import { formatDollars, formatSpan, formatTokens, plural } from '@/util/formats'
import { applicationPath, organizationPath } from '@/util/scope'

/**
 * One conversation in which an application is built with Kin, opened from the list of them. It
 * leads with what the conversation adds up to and a map of its turns; the turns follow folded to
 * one line each, a flagged turn under a red flag and a turn with something wrong saying what, and
 * an opened turn shows why it is flagged, its message,
 * what Kin said and did, read from the turn's full transcript when one is kept, and Kin's reply.
 * The {@code turn} query parameter opens the conversation at that turn.
 */
const props = defineProps<{
  organizationId: string
  conversationId: string
}>()

// the most of an organization's applications, projects and members read to name those of the conversation
const NAMED = Pageable.create(0, 200)
// a turn with nothing to look at stays neutral, so the tinted ones are what the eye finds
const TURN_TINTS: Record<string, string> = {
  danger: TINTS.red,
  warn: TINTS.orange,
  success: TINTS.ink
}

const route = useRoute()
const router = useRouter()
const toast = useToast()

const opened = ref<UseReviewedConversation | null>(null)
const failure = ref<string | null>(null)
const organization = ref<Organization | null>(null)
const application = ref<Application | null>(null)
const owner = ref<OrganizationParticipantIdentity | null>(null)
const ownerName = computed(() => owner.value?.displayName || owner.value?.email || opened.value?.review.ownerId || 'Member')
const projects = ref<Project[]>([])

const open = ref(new Set<number>())
const onlyFlagged = ref(false)
// the transcripts read so far and the ones being read, by the position of their turn in the review's turns
const transcripts = ref(new Map<number, UseTranscriptEntry[]>())
const reading = ref(new Set<number>())

const turns = computed(() => opened.value ? reviewTurns(opened.value, transcripts.value) : [])
const flaggedTurns = computed(() => turns.value.filter(turn => turn.flagged))
const listedTurns = computed(() => onlyFlagged.value ? flaggedTurns.value : turns.value)
const turnFilters = computed(() => [
  { label: `All ${turns.value.length}`, value: false },
  { label: `Flagged ${flaggedTurns.value.length}`, value: true }
])
const hasCost = computed(() => turns.value.some(turn => turn.record?.costMicroDollars != null))

const summary = computed(() => {
  const records = turns.value.flatMap(turn => turn.record ? [turn.record] : [])
  const sum = (values: number[]) => values.reduce((total, value) => total + value, 0)
  const tokens = totalTokens(records)
  const cached = sum(records.map(record => record.cacheReadTokens))
  const cost = sum(records.map(record => record.costMicroDollars ?? 0))
  const elapsed = records.length ? Date.parse(records[records.length - 1]!.ended) - Date.parse(records[0]!.started) : 0
  const commits = countCommits(turns.value)
  let deployed = 'all deployed'
  if (commits.undeployed) {
    deployed = `${commits.undeployed} not deployed`
  } else if (commits.superseded) {
    deployed = `latest deployed, ${commits.superseded} before it not`
  }
  const problemCalls = sum(turns.value.map(turn => turn.problemCalls))
  const nudges = records.filter(record => record.flags.some(flag => flag === UseTurnFlagType.CONTINUED || flag === UseTurnFlagType.RETRIED)).length
  return [
    { label: 'Turns', value: String(turns.value.length), detail: `${flaggedTurns.value.length} flagged`, alert: flaggedTurns.value.length > 0 },
    { label: 'Kin worked', value: formatSpan(sum(turns.value.map(turn => turn.durationMs))), detail: `over ${formatSpan(elapsed)}`, alert: false },
    hasCost.value
        ? { label: 'Cost', value: formatDollars(cost), detail: `${formatTokens(tokens)} tokens, ${tokens ? Math.round(cached / tokens * 100) : 0}% from cache`, alert: false }
        : { label: 'Tokens', value: formatTokens(tokens), detail: `${tokens ? Math.round(cached / tokens * 100) : 0}% from cache`, alert: false },
    { label: 'Commits', value: String(commits.made), detail: deployed, alert: commits.undeployed > 0 },
    { label: 'Tool calls', value: String(sum(records.map(record => record.toolCalls))), detail: `${problemCalls} failed`, alert: problemCalls > 0 },
    { label: 'Nudges', value: String(nudges), detail: 'said continue or sent again', alert: false }
  ]
})

function repositoryUrl(project: Project): string | null {
  return project.repoHost === RepoHostType.GITHUB ? `https://github.com/${project.repoFullName}` : null
}

function commitUrl(step: ReviewedStep): string | null {
  const project = projects.value.find(candidate => candidate.id === step.projectId)
  const repository = project ? repositoryUrl(project) : null
  return repository && step.commitSha ? `${repository}/commit/${step.commitSha}` : null
}

function toggle(turn: number) {
  if (!open.value.delete(turn)) {
    open.value.add(turn)
  }
}

function toggleAll() {
  open.value = new Set(open.value.size ? [] : listedTurns.value.map(turn => turn.number))
}

async function show(turn: number) {
  open.value.add(turn)
  await nextTick()
  document.getElementById(`turn-${turn}`)?.scrollIntoView({ behavior: 'smooth' })
}

async function readTranscript(position: number) {
  const conversationId = props.conversationId
  reading.value.add(position)
  let transcript: UseTranscriptEntry[] = []
  try {
    transcript = await Kinotic.useReviews.findTurnTranscript(props.organizationId, conversationId, position)
  } catch {
    // the turn is shown from the start of each call its reply kept, as a turn with no transcript is
  }
  // an answer that arrives after another conversation was opened belongs to none of its turns
  if (conversationId === props.conversationId) {
    transcripts.value.set(position, transcript)
    reading.value.delete(position)
  }
}

async function copyBrief(turn: ReviewedTurn) {
  const review = opened.value!.review
  // the button that copies a brief is shown for a turn with a record alone
  const page = router.resolve(builderReviewPath(props.organizationId, props.conversationId, turn.position! + 1)).href
  try {
    await navigator.clipboard.writeText(fixBrief(turn, turn.record!, {
      conversation: review.title ?? 'Untitled',
      url: new URL(page, window.location.href).href,
      organization: organization.value ? `${organization.value.name} (${props.organizationId})` : props.organizationId,
      application: application.value ? `${application.value.name} (${review.applicationId})` : review.applicationId,
      repository: projects.value.map(project => project.repoFullName).filter(name => name).join(', ') || null,
      turns: turns.value.length
    }))
    toast.add({ severity: 'success', summary: `Fix brief of turn ${turn.number} copied`, life: 2500 })
  } catch (err) {
    showErrorToast(toast, 'Failed to copy the fix brief', err)
  }
}

// the names are read beside the conversation, which shows with its ids until they arrive or when one is gone
async function readNames() {
  const organizations = Kinotic.systemOrganizations
  const [foundOrganization, applications, foundProjects, members] = await Promise.allSettled([
    organizations.findOrganizationById(props.organizationId),
    organizations.findApplications(props.organizationId, NAMED),
    organizations.findProjects(props.organizationId, NAMED),
    organizations.findMembers(props.organizationId, NAMED)
  ])
  const review = opened.value?.review
  organization.value = foundOrganization.status === 'fulfilled' ? foundOrganization.value : null
  application.value = applications.status === 'fulfilled'
      ? applications.value.content?.find(candidate => candidate.id === review?.applicationId) ?? null : null
  projects.value = foundProjects.status === 'fulfilled'
      ? foundProjects.value.content?.filter(project => project.applicationId === review?.applicationId) ?? [] : []
  owner.value = members.status === 'fulfilled' ? members.value.content?.find(member => member.id === review?.ownerId) ?? null : null
}

async function load() {
  opened.value = null
  failure.value = null
  transcripts.value = new Map()
  reading.value = new Set()
  try {
    const conversation = await Kinotic.useReviews.readConversation(props.organizationId, props.conversationId)
    opened.value = conversation
    // a conversation of one turn has nothing to choose between
    open.value = new Set(turns.value.length === 1 ? [1] : [])
    readNames()
    // the link names a recorded turn by its place in the review, which an exchange with no record before it shifts
    const asked = turns.value.find(turn => turn.position === Number(route.query.turn) - 1)
    if (asked) {
      show(asked.number)
    }
  } catch (err) {
    failure.value = err instanceof Error ? err.message : String(err)
  }
}

// an opened turn's transcript is read once, when the turn is first opened
watch(open, turnsOpen => {
  for (const number of turnsOpen) {
    const position = turns.value[number - 1]?.position
    if (position != null && !transcripts.value.has(position) && !reading.value.has(position)) {
      readTranscript(position)
    }
  }
}, { deep: true })

watch(() => [props.organizationId, props.conversationId], load, { immediate: true })
</script>
