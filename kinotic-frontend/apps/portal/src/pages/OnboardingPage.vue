<template>
  <div class="relative flex h-dvh flex-col overflow-hidden bg-surface-0 text-surface-950 dark:bg-surface-900 dark:text-surface-0">
    <header class="flex h-16 shrink-0 items-center justify-between gap-3 border-b border-surface-200 px-4 md:pl-[18px] md:pr-6 dark:border-surface-800">
      <div class="flex min-w-0 items-center gap-3">
        <RouterLink to="/applications" class="flex h-9 w-9 shrink-0 items-center justify-center rounded-[10px] bg-surface-950 dark:ring-1 dark:ring-surface-700">
          <img src="@/assets/header-logo.svg" class="h-[18px] w-5" alt="Kinotic" />
        </RouterLink>
        <span class="text-xl font-semibold tracking-[-0.2px] max-sm:hidden">Onboarding</span>
      </div>
      <div class="flex items-center gap-3">
        <button v-if="!answered && !reducedMotion" type="button" :class="HEADER_BUTTON_CLASS" @click="introPlaying = true">Replay intro</button>
        <RouterLink to="/applications" :class="HEADER_BUTTON_CLASS">Skip to dashboard</RouterLink>
      </div>
    </header>

    <main ref="scroller" class="min-h-0 flex-1 overflow-y-auto">
      <div class="mx-auto flex w-full max-w-[760px] flex-col gap-4 px-4 pb-6 pt-8 sm:px-6 sm:pt-12">
        <div role="log" aria-label="Conversation with Kin" class="flex flex-col gap-4">
          <template v-for="message in messages" :key="message.id">
            <div v-if="message.from === 'kin'" class="onboarding-rise flex items-start gap-3">
              <span :class="[KIN_MARK_CLASS, 'mt-3']" role="img" aria-label="Kin" />
              <p class="min-w-0 max-w-[85%] whitespace-pre-wrap break-words rounded-[22px] rounded-tl-md bg-surface-100 px-4 py-2.5 text-base leading-6 dark:bg-surface-800">{{ message.text }}</p>
            </div>
            <div v-else class="onboarding-rise flex justify-end">
              <button v-if="message.answers && !working" type="button" :class="[ANSWER_CLASS, 'transition-opacity hover:opacity-80']"
                      v-tooltip.left="'Change this answer'" @click="reopen(message)">
                {{ message.text }}
              </button>
              <p v-else :class="ANSWER_CLASS">{{ message.text }}</p>
            </div>
          </template>
          <div v-if="typing" class="flex items-center gap-3" role="status" aria-label="Kin is typing">
            <span :class="KIN_MARK_CLASS" aria-hidden="true" />
            <span class="flex gap-1 rounded-[22px] rounded-tl-md bg-surface-100 px-4 py-4 dark:bg-surface-800" aria-hidden="true">
              <span v-for="dot in 3" :key="dot" class="h-1.5 w-1.5 animate-bounce rounded-full bg-surface-400" :style="{ animationDelay: `${dot * 0.15}s` }" />
            </span>
          </div>
          <div v-else-if="choices.length > 0 && !working"
               class="onboarding-rise ml-8 max-w-[560px] rounded-2xl border border-surface-200 bg-surface-0 p-2 shadow-sm dark:border-surface-700 dark:bg-surface-900">
            <button v-for="(choice, index) in choices" :key="choice.label" type="button"
                    class="group flex min-h-12 w-full items-center gap-3 rounded-xl px-2 py-1.5 text-left text-base leading-6 transition-colors hover:bg-surface-100 active:bg-surface-200 dark:hover:bg-surface-800 dark:active:bg-surface-700"
                    @click="choice.choose()">
              <span class="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-surface-100 text-sm text-surface-600 transition-colors group-hover:bg-surface-200 dark:bg-surface-800 dark:text-surface-300 dark:group-hover:bg-surface-700" aria-hidden="true">{{ choiceLetter(index) }}</span>
              {{ choice.label }}
              <span v-if="choice.recommended" class="rounded-full bg-blue-50 px-2.5 py-0.5 text-xs font-medium text-blue-800 dark:bg-blue-500/20 dark:text-blue-200">Recommended</span>
            </button>
            <p class="px-2 pb-1.5 pt-2 text-sm text-muted-color">
              Or just <button type="button" class="underline underline-offset-4 hover:text-surface-950 dark:hover:text-surface-0" @click="input?.focus()">reply in chat</button>.
            </p>
          </div>
        </div>

        <!-- Kept while Kin replies, so a push that arrives meanwhile is still noticed -->
        <OnboardingAssistantSetup v-if="question === 'setup' && assistant" v-show="!typing" :key="assistant.id" :assistant="assistant" />
        <template v-if="!typing">
          <ul v-if="working" class="ml-8 flex flex-col gap-1.5 text-sm text-muted-color" role="status">
            <li v-for="line in progress" :key="line" class="flex items-center gap-2">
              <Check :size="14" :stroke-width="2.5" class="text-green-600 dark:text-green-400" aria-hidden="true" />{{ line }}
            </li>
            <li class="flex items-center gap-2">
              <LoaderCircle :size="14" :stroke-width="2" class="animate-spin" aria-hidden="true" />Setting up your app
            </li>
          </ul>
          <button v-else-if="question === 'setup' && kinOffered" type="button" :class="[HEADER_BUTTON_CLASS, 'ml-8 self-start']"
                  @click="buildHere('Build here instead')">
            Build here instead
          </button>
          <p v-if="error" class="ml-8 text-sm text-red-600">{{ error }}</p>
        </template>
      </div>
    </main>

    <div v-if="kinOffered || question !== 'setup'" class="shrink-0 border-t border-surface-200 px-4 pb-[max(0.75rem,env(safe-area-inset-bottom))] pt-3 sm:px-6 dark:border-surface-800">
      <OnboardingInput ref="input" class="mx-auto w-full max-w-[712px]" :placeholder="placeholder"
                       :disabled="typing || working" @send="readTyped" />
    </div>

    <OnboardingIntro v-if="introPlaying" :key="introRun" @done="endIntro" />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Check, LoaderCircle } from '@lucide/vue'
import { Kinotic } from '@kinotic-ai/core'
import { UseEventType } from '@kinotic-ai/app-api'
import { type Application, Project, ProjectType, TenantManagement } from '@kinotic-ai/management-api'
import { createDebug } from '@kinotic-ai/frontend-common'
import OnboardingAssistantSetup from '@/components/OnboardingAssistantSetup.vue'
import OnboardingInput from '@/components/OnboardingInput.vue'
import OnboardingIntro from '@/components/OnboardingIntro.vue'
import { PROFILE_STATE } from '@/states/IProfileState'
import { USER_STATE } from '@/states/IUserState'
import { applicationName, asksKin, describesApplication, KIN, readAssistant, readConnect } from '@/util/onboardingAnswers'
import { type Assistant, ASSISTANTS } from '@/util/onboardingAssistants'

/**
 * The organization's onboarding, a full-screen chat with Kin. After a first-visit intro Kin asks which AI the person
 * already uses. One who names an AI chooses between connecting it, which shows the message that does so, and building
 * here. On a phone, where no AI can be connected, Kin starts at building here. There Kin asks what to build, which is
 * typed or dictated, creates the application and opens its builder. Every other question is answered by tapping an
 * answer or by typing one, and what is typed that answers no question goes to Kin itself, which replies in the chat.
 * Without Kin, naming an AI leads straight to connecting it.
 */

const debug = createDebug('onboarding')

type Question = 'assistant' | 'connect' | 'build' | 'setup'

interface Message {
  id: number
  from: 'kin' | 'person'
  text: string
  /** The question this message answered, which the person can go back to. */
  answers?: Question
}

interface Choice {
  label: string
  recommended?: boolean
  choose: () => void
}

// Set in this browser once the intro has played, so it plays on the first visit alone
const INTRO_SEEN_KEY = 'kinotic.onboarding.introSeen'
// The query parameter that names the chosen AI, so a reload or the return from linking GitHub resumes there
const ASSISTANT_PARAM = 'ai'
// How long Kin types before a message that is already known
const TYPING_MS = 700
// The space left above a message scrolled to the top
const SCROLL_MARGIN = 16

const HEADER_BUTTON_CLASS = 'inline-flex min-h-9 items-center rounded-lg border border-surface-200 bg-surface-0 px-3 text-[13px] font-medium text-surface-700 transition-colors hover:border-surface-400 dark:border-surface-700 dark:bg-surface-900 dark:text-surface-200'
const ANSWER_CLASS = 'max-w-[85%] whitespace-pre-wrap break-words rounded-[22px] rounded-br-md bg-[#DBFBEF] px-4 py-2.5 text-left text-base leading-6 text-[#0B3D2C]'
// Kin's mark: the Kinotic mark filled with the gradient the chat draws it in
const KIN_MARK_CLASS = 'kin-mark block h-[18px] w-5 shrink-0'

const ASSISTANT_QUESTION = 'Do you use one of these?'
const BUILD_QUESTION = 'What do you want to build?'

const route = useRoute()
const router = useRouter()
const onPhone = /iPhone|iPod|Android.*Mobile/i.test(navigator.userAgent)
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const introPlaying = ref(!reducedMotion && localStorage.getItem(INTRO_SEEN_KEY) === null)
// Counts the intro's runs, so a replay asked for while it plays starts it again
const introRun = ref(0)
const scroller = ref<HTMLElement | null>(null)
const input = ref<InstanceType<typeof OnboardingInput> | null>(null)
const messages = ref<Message[]>([])
// True until Kin has said its first message, and whenever it is about to say another
const typing = ref(true)
const question = ref<Question>('assistant')
// The AI the person uses, null until they name one
const assistant = ref<Assistant | null>(null)
// Whether the install offers Kin, so a person with no AI of their own can build with it
const kinOffered = ref(false)
const working = ref(false)
const progress = ref<string[]>([])
const error = ref<string | null>(null)

const answered = computed(() => messages.value.some(message => message.from === 'person'))

/** The answers the person can tap for the question Kin is asking. */
const choices = computed<Choice[]>(() => {
  const ret: Choice[] = []
  if (question.value === 'assistant') {
    ret.push(...ASSISTANTS.map(option => ({ label: option.name, choose: () => chooseAssistant(option, option.name) })))
    if (kinOffered.value) {
      ret.push({ label: 'No, I\'ll use Kin', choose: () => useNoAssistant('No, I\'ll use Kin') })
    }
  } else if (question.value === 'connect') {
    const connectLabel = `Connect ${assistant.value?.name}`
    ret.push({ label: connectLabel, recommended: true, choose: () => connect(connectLabel) },
             { label: 'Build here', choose: () => buildHere('Build here') })
  }
  return ret
})

function choiceLetter(index: number): string {
  return String.fromCharCode('A'.charCodeAt(0) + index)
}

const placeholder = computed(() => {
  let ret = 'Or type your answer'
  if (question.value === 'build') {
    ret = 'An app that...'
  } else if (question.value === 'setup') {
    ret = 'Ask Kin anything'
  }
  return ret
})

watch(question, asked => {
  let resumeAt: string | null = null
  if (asked === 'setup') {
    resumeAt = assistant.value?.id ?? null
  } else if (asked === 'build') {
    resumeAt = KIN
    // the question has no answers to tap, so the cursor waits where one is typed
    if (!onPhone) {
      input.value?.focus()
    }
  }
  void router.replace({ query: resumeAt === null ? {} : { [ASSISTANT_PARAM]: resumeAt } })
})

watch([messages, typing, progress], async () => {
  await nextTick()
  const container = scroller.value
  if (!container) return
  // the setup is taller than the screen, so it is read from Kin's message down
  const lastMessage = container.querySelector('[role=log]')?.lastElementChild
  const top = question.value === 'setup' && !typing.value && lastMessage
      ? container.scrollTop + lastMessage.getBoundingClientRect().top - container.getBoundingClientRect().top - SCROLL_MARGIN
      : container.scrollHeight
  container.scrollTo({ top, behavior: reducedMotion ? 'auto' : 'smooth' })
}, { deep: true })

function endIntro(): void {
  introPlaying.value = false
  introRun.value++
  localStorage.setItem(INTRO_SEEN_KEY, 'true')
}

let nextMessageId = 0
// False once the page is left, so a reply still on its way is dropped
let mounted = true

function add(from: Message['from'], text: string, answers?: Question): Message {
  messages.value.push({ id: nextMessageId++, from, text, answers })
  return messages.value[messages.value.length - 1]!
}

/** Has Kin type for a moment and then say each of the texts. */
async function say(...texts: string[]): Promise<void> {
  for (const text of texts) {
    typing.value = true
    await new Promise(resolve => setTimeout(resolve, reducedMotion ? 0 : TYPING_MS))
    if (!mounted) return
    add('kin', text)
  }
  typing.value = false
}

function chooseAssistant(chosen: Assistant, text: string): void {
  add('person', text, 'assistant')
  assistant.value = chosen
  if (kinOffered.value) {
    question.value = 'connect'
    void say(`Great! ${connectQuestion()}`)
  } else {
    question.value = 'setup'
    void say(setupMessage())
  }
}

function useNoAssistant(text: string): void {
  add('person', text, 'assistant')
  question.value = 'build'
  void say(`Great! ${BUILD_QUESTION}`)
}

function connect(text: string): void {
  add('person', text, 'connect')
  question.value = 'setup'
  void say(setupMessage())
}

function buildHere(text: string): void {
  // the setup is no question to go back to: the answer that led to it is
  add('person', text, question.value === 'setup' ? undefined : 'connect')
  question.value = 'build'
  void say(`OK. To connect ${assistant.value?.name} later, open Onboarding in the menu.`, BUILD_QUESTION)
}

function connectQuestion(): string {
  return `Connect ${assistant.value?.name} now, or build here?`
}

function setupMessage(): string {
  return `Paste this into ${assistant.value?.agent} on your computer.`
}

/** Goes back to the question the message answered, dropping it and everything said after it. */
function reopen(message: Message): void {
  if (typing.value || !message.answers) return
  messages.value = messages.value.slice(0, messages.value.indexOf(message))
  question.value = message.answers
  error.value = null
  if (question.value === 'assistant') {
    assistant.value = null
  }
}

/** Takes what the person typed as the answer to Kin's question where it is one, and otherwise asks Kin. */
function readTyped(text: string): void {
  const lettered = choices.value.find((_, index) => choiceLetter(index) === text.trim().toUpperCase())
  const answering = !asksKin(text)
  const chosen = answering && question.value === 'assistant' ? readAssistant(text) : null
  const chosenAssistant = ASSISTANTS.find(option => option.id === chosen)
  const connects = answering && question.value === 'connect' ? readConnect(text) : null
  if (lettered) {
    lettered.choose()
  } else if (chosenAssistant) {
    chooseAssistant(chosenAssistant, text)
  } else if (chosen === KIN && kinOffered.value) {
    useNoAssistant(text)
  } else if (connects === true) {
    connect(text)
  } else if (connects === false) {
    buildHere(text)
  } else if (answering && question.value === 'build' && describesApplication(text)) {
    void build(text)
  } else {
    void askKin(text)
  }
}

// The conversation Kin answers in, started by the first thing it is asked
let conversationId: string | null = null

/** What Kin is asking, as it is told with what the person typed instead of an answer. */
function openQuestion(): string {
  const questions: Record<Question, string> = {
    assistant: `${ASSISTANT_QUESTION} ${ASSISTANTS.map(option => option.name).join(', ')}, or none of them`,
    connect: connectQuestion(),
    build: BUILD_QUESTION,
    setup: `Paste the setup message into ${assistant.value?.agent}, or build here instead`
  }
  return questions[question.value]
}

/** The answers Kin may recognize in what the person typed, by the word Kin replies with, each with what it means. */
function recognizedAnswers(text: string): Record<string, { meaning: string, choose: () => void }> {
  const here = { meaning: 'I want to build here with you', choose: () => buildHere(text) }
  let ret: Record<string, { meaning: string, choose: () => void }>
  if (question.value === 'assistant') {
    ret = { KIN: { meaning: 'I want to build with you, or use none of these', choose: () => useNoAssistant(text) } }
    for (const option of ASSISTANTS) {
      ret[option.id.toUpperCase()] = { meaning: `I use ${option.name}`, choose: () => chooseAssistant(option, text) }
    }
  } else if (question.value === 'connect') {
    ret = { CONNECT: { meaning: `I want to connect ${assistant.value?.name}`, choose: () => connect(text) }, HERE: here }
  } else if (question.value === 'build') {
    ret = { BUILD: { meaning: 'I described or asked for an app to build', choose: () => void build(text) } }
  } else {
    ret = { HERE: here }
  }
  return ret
}

/** Has Kin take what the person typed as an answer where it means one, and otherwise reply and leave the question open. */
async function askKin(text: string): Promise<void> {
  const answers = recognizedAnswers(text)
  const words = Object.entries(answers).map(([word, answer]) => `[${word}] if I mean "${answer.meaning}"`).join(', ')
  const asked = openQuestion()
  const message = add('person', text)
  typing.value = true
  let reply = ''
  if (kinOffered.value) {
    try {
      conversationId ??= (await Kinotic.organizationUse.createConversation()).id
      reply = await readReply(conversationId!, `I just signed up and am on the onboarding page, where you asked me: "${asked}" `
          + `I wrote: "${text}"\nIf that answers you, reply with one of these words in its brackets and nothing else: ${words}. `
          + 'Otherwise reply in at most two short sentences of plain text, in the simplest words, then ask me again. '
          + 'Do not create or change anything yet.')
    } catch (err) {
      debug('Kin could not reply: %O', err)
    }
  }
  if (!mounted) return
  const recognized = answers[/^\s*\[(\w+)\]/.exec(reply)?.[1]?.toUpperCase() ?? '']
  if (recognized) {
    // the answer adds the message again, as one the person can go back to
    messages.value = messages.value.filter(other => other.id !== message.id)
    recognized.choose()
  } else {
    add('kin', reply.trim() || `I didn't get that. ${asked}`)
    typing.value = false
  }
}

function readReply(conversation: string, message: string): Promise<string> {
  return new Promise((resolve, reject) => {
    let reply = ''
    Kinotic.organizationUse.chat(conversation, message).subscribe({
      next: event => {
        if (event.type === UseEventType.TEXT) {
          reply += event.text ?? ''
        } else if (event.type === UseEventType.ERROR) {
          reject(new Error(event.text ?? 'The reply failed'))
        }
      },
      error: reject,
      complete: () => resolve(reply)
    })
  })
}

// The application created for what the person described, which a retry reuses when only its project failed
let application: Application | null = null

/** Creates the application and its project, then opens the builder with what the person described as its first message. */
async function build(asked: string): Promise<void> {
  add('person', asked, 'build')
  error.value = null
  progress.value = []
  await say('On it!')
  if (!mounted) return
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
    if (application?.name !== name) {
      application = await Kinotic.applications.createSync(applicationData)
    }
    progress.value.push(`Created ${application.name}`)

    const project = new Project(null, application.id, name, asked)
    project.organizationId = USER_STATE.getOrganizationId()
    project.sourceOfTruth = ProjectType.TYPESCRIPT
    project.repoPrivate = true
    await Kinotic.projects.createSync(project)
    progress.value.push('Made a place for its code')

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

onMounted(async () => {
  // Kin greets the person by name and asks what the install can offer, so both are read before it says anything
  const [offered] = await Promise.all([
    Kinotic.organizationUse.isOffered().catch(err => {
      debug('Failed to read whether Kin is offered: %O', err)
      return false
    }),
    PROFILE_STATE.load().catch(err => debug('Failed to load the profile: %O', err))
  ])
  if (!mounted) return
  kinOffered.value = offered
  const resumed = route.query[ASSISTANT_PARAM]
  const resumedAssistant = ASSISTANTS.find(option => option.id === resumed)
  const firstName = PROFILE_STATE.profile?.displayName?.trim().split(/\s+/)[0]
  const greeting = firstName ? `Hi ${firstName}, I'm Kin.` : 'Hi, I\'m Kin.'
  if (resumedAssistant) {
    assistant.value = resumedAssistant
    question.value = 'setup'
    await say(`Welcome back. ${setupMessage()}`)
  } else if (resumed === KIN && offered) {
    question.value = 'build'
    await say(`Welcome back. ${BUILD_QUESTION}`)
  } else if (offered && onPhone) {
    question.value = 'build'
    await say(greeting, BUILD_QUESTION)
  } else {
    await say(greeting, `${offered ? 'You can either build with me or your own AI.' : 'You can build with your own AI.'} ${ASSISTANT_QUESTION}`)
  }
})

onUnmounted(() => { mounted = false })
</script>

<style>
.kin-mark {
  background: linear-gradient(135deg, #28FEB4, #3B82F6 55%, #EC1F52);
  mask: url('@/assets/header-logo.svg') center / contain no-repeat;
}

@media (prefers-reduced-motion: no-preference) {
  .onboarding-rise {
    animation: onboarding-rise 0.5s cubic-bezier(0.2, 0.7, 0.2, 1) both;
  }
}

@keyframes onboarding-rise {
  from { opacity: 0; transform: translateY(14px); }
  to { opacity: 1; transform: none; }
}
</style>
