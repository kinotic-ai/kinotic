<template>
  <div class="onboarding-rise flex flex-col gap-6 sm:ml-8">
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

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import { ArrowRight, Check, Copy, Eye, GitBranch, LoaderCircle, Plug, User, X } from '@lucide/vue'
import { Kinotic, Pageable } from '@kinotic-ai/core'
import { DelegateType, type DelegatingParticipantIdentity, DeploymentStatusType, type GitHubAppInstallation, type Project,
         RepoHostType, type RepositoryHost } from '@kinotic-ai/management-api'
import { createDebug } from '@kinotic-ai/frontend-common'
import { type Assistant, OWN_KINOTIC, OWN_SERVER, OWN_SERVER_NAME } from '@/util/onboardingAssistants'
import { repositoryHost } from '@/util/repositoryHost'

/**
 * The part of the onboarding for a person who builds with an AI of their own: one message to paste into its coding
 * agent, which installs the Kinotic plugin, explains the sign-in and asks what to build. The steps that follow are
 * checked off from the organization's real state as they happen, and the page moves on to the application once its
 * first push arrives.
 */
const props = defineProps<{ assistant: Assistant }>()

const debug = createDebug('onboarding')

// How many projects the page reads to find the most recently updated one
const PROJECT_SAMPLE_SIZE = 20
// How many of the user's delegates the page reads to find an authorized MCP client
const DELEGATE_SAMPLE_SIZE = 50
const POLL_INTERVAL_MS = 5000
// How long a copy button reads "Copied"
const COPIED_RESET_MS = 2000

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
const installation = ref<GitHubAppInstallation | null>(null)
const repoHost = ref<RepositoryHost | null>(null)
const projects = ref<Project[]>([])
const mcpClient = ref<DelegatingParticipantIdentity | null>(null)
// Where the latest project's deployment stands, null until it has one
const deploymentPhase = ref<DeploymentStatusType | null>(null)

/** The message the person pastes into their coding agent. */
const message = computed(() => {
  const chosen = props.assistant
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
  const chosen = props.assistant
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
  const chosen = props.assistant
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

const complete = computed(() => currentIndex.value === -1)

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
