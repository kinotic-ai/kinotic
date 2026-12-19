<template>
  <div class="flex items-start gap-3">
    <span :class="[markClass, 'mt-0.5']" role="img" aria-label="Kin" />
    <p class="text-[15px] leading-[22px] text-surface-700 dark:text-surface-200">Welcome to Kinotic. Which AI do you build with?</p>
  </div>
  <div class="flex justify-end">
    <button type="button" :class="ANSWER_CLASS" v-tooltip.left="'Choose another AI'" :disabled="working" @click="emit('back')">
      I don't have anything
    </button>
  </div>

  <template v-if="role === null">
    <div class="onboarding-rise flex items-start gap-3">
      <span :class="[markClass, 'mt-2']" role="img" aria-label="Kin" />
      <div class="min-w-0">
        <h1 class="text-[26px] font-semibold leading-[34px] tracking-[-0.3px]">No problem, you can build right here. What best describes your role?</h1>
        <p class="mt-1.5 text-[15px] leading-[22px] text-muted-color">I will pitch my questions and explanations to match.</p>
      </div>
    </div>
    <div class="grid grid-cols-2 gap-3 sm:ml-8 sm:grid-cols-4">
      <button v-for="(option, index) in ROLES" :key="option" type="button"
              class="onboarding-rise rounded-xl border border-surface-200 bg-surface-0 px-4 py-3 text-left text-[15px] font-semibold leading-5 transition-colors hover:border-surface-950 dark:border-surface-700 dark:bg-surface-900 dark:hover:border-surface-0"
              :style="{ animationDelay: `${0.45 + index * 0.05}s` }"
              @click="role = option">
        {{ option }}
      </button>
    </div>
  </template>

  <template v-else>
    <div class="flex items-start gap-3">
      <span :class="[markClass, 'mt-0.5']" role="img" aria-label="Kin" />
      <p class="text-[15px] leading-[22px] text-surface-700 dark:text-surface-200">No problem, you can build right here. What best describes your role?</p>
    </div>
    <div class="flex justify-end">
      <button type="button" :class="ANSWER_CLASS" v-tooltip.left="'Choose another role'" :disabled="working" @click="role = null">{{ role }}</button>
    </div>

    <template v-if="!working">
      <div class="onboarding-rise flex items-start gap-3">
        <span :class="[markClass, 'mt-2']" role="img" aria-label="Kin" />
        <div class="min-w-0">
          <h1 class="text-[26px] font-semibold leading-[34px] tracking-[-0.3px]">What would you like to build?</h1>
          <p class="mt-1.5 text-[15px] leading-[22px] text-muted-color">Describe it the way you would to a colleague. I build it, deploy it and show it to you.</p>
        </div>
      </div>
      <div class="onboarding-rise flex flex-col gap-3 sm:ml-8" style="animation-delay: 0.3s">
        <form class="flex items-end gap-2 rounded-xl border border-surface-200 bg-surface-0 p-3 focus-within:border-surface-500 dark:border-surface-700 dark:bg-surface-900"
              @submit.prevent="build">
          <textarea ref="input" v-model="description" rows="1" placeholder="An app that..." aria-label="What would you like to build?"
                    class="max-h-40 min-h-6 flex-1 resize-none border-0 bg-transparent text-[15px] leading-6 outline-none [field-sizing:content] placeholder:text-surface-400"
                    @keydown.enter.exact.prevent="build" />
          <button v-if="dictation" type="button" :aria-pressed="dictating" aria-label="Dictate" v-tooltip.top="dictating ? 'Stop dictating' : 'Dictate'"
                  :class="['flex h-8 w-8 items-center justify-center rounded-lg transition-colors',
                           dictating ? 'bg-red-50 text-red-600 dark:bg-red-500/10' : 'text-surface-500 hover:bg-surface-100 dark:hover:bg-surface-800']"
                  @click="toggleDictation">
            <Mic :size="16" :stroke-width="1.75" aria-hidden="true" />
          </button>
          <button type="submit" aria-label="Send" :disabled="description.trim().length === 0"
                  class="flex h-8 w-8 items-center justify-center rounded-lg bg-surface-950 text-surface-0 transition-opacity disabled:opacity-30 dark:bg-surface-0 dark:text-surface-950">
            <ArrowRight :size="16" :stroke-width="2" aria-hidden="true" />
          </button>
        </form>
        <div class="flex flex-wrap gap-2">
          <button v-for="suggestion in suggestions" :key="suggestion" type="button"
                  class="rounded-full border border-surface-200 px-3 py-1.5 text-[13px] text-surface-700 transition-colors hover:border-surface-950 dark:border-surface-700 dark:text-surface-200 dark:hover:border-surface-0"
                  @click="description = suggestion; input?.focus()">
            {{ suggestion }}
          </button>
        </div>
        <p v-if="error" class="text-sm text-red-600">{{ error }}</p>
      </div>
    </template>

    <template v-else>
      <div class="flex justify-end">
        <p :class="[ANSWER_CLASS, 'max-w-[85%] whitespace-pre-wrap text-left']">{{ description.trim() }}</p>
      </div>
      <div class="onboarding-rise flex items-start gap-3" role="status">
        <span :class="[markClass, 'mt-0.5 animate-pulse']" role="img" aria-label="Kin" />
        <div class="min-w-0">
          <p class="text-[15px] font-medium leading-[22px]">Setting up your application</p>
          <ul class="mt-2 flex flex-col gap-1.5 text-sm text-muted-color">
            <li v-for="line in progress" :key="line" class="flex items-center gap-2">
              <Check :size="14" :stroke-width="2.5" class="text-green-600 dark:text-green-400" aria-hidden="true" />{{ line }}
            </li>
          </ul>
        </div>
      </div>
    </template>
  </template>
</template>

<script setup lang="ts">
import { computed, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Check, Mic } from '@lucide/vue'
import { Kinotic } from '@kinotic-ai/core'
import { type Application, Project, ProjectType, TenantManagement } from '@kinotic-ai/management-api'
import { createDebug } from '@kinotic-ai/frontend-common'
import { USER_STATE } from '@/states/IUserState'

/**
 * The part of the onboarding for a person who has no AI to build with: Kin asks their role and what they want to
 * build, creates the application and its project, and hands what they described to the builder, where Kin builds it.
 */

defineProps<{
  /** The classes of Kin's mark, as the onboarding page draws it. */
  markClass: string
}>()

const emit = defineEmits<{
  /** The person wants to choose another AI. */
  back: []
  /** Which of this part's two questions is shown, 1 or 2. */
  question: [number]
}>()

const debug = createDebug('onboarding')

const ANSWER_CLASS = 'rounded-[22px] bg-[#DBFBEF] px-4 py-2.5 text-[15px] leading-[22px] text-[#0B3D2C] transition-opacity hover:opacity-80'
const ROLES = ['Founder', 'Product', 'Designer', 'Engineer', 'Consultant', 'Marketing or sales', 'Operations', 'Something else']
const SUGGESTIONS = ['Work orders for our field technicians', 'A customer portal for order tracking',
                     'Inventory with low-stock alerts', 'Internal approvals for purchase requests']
// What a role is more likely to start with than the general suggestions
const ROLE_SUGGESTIONS: Record<string, string[]> = {
  'Founder': ['A waitlist with invite codes for our launch', 'A customer portal for order tracking',
              'A simple CRM for our first customers', 'Internal approvals for purchase requests'],
  'Marketing or sales': ['A lead tracker with follow-up reminders', 'A customer portal for order tracking',
                         'An event sign-up page with a guest list', 'A simple CRM for our first customers'],
  'Engineer': ['An incident log with on-call handoffs', 'Inventory with low-stock alerts',
               'A feature request board with voting', 'Work orders for our field technicians']
}
// The most characters of what the person described that name the application
const MAX_NAME_LENGTH = 40
const MAX_NAME_WORDS = 4
const CONNECTING_WORDS = new Set(['a', 'an', 'and', 'for', 'in', 'of', 'on', 'our', 'the', 'to', 'with'])

// The browser's speech recognition, where it has one
interface Dictation {
  lang: string
  continuous: boolean
  onresult: ((event: { resultIndex: number, results: ArrayLike<ArrayLike<{ transcript: string }> & { isFinal: boolean }> }) => void) | null
  onend: (() => void) | null
  start(): void
  stop(): void
}

const router = useRouter()
const role = ref<string | null>(null)
const description = ref('')
const working = ref(false)
const progress = ref<string[]>([])
const error = ref<string | null>(null)
const input = ref<HTMLTextAreaElement | null>(null)
const dictating = ref(false)

const suggestions = computed(() => ROLE_SUGGESTIONS[role.value ?? ''] ?? SUGGESTIONS)

watch(role, chosen => emit('question', chosen === null ? 1 : 2), { immediate: true })

function createDictation(): Dictation | null {
  const scope = window as unknown as Record<string, (new () => Dictation) | undefined>
  const Recognition = scope['SpeechRecognition'] ?? scope['webkitSpeechRecognition']
  return Recognition ? new Recognition() : null
}

const dictation = createDictation()
if (dictation) {
  dictation.lang = navigator.language
  dictation.continuous = true
  dictation.onresult = event => {
    for (let i = event.resultIndex; i < event.results.length; i++) {
      const result = event.results[i]!
      if (result.isFinal) {
        description.value = `${description.value} ${result[0]!.transcript.trim()}`.trim()
      }
    }
  }
  dictation.onend = () => { dictating.value = false }
}

function toggleDictation(): void {
  if (dictating.value) {
    dictation?.stop()
  } else {
    dictating.value = true
    dictation?.start()
  }
}

onUnmounted(() => dictation?.stop())

/** The application's name: the first words of what the person described. */
function applicationName(text: string): string {
  const words = text.replace(/[^\p{L}\p{N}\s-]/gu, ' ').split(/\s+/).filter(word => word.length > 0)
  const kept = words.slice(0, MAX_NAME_WORDS)
  // a name cut after a connecting word reads as half a sentence
  while (kept.length > 1 && CONNECTING_WORDS.has(kept[kept.length - 1]!.toLowerCase())) {
    kept.pop()
  }
  const name = kept.join(' ').slice(0, MAX_NAME_LENGTH).trim()
  return name.length > 0 ? name : 'My application'
}

// Creates the application and its project, then opens the builder with what the person described as its first message
async function build(): Promise<void> {
  const asked = description.value.trim()
  if (asked.length === 0 || working.value) return
  dictation?.stop()
  error.value = null
  progress.value = []
  working.value = true
  try {
    const name = applicationName(asked)
    const applicationData: Application = {
      id: '',
      name,
      organizationId: USER_STATE.getOrganizationId(),
      description: asked,
      tenantManagement: TenantManagement.TENANT_ADMINISTRATORS,
      primaryUiId: null,
      primaryUiUrl: null,
      useEnabled: false,
      deleting: false,
      created: null,
      updated: null
    }
    const application = await Kinotic.applications.createSync(applicationData)
    progress.value.push(`Created the application ${application.name}`)

    const project = new Project(null, application.id, name, asked)
    project.organizationId = USER_STATE.getOrganizationId()
    project.sourceOfTruth = ProjectType.TYPESCRIPT
    project.repoPrivate = true
    await Kinotic.projects.createSync(project)
    progress.value.push('Created its project and repository')

    // what Kin is told of the person in every conversation from here on
    await Kinotic.organizationUse.savePreference(`My role is ${role.value}. Pitch your questions and explanations to match.`)
        .catch(err => debug('Failed to save the role as a preference: %O', err))

    await router.push({
      path: `/application/${encodeURIComponent(application.id)}/build`,
      state: { message: asked }
    })
  } catch (err) {
    debug('Failed to set up the application: %O', err)
    error.value = err instanceof Error ? err.message : String(err)
    working.value = false
  }
}
</script>
