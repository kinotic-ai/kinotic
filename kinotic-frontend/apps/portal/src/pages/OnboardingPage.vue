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
        <button v-if="question === 'programmer' && !reducedMotion" type="button" :class="HEADER_BUTTON_CLASS" @click="introPlaying = true">Replay intro</button>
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
        </div>

        <!-- Kept while Kin replies, so a push that arrives meanwhile is still noticed -->
        <OnboardingAssistantSetup v-if="assistant" v-show="!typing" :key="assistant.id" :assistant="assistant" />
        <template v-if="!typing">
          <ul v-if="working" class="ml-8 flex flex-col gap-1.5 text-sm text-muted-color" role="status">
            <li v-for="line in progress" :key="line" class="flex items-center gap-2">
              <Check :size="14" :stroke-width="2.5" class="text-green-600 dark:text-green-400" aria-hidden="true" />{{ line }}
            </li>
            <li class="flex items-center gap-2">
              <LoaderCircle :size="14" :stroke-width="2" class="animate-spin" aria-hidden="true" />Setting up your application
            </li>
          </ul>
          <div v-else-if="choices.length > 0" class="ml-8 flex flex-wrap gap-2">
            <button v-for="(choice, index) in choices" :key="choice.label" type="button"
                    class="onboarding-rise min-h-11 rounded-[22px] border border-surface-300 bg-surface-0 px-4 py-2 text-left text-[15px] font-medium leading-5 transition-colors hover:border-surface-950 dark:border-surface-600 dark:bg-surface-900 dark:hover:border-surface-0"
                    :style="{ animationDelay: `${index * 0.06}s` }"
                    @click="choice.choose()">
              {{ choice.label }}
            </button>
          </div>
          <p v-if="error" class="ml-8 text-sm text-red-600">{{ error }}</p>
        </template>
      </div>
    </main>

    <div v-if="kinOffered || question !== 'setup'" class="shrink-0 border-t border-surface-200 px-4 pb-[max(0.75rem,env(safe-area-inset-bottom))] pt-3 sm:px-6 dark:border-surface-800">
      <OnboardingInput class="mx-auto w-full max-w-[712px]" :placeholder="placeholder"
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
import { applicationName, asksKin, KIN, readAssistant, readProgrammer } from '@/util/onboardingAnswers'
import { ASSISTANTS, type AssistantId } from '@/util/onboardingAssistants'

/**
 * The organization's onboarding, a full-screen chat with Kin. After a first-visit intro Kin asks whether the person
 * is a programmer. A programmer is asked which AI they build with and gets the message that connects it; anyone else,
 * and a programmer who skips that, is asked what to build, and Kin creates the application and opens its builder.
 * Every question is answered by tapping an answer or by typing one, and what is typed that answers no question goes
 * to Kin itself, which replies in the chat. Without Kin the chat starts at which AI the person builds with.
 */

const debug = createDebug('onboarding')

type Question = 'programmer' | 'assistant' | 'build' | 'setup'

interface Message {
  id: number
  from: 'kin' | 'person'
  text: string
  /** The question this message answered, which the person can go back to. */
  answers?: Question
}

interface Choice {
  label: string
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

const PROGRAMMER_QUESTION = 'Are you a programmer?'
const ASSISTANT_QUESTION = 'Do you use any of these AI tools to write code?'
const BUILD_QUESTION = 'What would you like to build?'
const IDEAS = ['A booking page for my business', 'A customer portal for order tracking',
               'Inventory with low-stock alerts', 'A simple CRM for our first customers']
const PROGRAMMER_IDEAS = ['A feature request board with voting', 'An incident log with on-call handoffs',
                          'A customer portal for order tracking', 'Inventory with low-stock alerts']

const route = useRoute()
const router = useRouter()
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const introPlaying = ref(!reducedMotion && localStorage.getItem(INTRO_SEEN_KEY) === null)
// Counts the intro's runs, so a replay asked for while it plays starts it again
const introRun = ref(0)
const scroller = ref<HTMLElement | null>(null)
const messages = ref<Message[]>([])
// True until Kin has said its first message, and whenever it is about to say another
const typing = ref(true)
const question = ref<Question>('programmer')
// Whether the person is a programmer, null until they say
const programmer = ref<boolean | null>(null)
// The AI the person chose, null until they answer
const assistantId = ref<AssistantId | typeof KIN | null>(null)
// Whether the install offers Kin, so a person with no AI of their own can build with it
const kinOffered = ref(false)
const working = ref(false)
const progress = ref<string[]>([])
const error = ref<string | null>(null)

const assistant = computed(() => ASSISTANTS.find(option => option.id === assistantId.value) ?? null)

/** The answers the person can tap for the question Kin is asking. */
const choices = computed<Choice[]>(() => {
  const ret: Choice[] = []
  if (question.value === 'programmer') {
    ret.push({ label: 'Yes, I write code', choose: () => answerProgrammer(true, 'Yes, I write code') },
             { label: 'No, I\'m not', choose: () => answerProgrammer(false, 'No, I\'m not') })
  } else if (question.value === 'assistant') {
    ret.push(...ASSISTANTS.map(option => ({ label: `${option.name} (${option.agent})`,
                                            choose: () => answerAssistant(option.id, option.name) })))
    if (kinOffered.value) {
      ret.push({ label: 'Skip, get started with Kin now', choose: () => answerAssistant(KIN, 'Get started with Kin now') })
    }
  } else if (question.value === 'build') {
    ret.push(...(programmer.value ? PROGRAMMER_IDEAS : IDEAS).map(idea => ({ label: idea, choose: () => void build(idea) })))
  } else if (kinOffered.value) {
    ret.push({ label: 'Build it here with Kin instead', choose: () => answerAssistant(KIN, 'Build it here with Kin instead') })
  }
  return ret
})

const placeholder = computed(() => {
  let ret = 'Or type your answer'
  if (question.value === 'build') {
    ret = 'An app that...'
  } else if (question.value === 'setup') {
    ret = 'Ask Kin anything'
  }
  return ret
})

watch(assistantId, id => {
  void router.replace({ query: id === null ? {} : { [ASSISTANT_PARAM]: id } })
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

function answerProgrammer(answer: boolean, text: string): void {
  add('person', text, 'programmer')
  programmer.value = answer
  if (answer) {
    question.value = 'assistant'
    void say(`Great, then you can bring your own tools. ${ASSISTANT_QUESTION}`)
  } else {
    assistantId.value = KIN
    question.value = 'build'
    void say('No problem, you don\'t need to be. I write the code and put your app online.', BUILD_QUESTION)
  }
}

function answerAssistant(answer: AssistantId | typeof KIN, text: string): void {
  // the setup is no question to go back to: its own answer, the AI chosen, is
  add('person', text, question.value === 'setup' ? undefined : question.value)
  assistantId.value = answer
  if (assistant.value) {
    question.value = 'setup'
    void say(setupMessage())
  } else {
    question.value = 'build'
    void say(`Sounds good, we'll build it right here. ${BUILD_QUESTION}`)
  }
}

function setupMessage(): string {
  return `Paste this into a new ${assistant.value?.agent} session. It connects to Kinotic, helps you sign in, and asks what you want to build.`
}

/** Goes back to the question the message answered, dropping it and everything said after it. */
function reopen(message: Message): void {
  if (typing.value || !message.answers) return
  messages.value = messages.value.slice(0, messages.value.indexOf(message))
  question.value = message.answers
  error.value = null
  if (question.value === 'programmer') {
    programmer.value = null
  }
  if (question.value !== 'build') {
    assistantId.value = null
  }
}

/** Takes what the person typed as the answer to Kin's question where it is one, and otherwise asks Kin. */
function readTyped(text: string): void {
  const answering = !asksKin(text)
  const isProgrammer = answering && question.value === 'programmer' ? readProgrammer(text) : null
  const chosen = answering && question.value === 'assistant' ? readAssistant(text) : null
  if (isProgrammer !== null) {
    answerProgrammer(isProgrammer, text)
  } else if (chosen !== null && (chosen !== KIN || kinOffered.value)) {
    answerAssistant(chosen, text)
  } else if (answering && question.value === 'build') {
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
    programmer: PROGRAMMER_QUESTION,
    assistant: `${ASSISTANT_QUESTION} ${ASSISTANTS.map(option => option.name).join(', ')}, or none of them`,
    build: BUILD_QUESTION,
    setup: `to paste a setup message into ${assistant.value?.agent}`
  }
  return questions[question.value]
}

/** Has Kin reply to what the person typed, and leaves the question open. */
async function askKin(text: string): Promise<void> {
  const asked = openQuestion()
  add('person', text)
  typing.value = true
  let reply = ''
  if (kinOffered.value) {
    try {
      conversationId ??= (await Kinotic.organizationUse.createConversation()).id
      reply = await readReply(conversationId!, `I just signed up and am on the onboarding page, where you asked me: "${asked}" `
          + `I wrote: "${text}"\nReply in at most three short sentences of plain text, then lead me back to what you asked. `
          + 'Do not create or change anything yet.')
    } catch (err) {
      debug('Kin could not reply: %O', err)
    }
  }
  if (mounted) {
    add('kin', reply.trim() || 'I didn\'t catch that. Pick the answer that fits you best and we\'ll go from there.')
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

/** Creates the application and its project, then opens the builder with what the person described as its first message. */
async function build(asked: string): Promise<void> {
  add('person', asked, 'build')
  error.value = null
  progress.value = []
  await say('On it. I\'m setting up your app, then we\'ll build it together.')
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
    const application = await Kinotic.applications.createSync(applicationData)
    progress.value.push(`Created the application ${application.name}`)

    const project = new Project(null, application.id, name, asked)
    project.organizationId = USER_STATE.getOrganizationId()
    project.sourceOfTruth = ProjectType.TYPESCRIPT
    project.repoPrivate = true
    await Kinotic.projects.createSync(project)
    progress.value.push('Created its project and repository')

    await savePreference()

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

/** Saves what Kin is told of the person in every conversation from here on, where they said whether they program. */
async function savePreference(): Promise<void> {
  if (programmer.value === null) return
  const preference = programmer.value
      ? 'I am a programmer, so you can use technical terms.'
      : 'I am not a programmer. Use plain language and leave out technical terms.'
  await Kinotic.organizationUse.savePreference(preference)
      .catch(err => debug('Failed to save the preference: %O', err))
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
    assistantId.value = resumedAssistant.id
    question.value = 'setup'
    await say(`Welcome back. ${setupMessage()}`)
  } else if (resumed === KIN && offered) {
    assistantId.value = KIN
    question.value = 'build'
    await say(`Welcome back. ${BUILD_QUESTION}`)
  } else if (offered) {
    await say(`${greeting} I'll help you build your app and get it online.`,
              `To get started, I want to understand you better. ${PROGRAMMER_QUESTION}`)
  } else {
    question.value = 'assistant'
    await say(`${greeting} ${ASSISTANT_QUESTION} I'll set things up around it.`)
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
