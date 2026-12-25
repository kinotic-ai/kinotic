<template>
  <div class="relative flex min-h-screen flex-col overflow-hidden bg-surface-0 text-surface-950 dark:bg-surface-900 dark:text-surface-0">
    <header class="flex h-16 shrink-0 items-center justify-between gap-3 border-b border-surface-200 px-4 md:pl-[18px] md:pr-6 dark:border-surface-800">
      <div class="flex min-w-0 items-center gap-3">
        <RouterLink to="/applications" class="flex h-9 w-9 shrink-0 items-center justify-center rounded-[10px] bg-surface-950 dark:ring-1 dark:ring-surface-700">
          <img src="@/assets/header-logo.svg" class="h-[18px] w-5" alt="Kinotic" />
        </RouterLink>
        <span class="text-xl font-semibold tracking-[-0.2px]">Onboarding</span>
      </div>
      <div class="flex items-center gap-4">
        <button v-if="assistantId === null && !reducedMotion" type="button" :class="HEADER_BUTTON_CLASS" @click="introPlaying = true">Replay intro</button>
        <span class="text-[13px] text-muted-color max-sm:hidden">{{ stepCount }}</span>
        <RouterLink to="/applications" :class="HEADER_BUTTON_CLASS">Skip to dashboard</RouterLink>
      </div>
    </header>

    <!-- Remounted for each exchange, so each one rises in as the conversation moves on -->
    <main :key="assistantId ?? 'choose'" class="mx-auto flex w-full max-w-[760px] flex-1 flex-col gap-6 px-6 pb-12 pt-10 sm:pt-[72px]">
      <template v-if="assistantId === null">
        <div class="onboarding-rise flex items-start gap-3">
          <span :class="[KIN_MARK_CLASS, 'mt-2']" role="img" aria-label="Kin" />
          <div class="min-w-0">
            <h1 class="text-[26px] font-semibold leading-[34px] tracking-[-0.3px]">Welcome to Kinotic. Which AI do you build with?</h1>
            <p class="mt-1.5 text-[15px] leading-[22px] text-muted-color">I will set things up around it.</p>
          </div>
        </div>
        <div class="grid gap-3 sm:ml-8 sm:grid-cols-3">
          <button v-for="(option, index) in ASSISTANTS" :key="option.id" type="button"
                  class="onboarding-rise rounded-xl border border-surface-200 bg-surface-0 p-4 text-left transition-colors hover:border-surface-950 dark:border-surface-700 dark:bg-surface-900 dark:hover:border-surface-0"
                  :style="{ animationDelay: `${0.45 + index * 0.08}s` }"
                  @click="assistantId = option.id">
            <span class="block text-[15px] font-semibold leading-5">{{ option.name }}</span>
            <span class="block text-xs leading-4 text-muted-color">{{ option.agent }}</span>
          </button>
          <button v-if="kinOffered" type="button"
                  class="onboarding-rise rounded-xl border border-surface-200 bg-surface-0 p-4 text-left transition-colors hover:border-surface-950 sm:col-span-3 dark:border-surface-700 dark:bg-surface-900 dark:hover:border-surface-0"
                  :style="{ animationDelay: `${0.45 + ASSISTANTS.length * 0.08}s` }"
                  @click="assistantId = KIN">
            <span class="block text-[15px] font-semibold leading-5">I don't have anything</span>
            <span class="block text-xs leading-4 text-muted-color">Build right here with Kin</span>
          </button>
        </div>
      </template>

      <OnboardingKinBuild v-else-if="assistant === null" :mark-class="KIN_MARK_CLASS" @back="assistantId = null" @question="kinQuestion = $event" />

      <template v-else>
        <div class="flex items-start gap-3">
          <span :class="[KIN_MARK_CLASS, 'mt-0.5']" role="img" aria-label="Kin" />
          <p class="text-[15px] leading-[22px] text-surface-700 dark:text-surface-200">Welcome to Kinotic. Which AI do you build with?</p>
        </div>
        <div class="flex justify-end">
          <button type="button" class="rounded-[22px] bg-[#DBFBEF] px-4 py-2.5 text-[15px] leading-[22px] text-[#0B3D2C] transition-opacity hover:opacity-80"
                  v-tooltip.left="'Choose another AI'" @click="assistantId = null">
            {{ assistant.name }}
          </button>
        </div>

        <div class="onboarding-rise flex items-start gap-3">
          <span :class="[KIN_MARK_CLASS, 'mt-2']" role="img" aria-label="Kin" />
          <div class="min-w-0">
            <h1 class="text-[26px] font-semibold leading-[34px] tracking-[-0.3px]">Paste this into a new {{ assistant.agent }} session.</h1>
            <p class="mt-1.5 text-[15px] leading-[22px] text-muted-color">It installs the Kinotic plugin, helps you sign in, and asks what you want to build.</p>
          </div>
        </div>

        <div class="onboarding-rise flex flex-col gap-6 sm:ml-8" style="animation-delay: 0.3s">
          <div v-if="!loading && linkRequired"
               class="flex flex-wrap items-center gap-4 rounded-xl border border-amber-300 bg-amber-50 px-5 py-4 dark:border-amber-500/40 dark:bg-amber-500/10">
            <div class="min-w-[240px] flex-1">
              <div class="text-[15px] font-semibold text-amber-900 dark:text-amber-200">GitHub isn't linked yet</div>
              <p class="text-sm leading-6 text-amber-900 dark:text-amber-200">
                {{ assistant.agent }} creates your project's repository under the GitHub account you link, so link it before you ask.
              </p>
            </div>
            <Button label="Link GitHub" size="small" :loading="linking" @click="linkGitHub">
              <template #icon><GitBranch :size="15" :stroke-width="1.75" class="mr-1.5" aria-hidden="true" /></template>
            </Button>
          </div>

          <div>
            <div class="overflow-hidden rounded-xl bg-surface-950 dark:ring-1 dark:ring-surface-700">
              <pre class="whitespace-pre-wrap break-words px-5 pb-4 pt-5 font-mono text-[13px] leading-6 text-surface-100">{{ message }}</pre>
              <div class="flex flex-wrap items-center justify-between gap-3 border-t border-surface-800 py-2.5 pl-5 pr-3">
                <span class="text-xs text-surface-400">One message, nothing else to install first.</span>
                <button type="button"
                        :class="['inline-flex min-h-11 items-center gap-2 rounded-md px-4 text-sm font-semibold transition-colors',
                                 copied === message ? 'bg-green-500 text-white' : 'bg-surface-0 text-surface-950 hover:bg-surface-200']"
                        @click="copy(message)">
                  <Check v-if="copied === message" :size="15" :stroke-width="3" aria-hidden="true" />
                  <Copy v-else :size="15" :stroke-width="2" aria-hidden="true" />
                  {{ copied === message ? 'Copied' : 'Copy message' }}
                </button>
              </div>
            </div>

            <details class="mt-3 text-sm text-muted-color">
              <summary class="cursor-pointer py-1 font-medium text-surface-700 hover:text-surface-950 dark:text-surface-200 dark:hover:text-surface-0">
                Prefer to set it up yourself?
              </summary>
              <div v-for="block in manualSetup" :key="block.caption" class="mt-3">
                <p>{{ block.caption }}</p>
                <div class="mt-2 overflow-hidden rounded-lg bg-surface-950 dark:ring-1 dark:ring-surface-700">
                  <div class="flex items-start gap-3 px-3.5 py-3">
                    <pre class="min-w-0 flex-1 overflow-x-auto font-mono text-xs leading-5 text-surface-100">{{ block.text }}</pre>
                    <button type="button" class="rounded p-1 text-surface-400 transition hover:bg-surface-800 hover:text-surface-0"
                            :aria-label="`Copy: ${block.caption}`" v-tooltip.top="copied === block.text ? 'Copied' : 'Copy'" @click="copy(block.text)">
                      <Copy :size="13" :stroke-width="1.75" aria-hidden="true" />
                    </button>
                  </div>
                </div>
              </div>
            </details>
          </div>

          <ol class="overflow-hidden rounded-xl border border-surface-200 dark:border-surface-700">
            <li v-for="(step, index) in steps" :key="step.id"
                class="flex items-start gap-3 border-b border-surface-200 px-4 py-3 last:border-b-0 dark:border-surface-700">
              <span class="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center">
                <Check v-if="step.done" :size="18" :stroke-width="2.5" class="text-green-600 dark:text-green-400" aria-hidden="true" />
                <X v-else-if="step.failed" :size="18" :stroke-width="2.5" class="text-red-600 dark:text-red-400" aria-hidden="true" />
                <LoaderCircle v-else-if="index === currentIndex" :size="18" :stroke-width="2" class="animate-spin text-sky-600 dark:text-sky-400" aria-hidden="true" />
                <component :is="step.icon" v-else :size="18" :stroke-width="1.75" class="text-surface-400" aria-hidden="true" />
              </span>
              <div class="min-w-0 flex-1">
                <h2 class="text-[15px] font-medium leading-6">{{ step.title }}</h2>
                <p v-if="index === currentIndex" class="mt-0.5 text-sm leading-6 text-muted-color">{{ step.description }}</p>
                <RouterLink v-if="step.link" :to="step.link.to"
                            class="mt-1 inline-flex items-center gap-1 text-xs font-medium text-surface-600 hover:text-surface-950 dark:text-surface-300 dark:hover:text-surface-0">
                  {{ step.link.label }}
                  <ArrowRight :size="12" :stroke-width="2" aria-hidden="true" />
                </RouterLink>
              </div>
              <span :class="['mt-1 whitespace-nowrap text-xs font-medium', statusClass(step, index)]">{{ statusLabel(step, index) }}</span>
            </li>
          </ol>
          <p v-if="error" class="text-sm text-red-600">{{ error }}</p>
        </div>
      </template>
    </main>

    <OnboardingIntro v-if="introPlaying" :key="introRun" @done="endIntro" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import { ArrowRight, Check, Copy, Eye, GitBranch, LoaderCircle, Plug, User, X } from '@lucide/vue'
import { Kinotic, Pageable } from '@kinotic-ai/core'
import { DelegateType, type DelegatingParticipantIdentity, DeploymentStatusType, type GitHubAppInstallation, type Project,
         RepoHostType, type RepositoryHost } from '@kinotic-ai/management-api'
import { apiUrl, createDebug } from '@kinotic-ai/frontend-common'
import OnboardingIntro from '@/components/OnboardingIntro.vue'
import OnboardingKinBuild from '@/components/OnboardingKinBuild.vue'
import { repositoryHost } from '@/util/repositoryHost'

/**
 * The organization's onboarding, a full-screen conversation with Kin: after a first-visit intro the person says
 * which AI they build with, and gets one message to paste into its coding agent, which installs the Kinotic
 * plugin, explains the sign-in and asks what to build. The steps that follow are checked off from the
 * organization's real state as they happen, and the page moves on to the application once its first push arrives.
 */

const debug = createDebug('onboarding')

// This deployment's MCP server
const MCP_URL = new URL(apiUrl('/mcp'), window.location.origin).toString()
// The Kinotic plugin of this deployment: the stage environment has one of its own, on the stage branch of the
// plugin's repository. server is the MCP server the plugin connects to by itself, by the name it gives it.
const PLUGIN = MCP_URL === 'https://stage-api.kinotic.ai/mcp'
    ? {
        name: 'kinotic-stage',
        source: 'kinotic-ai/agent-plugin@stage',
        server: 'kinotic-stage',
        mcpUrl: MCP_URL,
        // Grok Build documents no way to name a branch, so the plugin is installed from a clone of it
        grokInstall: [
          'git clone --branch stage https://github.com/kinotic-ai/agent-plugin.git ~/.kinotic/agent-plugin-stage',
          'grok plugin install ~/.kinotic/agent-plugin-stage --trust'
        ]
      }
    : {
        name: 'kinotic',
        source: 'kinotic-ai/agent-plugin',
        server: 'kinotic-os',
        mcpUrl: 'https://api.kinotic.ai/mcp',
        grokInstall: ['grok plugin install kinotic-ai/agent-plugin --trust']
      }
const MCP_HOST = new URL(MCP_URL).hostname
const LOCAL_KINOTIC = ['localhost', '127.0.0.1'].includes(MCP_HOST)
// A Kinotic the plugin does not connect to by itself is added to the agent as an MCP server of its own
const OWN_SERVER = MCP_URL !== PLUGIN.mcpUrl
const OWN_SERVER_NAME = LOCAL_KINOTIC ? 'kinotic-local' : `kinotic-${MCP_HOST.replaceAll('.', '-')}`
// How the page refers to this Kinotic where the plugin's own server is another one
const OWN_KINOTIC = LOCAL_KINOTIC ? 'local Kinotic' : `Kinotic at ${MCP_HOST}`
// How many projects the page reads to find the most recently updated one
const PROJECT_SAMPLE_SIZE = 20
// How many of the user's delegates the page reads to find an authorized MCP client
const DELEGATE_SAMPLE_SIZE = 50
const POLL_INTERVAL_MS = 5000
// How long a copy button reads "Copied"
const COPIED_RESET_MS = 2000

// Set in this browser once the intro has played, so it plays on the first visit alone
const INTRO_SEEN_KEY = 'kinotic.onboarding.introSeen'
// The query parameter that names the chosen AI, so a reload or the return from linking GitHub resumes there
const ASSISTANT_PARAM = 'ai'

const HEADER_BUTTON_CLASS = 'inline-flex min-h-9 items-center rounded-lg border border-surface-200 bg-surface-0 px-3 text-[13px] font-medium text-surface-700 transition-colors hover:border-surface-400 dark:border-surface-700 dark:bg-surface-900 dark:text-surface-200'
// Kin's mark: the Kinotic mark filled with the gradient the chat draws it in
const KIN_MARK_CLASS = 'kin-mark block h-[18px] w-5 shrink-0'

type AssistantId = 'claude' | 'chatgpt' | 'grok'
// The answer of a person who has no AI to build with, and builds with Kin
const KIN = 'kin'

interface Assistant {
  id: AssistantId
  /** The AI, as the person knows it. */
  name: string
  /** Its coding agent, which the Kinotic plugin installs into. */
  agent: string
  /** Shell commands that install the Kinotic plugin into the agent. */
  installCommands: string[]
  /** How this Kinotic's MCP server is added to the agent beside the plugin's own. */
  ownServer: { how: string, lines: string[] }
  /** The plugin's MCP server as the agent lists it. */
  pluginServer: string
  /** What the person does to sign the agent in to the given MCP server. */
  signIn: (server: string) => string
}

const ASSISTANTS: Assistant[] = [
  {
    id: 'claude',
    name: 'Claude',
    agent: 'Claude Code',
    installCommands: [`claude plugin marketplace add ${PLUGIN.source}`, `claude plugin install ${PLUGIN.name}@${PLUGIN.name}`],
    ownServer: { how: 'by running', lines: [`claude mcp add -s user --transport http ${OWN_SERVER_NAME} ${MCP_URL}`] },
    pluginServer: `plugin:${PLUGIN.name}:${PLUGIN.server}`,
    signIn: server => `Run /mcp in Claude Code, select ${server} and authenticate, then approve the consent screen that opens in your browser. If ${server} isn't listed, run /reload-plugins first.`
  },
  {
    id: 'chatgpt',
    name: 'ChatGPT',
    agent: 'Codex',
    installCommands: [`codex plugin marketplace add ${PLUGIN.source}`, `codex plugin add ${PLUGIN.name}@${PLUGIN.name}`],
    ownServer: { how: 'by running', lines: [`codex mcp add ${OWN_SERVER_NAME} --url ${MCP_URL}`] },
    pluginServer: PLUGIN.server,
    signIn: server => `Run codex mcp login ${server} in a terminal, then approve the consent screen that opens in your browser.`
  },
  {
    id: 'grok',
    name: 'Grok',
    agent: 'Grok Build',
    installCommands: PLUGIN.grokInstall,
    ownServer: {
      how: 'by adding this to ~/.grok/config.toml',
      // Grok Build has no client metadata document of its own, so it signs in as the one Kinotic publishes
      lines: [`[mcp_servers.${OWN_SERVER_NAME}]`, `url = "${MCP_URL}"`, 'oauth_client_id = "https://kinotic.ai/oauth/grok-build-client.json"']
    },
    pluginServer: PLUGIN.server,
    signIn: server => `Run /mcps in Grok Build, select ${server} and press i, then approve the consent screen that opens in your browser.`
  }
]

interface Step {
  id: 'signIn' | 'ask' | 'deploy'
  /** Shown while the step is still ahead. */
  icon: Component
  title: string
  description: string
  done: boolean
  failed?: boolean
  /** What is done, e.g. the connected client, shown beside a checked step. */
  doneDetail?: string
  /** Where to see what the step made. */
  link?: { label: string, to: string }
}

const loading = ref(true)
const linking = ref(false)
const error = ref<string | null>(null)
// The text last copied, while its button reads "Copied"
const copied = ref<string | null>(null)
const route = useRoute()
const router = useRouter()
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const introPlaying = ref(!reducedMotion && localStorage.getItem(INTRO_SEEN_KEY) === null)
// Counts the intro's runs, so a replay asked for while it plays starts it again
const introRun = ref(0)
// The AI the person chose, null until they answer
const assistantId = ref<AssistantId | typeof KIN | null>(
    route.query[ASSISTANT_PARAM] === KIN ? KIN : ASSISTANTS.find(option => option.id === route.query[ASSISTANT_PARAM])?.id ?? null)
// Whether the install offers Kin, so a person with no AI of their own can build with it
const kinOffered = ref(false)
// Which of Kin's two questions is shown, while the person builds with Kin
const kinQuestion = ref(1)
const installation = ref<GitHubAppInstallation | null>(null)
const repoHost = ref<RepositoryHost | null>(null)
const projects = ref<Project[]>([])
const mcpClient = ref<DelegatingParticipantIdentity | null>(null)
// Where the latest project's deployment stands, null until it has one
const deploymentPhase = ref<DeploymentStatusType | null>(null)

const assistant = computed(() => ASSISTANTS.find(option => option.id === assistantId.value) ?? null)

/** Where the person is in the questions: two with an AI of their own, three building with Kin. */
const stepCount = computed(() => {
  let ret = '1 of 2'
  if (assistantId.value === KIN) {
    ret = `${kinQuestion.value + 1} of 3`
  } else if (assistantId.value !== null) {
    ret = '2 of 2'
  }
  return ret
})

watch(assistantId, id => {
  void router.replace({ query: id === null ? {} : { [ASSISTANT_PARAM]: id } })
})

function endIntro(): void {
  introPlaying.value = false
  introRun.value++
  localStorage.setItem(INTRO_SEEN_KEY, 'true')
}

/** The message the person pastes into their coding agent; empty until they choose one. */
const message = computed(() => {
  const chosen = assistant.value
  if (chosen === null) return ''
  const tasks = [`Install the Kinotic plugin by running:\n${indented(chosen.installCommands)}`]
  if (OWN_SERVER) {
    tasks.push(`Add my ${OWN_KINOTIC} ${chosen.ownServer.how}:\n${indented(chosen.ownServer.lines)}`)
  }
  tasks.push(OWN_SERVER
      ? `Tell me what I need to do to sign in to my ${OWN_KINOTIC}, the ${OWN_SERVER_NAME} server.`
      : 'Tell me what I need to do to sign in to Kinotic.')
  tasks.push('Then ask me what I want to build.')
  return `I want to build and deploy an app on Kinotic. Set yourself up first:\n\n${tasks.map((task, index) => `${index + 1}. ${task}`).join('\n')}`
})

/** The same setup for a person who would rather do it by hand. */
const manualSetup = computed(() => {
  const chosen = assistant.value
  if (chosen === null) return []
  const blocks = [{ caption: 'Install the Kinotic plugin by running these in a terminal:', text: chosen.installCommands.join('\n') }]
  if (OWN_SERVER) {
    blocks.push({ caption: `Add your ${OWN_KINOTIC} ${chosen.ownServer.how}:`, text: chosen.ownServer.lines.join('\n') })
  }
  return blocks
})

function indented(lines: string[]): string {
  return lines.map(line => `   ${line}`).join('\n')
}

function mostRecent(list: Project[]): Project | null {
  return [...list].sort((a, b) => new Date(b.updated ?? 0).getTime() - new Date(a.updated ?? 0).getTime())[0] ?? null
}

/** The project updated most recently, which the page names and links to. */
const latestProject = computed(() => mostRecent(projects.value))

function projectPath(project: Project): string {
  return `/application/${encodeURIComponent(project.applicationId)}/project/${encodeURIComponent(project.id ?? '')}`
}

// GitHub must be linked before the agent can create a project's repository there; another host needs no link
const linkRequired = computed(() => repoHost.value?.type === RepoHostType.GITHUB && installation.value === null)

const steps = computed<Step[]>(() => {
  const chosen = assistant.value
  if (chosen === null) return []
  return [
    {
      id: 'signIn',
      icon: Plug,
      // the client that connected may be another agent than the one chosen here, so it is named as it signed in
      title: mcpClient.value ? `${mcpClient.value.displayName ?? chosen.agent} is connected` : `Waiting for ${chosen.agent} to connect`,
      description: chosen.signIn(OWN_SERVER ? OWN_SERVER_NAME : chosen.pluginServer),
      done: mcpClient.value !== null,
      doneDetail: 'Connected',
      link: mcpClient.value ? { label: 'Connected apps', to: '/account/connected-apps' } : undefined
    },
    {
      id: 'ask',
      icon: User,
      title: 'Say what you want to build',
      description: `${chosen.agent} asks what you want. Answer in your own words, and it creates the application and its project, writes the entities, services and UIs, and pushes.`,
      done: projects.value.length > 0,
      doneDetail: latestProject.value?.name,
      link: latestProject.value ? { label: 'Open project', to: projectPath(latestProject.value) } : undefined
    },
    {
      id: 'deploy',
      icon: Eye,
      title: 'Watch it deploy',
      description: 'The push deploys your app, and so does every later push to the project\'s default branch.',
      done: deploymentPhase.value === DeploymentStatusType.RUNNING,
      failed: deploymentPhase.value === DeploymentStatusType.FAILED,
      doneDetail: 'Deployed',
      link: latestProject.value && deploymentPhase.value !== null
          ? { label: 'Open deployment', to: `${projectPath(latestProject.value)}/deployment` }
          : undefined
    }
  ]
})

// The first step not done is the one the page is waiting on
const currentIndex = computed(() => steps.value.findIndex(step => !step.done))

// What the row says at its right edge: what is done, or how far ahead the step is
function statusLabel(step: Step, index: number): string {
  let ret: string
  if (step.done) {
    ret = step.doneDetail ?? 'Done'
  } else if (step.failed) {
    ret = 'Failed'
  } else if (index === currentIndex.value) {
    ret = step.id === 'signIn' ? 'Listening' : 'Waiting'
  } else {
    ret = index === currentIndex.value + 1 ? 'Next' : 'Then'
  }
  return ret
}

function statusClass(step: Step, index: number): string {
  let ret: string
  if (step.done) {
    ret = 'text-green-700 dark:text-green-400'
  } else if (step.failed) {
    ret = 'text-red-600 dark:text-red-400'
  } else if (index === currentIndex.value) {
    ret = 'text-sky-600 dark:text-sky-400'
  } else {
    ret = 'text-muted-color'
  }
  return ret
}

async function linkGitHub(): Promise<void> {
  linking.value = true
  try {
    window.location.href = await Kinotic.githubAppInstallations.startInstall(route.fullPath)
  } catch (err) {
    error.value = err instanceof Error ? err.message : String(err)
    linking.value = false
  }
}

let copiedTimer: ReturnType<typeof setTimeout> | undefined

async function copy(text: string): Promise<void> {
  await navigator.clipboard.writeText(text)
  copied.value = text
  clearTimeout(copiedTimer)
  copiedTimer = setTimeout(() => { copied.value = null }, COPIED_RESET_MS)
}

async function loadInstallation(): Promise<void> {
  try {
    installation.value = await Kinotic.githubAppInstallations.findForCurrentOrg()
  } catch (err) {
    debug('Failed to read the GitHub link: %O', err)
  }
}

async function loadRepositoryHost(): Promise<void> {
  repoHost.value = await repositoryHost()
}

async function loadMcpClient(): Promise<void> {
  const page = await Kinotic.delegates.findMyDelegates(Pageable.create(0, DELEGATE_SAMPLE_SIZE))
  mcpClient.value = (page.content ?? []).find(delegate => delegate.enabled && delegate.delegateType === DelegateType.MCP_CLIENT) ?? null
}

/** Reads the projects and where the latest one's deployment stands, and shows the two together. */
async function loadProjects(): Promise<void> {
  const found = (await Kinotic.projects.findAll(Pageable.create(0, PROJECT_SAMPLE_SIZE))).content ?? []
  const projectId = mostRecent(found)?.id
  const deployment = projectId ? await Kinotic.projects.findDeployment(projectId) : null
  // set only once both are read, so the phase shown is always that of the project shown
  projects.value = found
  deploymentPhase.value = deployment?.state.observed?.phase ?? null
}

// A deployment exists from the project's first push on
const pushed = computed(() => deploymentPhase.value !== null)

let pollTimer: ReturnType<typeof setInterval> | undefined
// False once the page is left, so a read still in flight then neither navigates nor starts polling
let mounted = true
let refreshing = false
// True once the progress has been read, so only a push that arrives after that read counts as new
let baselined = false

// The steps exist once an AI is chosen, so until then there is always something to wait for
const complete = computed(() => steps.value.length > 0 && currentIndex.value === -1)

/** Reads the progress, one read at a time, and opens the application whose first push arrived since the last read. */
async function refresh(): Promise<void> {
  if (refreshing) return
  refreshing = true
  const pushedBefore = pushed.value
  // both reads settle before the next refresh may start, and a failed client read leaves the push check to run
  const [projectsRead, clientRead] = await Promise.allSettled([loadProjects(), loadMcpClient()])
  refreshing = false
  if (projectsRead.status === 'fulfilled') {
    // a push that arrives while the person watches takes them to the application it built; one that was there at
    // the first read leaves them here, since they came back on purpose
    const project = latestProject.value
    if (mounted && baselined && !pushedBefore && pushed.value && project) {
      clearInterval(pollTimer)
      void router.push(`/application/${encodeURIComponent(project.applicationId)}`)
    }
    baselined = true
  }
  const failed = [projectsRead, clientRead].find(read => read.status === 'rejected')
  if (failed) {
    throw failed.reason
  }
}

async function poll(): Promise<void> {
  try {
    await refresh()
  } catch (err) {
    debug('Failed to refresh the onboarding steps: %O', err)
  }
  if (complete.value) {
    clearInterval(pollTimer)
  }
}

onMounted(async () => {
  Kinotic.organizationUse.isOffered()
      .then(offered => { kinOffered.value = offered })
      .catch(err => debug('Failed to read whether Kin is offered: %O', err))
  try {
    await Promise.all([loadInstallation(), refresh(), loadRepositoryHost()])
  } catch (err) {
    error.value = err instanceof Error ? err.message : String(err)
  } finally {
    loading.value = false
  }
  if (mounted && !complete.value) {
    pollTimer = setInterval(() => { void poll() }, POLL_INTERVAL_MS)
  }
})

onUnmounted(() => {
  mounted = false
  clearInterval(pollTimer)
  clearTimeout(copiedTimer)
})
</script>

<style>
.kin-mark {
  background: linear-gradient(135deg, #28FEB4, #3B82F6 55%, #EC1F52);
  mask: url('@/assets/header-logo.svg') center / contain no-repeat;
}

@media (prefers-reduced-motion: no-preference) {
  .onboarding-rise {
    animation: onboarding-rise 0.7s cubic-bezier(0.2, 0.7, 0.2, 1) both;
  }
}

@keyframes onboarding-rise {
  from { opacity: 0; transform: translateY(14px); }
  to { opacity: 1; transform: none; }
}
</style>
