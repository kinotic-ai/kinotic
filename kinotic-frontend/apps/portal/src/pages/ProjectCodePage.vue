<template>
  <div class="code-page flex flex-col">
    <PageHeader title="Code" description="Browse this project's repository at any branch, tag or commit." />

    <Message v-if="error" severity="error" :closable="false" class="mb-4">{{ error }}</Message>

    <div v-if="loading" :class="[frameClass, 'items-center justify-center text-sm text-muted-color']">
      <i class="pi pi-spin pi-spinner mb-3 text-lg" aria-hidden="true" />
      Loading repository…
    </div>

    <EmptyChartCharacter v-else-if="project && project.repoHost !== RepoHostType.GITEA"
                         class="rounded-xl border border-dashed border-surface-300 py-14 dark:border-surface-700"
                         :title="`This project's code is on ${repoHostName}`"
                         hint="Open the repository from the project's overview to browse it there." />

    <EmptyChartCharacter v-else-if="project && !currentRef"
                         class="rounded-xl border border-dashed border-surface-300 py-14 dark:border-surface-700"
                         title="No commits yet" hint="The repository's files appear here with its first commit." />

    <div v-else-if="project && currentRef" :class="fullScreen ? FULL_SCREEN_FRAME_CLASS : frameClass">
      <!-- The ref, where in the repository the page is, and how much the repository holds -->
      <div class="flex flex-wrap items-center gap-x-3 gap-y-2 border-b border-surface-200 bg-surface-50 px-3 py-2 dark:border-surface-700 dark:bg-surface-900/60">
        <Select :model-value="currentRef" :options="refGroups" option-group-label="label" option-group-children="refs"
                option-label="label" option-value="name" filter filter-placeholder="Find a branch or tag" size="small"
                class="ref-select max-w-56" aria-label="Branch, tag or commit"
                @update:model-value="openDirectory($event, '')">
          <template #value>
            <span class="flex min-w-0 items-center gap-1.5">
              <component :is="refIcon" :size="14" :stroke-width="2" class="shrink-0 text-surface-500" aria-hidden="true" />
              <span class="truncate text-sm font-medium">{{ refLabel(currentRef) }}</span>
            </span>
          </template>
          <template #option="{ option }">
            <span class="flex items-center gap-2 text-sm">
              <Check v-if="option.name === currentRef" :size="14" :stroke-width="2" aria-hidden="true" />
              <span v-else class="w-3.5" />
              {{ option.label }}
            </span>
          </template>
        </Select>

        <nav class="flex min-w-0 flex-1 items-center text-sm" aria-label="Location in the repository">
          <button type="button" class="crumb font-semibold" @click="openDirectory(currentRef, '')">{{ repoName }}</button>
          <template v-for="(crumb, index) in crumbs" :key="crumb.path">
            <span class="px-1 text-surface-400" aria-hidden="true">/</span>
            <span v-if="index === crumbs.length - 1" class="truncate font-semibold text-surface-950 dark:text-surface-0">{{ crumb.name }}</span>
            <button v-else type="button" class="crumb" @click="openDirectory(currentRef, crumb.path)">{{ crumb.name }}</button>
          </template>
          <button v-if="crumbs.length > 0" type="button" class="icon-button ml-1" v-tooltip.top="copied === 'path' ? 'Copied' : 'Copy path'"
                  :aria-label="'Copy path'" @click="copy('path', location)">
            <component :is="copied === 'path' ? Check : Copy" :size="13" :stroke-width="2" aria-hidden="true" />
          </button>
        </nav>

        <div class="hidden items-center gap-4 text-xs text-muted-color md:flex">
          <span class="flex items-center gap-1.5"><GitBranch :size="13" :stroke-width="2" aria-hidden="true" />
            <strong class="font-semibold text-surface-800 dark:text-surface-100">{{ branchCount }}</strong> {{ branchCount === 1 ? 'branch' : 'branches' }}</span>
          <span class="flex items-center gap-1.5"><Tag :size="13" :stroke-width="2" aria-hidden="true" />
            <strong class="font-semibold text-surface-800 dark:text-surface-100">{{ tagCount }}</strong> {{ tagCount === 1 ? 'tag' : 'tags' }}</span>
        </div>

        <button type="button" class="icon-button" v-tooltip.bottom="fullScreen ? 'Exit full screen (Esc)' : 'Full screen'"
                :aria-label="fullScreen ? 'Exit full screen' : 'Full screen'" :aria-pressed="fullScreen" @click="fullScreen = !fullScreen">
          <component :is="fullScreen ? Minimize2 : Maximize2" :size="15" :stroke-width="2" aria-hidden="true" />
        </button>
      </div>

      <div class="grid min-h-0 flex-1 md:grid-cols-[16.5rem_minmax(0,1fr)]">
        <aside class="hidden min-h-0 flex-col border-r border-surface-200 dark:border-surface-700 md:flex">
          <div class="px-4 pb-1 pt-3 text-[0.6875rem] font-semibold uppercase tracking-wider text-surface-500">Files</div>
          <div class="min-h-0 flex-1 overflow-auto px-2 pb-3">
            <Tree :value="nodes" v-model:expanded-keys="expandedKeys" :selection-keys="selectionKeys" selection-mode="single"
                  :loading="loadingTree" loading-mode="icon" :dt="TREE_TOKENS" class="code-tree"
                  @node-expand="loadChildren" @node-select="select">
              <template #nodeicon="{ node }">
                <component :is="entryIcon(node.data, expandedKeys[node.key])" :size="15" :stroke-width="1.75"
                           :class="['shrink-0', entryIconClass(node.data)]" aria-hidden="true" />
              </template>
              <template #default="{ node }">
                <span class="truncate" :title="node.key">{{ node.label }}</span>
              </template>
              <template #empty><span class="px-2 text-sm text-muted-color">No files here.</span></template>
            </Tree>
          </div>
        </aside>

        <section class="flex min-h-0 min-w-0 flex-col">
          <!-- The latest commit that changed what the page shows, and the way to all of them -->
          <div class="flex min-h-12 items-center gap-3 border-b border-surface-200 px-4 py-2 dark:border-surface-700">
            <template v-if="latestCommit">
              <span class="avatar" aria-hidden="true">{{ initials(latestCommit.authorName) }}</span>
              <span class="shrink-0 text-sm font-semibold text-surface-900 dark:text-surface-0">{{ latestCommit.authorName }}</span>
              <button type="button" class="min-w-0 truncate text-left text-sm text-surface-600 hover:text-primary hover:underline dark:text-surface-300"
                      :title="latestCommit.message" @click="openDirectory(latestCommit.sha, location)">{{ subject(latestCommit.message) }}</button>
              <span class="ml-auto hidden shrink-0 items-center gap-2 text-xs text-muted-color sm:flex">
                <span class="font-mono">{{ shortSha(latestCommit.sha) }}</span>
                <span aria-hidden="true">·</span>
                <span v-tooltip.top="DatetimeUtil.formatDateTime(latestCommit.authored)">{{ DatetimeUtil.formatRelativeDate(latestCommit.authored) }}</span>
              </span>
            </template>
            <span v-else-if="loadingSummary" class="text-sm text-muted-color">Reading the latest commit…</span>
            <span v-else class="text-sm text-muted-color">No commit changed this path.</span>
            <button type="button" :class="['history-toggle', latestCommit ? 'sm:ml-0' : 'ml-auto', { 'history-toggle-on': view === 'history' }]"
                    :aria-pressed="view === 'history'" @click="view = view === 'history' ? 'code' : 'history'">
              <History :size="14" :stroke-width="2" aria-hidden="true" />
              <span><strong class="font-semibold">{{ commitCount }}</strong> {{ commitCount === 1 ? 'commit' : 'commits' }}</span>
            </button>
          </div>

          <div class="min-h-0 flex-1 overflow-auto">
            <!-- History -->
            <template v-if="view === 'history'">
              <div class="flex items-center justify-between gap-3 px-5 pb-2 pt-4">
                <h2 class="truncate text-sm font-semibold text-surface-950 dark:text-surface-0">
                  History of <span class="font-mono font-medium">{{ location || repoName }}</span>
                </h2>
                <button type="button" class="icon-button" v-tooltip.top="'Back to the code'" aria-label="Back to the code" @click="view = 'code'">
                  <X :size="15" :stroke-width="2" aria-hidden="true" />
                </button>
              </div>
              <div v-if="loadingCommits && commits.length === 0" class="px-5 py-10 text-center text-sm text-muted-color">Loading commits…</div>
              <div v-for="day in commitDays" :key="day.label" class="px-5 pb-4">
                <div class="flex items-center gap-2 py-2 text-xs font-medium text-muted-color">
                  <GitCommitHorizontal :size="14" :stroke-width="2" aria-hidden="true" />
                  Commits on {{ day.label }}
                </div>
                <ul class="overflow-hidden rounded-lg border border-surface-200 dark:border-surface-700">
                  <li v-for="commit in day.commits" :key="commit.sha"
                      class="flex items-center gap-3 border-b border-surface-200 px-4 py-3 last:border-b-0 hover:bg-surface-50 dark:border-surface-700 dark:hover:bg-surface-800/50">
                    <span class="avatar" aria-hidden="true">{{ initials(commit.authorName) }}</span>
                    <span class="min-w-0 flex-1">
                      <span class="block truncate text-sm font-semibold text-surface-950 dark:text-surface-0" :title="commit.message">{{ subject(commit.message) }}</span>
                      <span class="block truncate text-xs text-muted-color">
                        <span class="font-medium text-surface-700 dark:text-surface-200">{{ commit.authorName }}</span>
                        committed {{ DatetimeUtil.formatRelativeDate(commit.authored) }}
                      </span>
                    </span>
                    <span class="flex shrink-0 items-center overflow-hidden rounded-md border border-surface-200 dark:border-surface-700">
                      <button type="button" class="sha-button" v-tooltip.top="copied === commit.sha ? 'Copied' : 'Copy the full SHA'"
                              @click="copy(commit.sha, commit.sha)">
                        <span class="font-mono">{{ shortSha(commit.sha) }}</span>
                        <component :is="copied === commit.sha ? Check : Copy" :size="12" :stroke-width="2" aria-hidden="true" />
                      </button>
                      <button type="button" class="sha-button border-l border-surface-200 dark:border-surface-700"
                              v-tooltip.top="'Browse the repository at this commit'" aria-label="Browse the repository at this commit"
                              @click="openDirectory(commit.sha, '')">
                        <Code2 :size="13" :stroke-width="2" aria-hidden="true" />
                      </button>
                    </span>
                  </li>
                </ul>
              </div>
              <div v-if="commits.length < totalCommits" class="px-5 pb-5 text-center">
                <Button label="Older commits" severity="secondary" outlined size="small" :loading="loadingCommits" @click="loadCommits" />
              </div>
            </template>

            <div v-else-if="loadingContent" class="flex items-center justify-center gap-2 px-5 py-16 text-sm text-muted-color">
              <i class="pi pi-spin pi-spinner" aria-hidden="true" /> Loading…
            </div>

            <!-- A file -->
            <div v-else-if="file" class="p-4">
              <div class="overflow-hidden rounded-lg border border-surface-200 dark:border-surface-700">
                <div class="flex flex-wrap items-center gap-3 border-b border-surface-200 bg-surface-50 px-3 py-1.5 dark:border-surface-700 dark:bg-surface-900/60">
                  <SelectButton v-if="markdown && file.content" v-model="fileMode" :options="FILE_MODES" option-label="label" option-value="value"
                                :allow-empty="false" size="small" class="file-mode" />
                  <span class="text-xs text-muted-color">
                    <template v-if="lineCount !== null">{{ lineCount }} {{ lineCount === 1 ? 'line' : 'lines' }} · </template>{{ formatBytes(file.size) }}
                  </span>
                  <button v-if="file.content" type="button" class="icon-button ml-auto" v-tooltip.top="copied === 'file' ? 'Copied' : 'Copy the file'"
                          aria-label="Copy the file" @click="copy('file', file.content)">
                    <component :is="copied === 'file' ? Check : Copy" :size="14" :stroke-width="2" aria-hidden="true" />
                  </button>
                </div>
                <CodeFileView :file="file" :preview="markdown && fileMode === 'preview'" />
              </div>
            </div>

            <div v-else-if="currentPath" class="px-5 py-16 text-center text-sm text-muted-color">
              The repository has no file at this path at {{ refLabel(currentRef) }}.
            </div>

            <!-- A directory, and its README -->
            <div v-else class="flex flex-col gap-4 p-4">
              <div class="overflow-hidden rounded-lg border border-surface-200 dark:border-surface-700">
                <button v-if="currentDirectory" type="button" class="entry-row text-muted-color" @click="openDirectory(currentRef, parentDirectory)">
                  <FolderUp :size="15" :stroke-width="1.75" aria-hidden="true" />
                  <span>..</span>
                </button>
                <button v-for="entry in entries" :key="entry.path" type="button" class="entry-row"
                        :disabled="!opensFrom(entry)" @click="openEntry(entry)">
                  <component :is="entryIcon(entry, false)" :size="15" :stroke-width="1.75" :class="['shrink-0', entryIconClass(entry)]" aria-hidden="true" />
                  <span class="min-w-0 flex-1 truncate text-surface-900 dark:text-surface-0">{{ entry.name }}</span>
                  <span v-if="entry.type === RepositoryEntryType.FILE" class="shrink-0 text-xs tabular-nums text-muted-color">{{ formatBytes(entry.size) }}</span>
                  <span v-else-if="entry.type !== RepositoryEntryType.DIRECTORY" class="shrink-0 text-xs text-muted-color">{{ entry.type === RepositoryEntryType.SYMLINK ? 'link' : 'submodule' }}</span>
                </button>
                <div v-if="entries && entries.length === 0" class="px-4 py-8 text-center text-sm text-muted-color">This directory holds no files.</div>
              </div>

              <div v-if="readme" class="overflow-hidden rounded-lg border border-surface-200 dark:border-surface-700">
                <div class="flex items-center gap-2 border-b border-surface-200 px-4 py-2.5 text-sm font-semibold text-surface-900 dark:border-surface-700 dark:text-surface-0">
                  <BookOpen :size="15" :stroke-width="1.75" class="text-surface-500" aria-hidden="true" />
                  {{ readme.path.slice(readme.path.lastIndexOf('/') + 1) }}
                </div>
                <CodeFileView :file="readme" :preview="isMarkdown(readme.path)" />
              </div>
            </div>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { type Component, computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Select from 'primevue/select'
import SelectButton from 'primevue/selectbutton'
import Tree from 'primevue/tree'
import type { TreeNode } from 'primevue/treenode'
import { BookOpen, Box, Check, Code2, Copy, File, FileBraces, FileCode, FileCog, FileImage, FileLock, FileTerminal,
         FileText, Folder, FolderOpen, FolderUp, GitBranch, GitCommitHorizontal, History, Link,
         Maximize2, Minimize2, Tag, X } from '@lucide/vue'
import { Kinotic, Pageable } from '@kinotic-ai/core'
import { type Project, RepoHostType, type RepositoryCommit, type RepositoryEntry, RepositoryEntryType, type RepositoryFile,
         type RepositoryRef, RepositoryRefType } from '@kinotic-ai/management-api'
import { DatetimeUtil, EmptyChartCharacter, errorMessage, PageHeader, shortSha } from '@kinotic-ai/frontend-common'
import CodeFileView, { formatBytes, isMarkdown } from '@/components/CodeFileView.vue'

/**
 * A read-only browser of the repository Kinotic hosts for a project: its files and directories at a
 * branch, tag or commit, the README of the directory shown, and the commits that changed what is
 * shown. The ref, the file and the directory are the page's {@code ref}, {@code path} and
 * {@code dir} query parameters, so a link to the page opens the same place.
 */
const props = defineProps<{
  applicationId: string
  projectId: string
}>()

const COMMIT_PAGE_SIZE = 25
const README = /^readme(\.(md|markdown|txt|rst))?$/i

const FILE_MODES = [{ label: 'Preview', value: 'preview' }, { label: 'Code', value: 'code' }]

const TREE_TOKENS = {
  root: { padding: '0', gap: '1px', indent: '0.875rem', background: 'transparent' },
  node: { padding: '0.25rem 0.5rem', gap: '0.375rem', borderRadius: '6px' },
  nodeToggleButton: { size: '1.25rem' }
}

const frameClass = 'flex h-[calc(100vh-13rem)] min-h-[30rem] flex-col overflow-hidden rounded-xl border border-surface-200 '
                   + 'bg-surface-0 shadow-sm dark:border-surface-700 dark:bg-surface-900'

// Covers the whole window, above the portal's own header and sidebar and below PrimeVue's overlays (z-index 1000 and up)
const FULL_SCREEN_FRAME_CLASS = 'fixed inset-0 z-[999] flex flex-col overflow-hidden bg-surface-0 dark:bg-surface-900'

// File icons by extension, and by whole name for the few files known by name alone
const FILE_ICONS: Record<string, Component> = {
  json: FileBraces, jsonc: FileBraces,
  md: FileText, markdown: FileText, txt: FileText, rst: FileText, license: FileText,
  yml: FileCog, yaml: FileCog, toml: FileCog, ini: FileCog, properties: FileCog, env: FileCog, gradle: FileCog,
  dockerfile: FileCog, gitignore: FileCog, editorconfig: FileCog,
  sh: FileTerminal, bash: FileTerminal, zsh: FileTerminal, ps1: FileTerminal,
  lock: FileLock,
  png: FileImage, jpg: FileImage, jpeg: FileImage, gif: FileImage, svg: FileImage, webp: FileImage, ico: FileImage
}

const FILE_ICON_CLASSES: Record<string, string> = {
  ts: 'text-sky-600 dark:text-sky-400', tsx: 'text-sky-600 dark:text-sky-400', mts: 'text-sky-600 dark:text-sky-400',
  js: 'text-amber-500', jsx: 'text-amber-500', mjs: 'text-amber-500', cjs: 'text-amber-500',
  vue: 'text-emerald-600 dark:text-emerald-400',
  java: 'text-orange-600 dark:text-orange-400', kt: 'text-violet-600 dark:text-violet-400',
  py: 'text-blue-600 dark:text-blue-400', go: 'text-cyan-600 dark:text-cyan-400', rs: 'text-orange-700 dark:text-orange-400',
  json: 'text-yellow-600 dark:text-yellow-400', jsonc: 'text-yellow-600 dark:text-yellow-400',
  md: 'text-sky-700 dark:text-sky-300', markdown: 'text-sky-700 dark:text-sky-300',
  html: 'text-orange-600 dark:text-orange-400', css: 'text-indigo-600 dark:text-indigo-400', scss: 'text-pink-600 dark:text-pink-400',
  sql: 'text-teal-600 dark:text-teal-400'
}

const route = useRoute()
const router = useRouter()

const project = ref<Project | null>(null)
const refs = ref<RepositoryRef[]>([])
const loading = ref(true)
const error = ref<string | null>(null)

const nodes = ref<TreeNode[]>([])
const expandedKeys = ref<Record<string, boolean>>({})
const loadingTree = ref(false)
// Counts the trees the page has started, so what arrives for an earlier tree, even one of the same ref, is dropped
let tree = 0

const file = ref<RepositoryFile | null>(null)
const entries = ref<RepositoryEntry[] | null>(null)
const readme = ref<RepositoryFile | null>(null)
const loadingContent = ref(false)
const fileMode = ref('preview')
// Counts the reads of a file or directory the page has started, so what arrives for an earlier location is dropped
let contentRequest = 0

const latestCommit = ref<RepositoryCommit | null>(null)
const commitCount = ref(0)
const loadingSummary = ref(false)
// Counts the summaries the page has started, so one that arrives for an earlier location is dropped
let summaryRequest = 0

const view = ref<'code' | 'history'>('code')
const commits = ref<RepositoryCommit[]>([])
const totalCommits = ref(0)
const loadingCommits = ref(false)
// Counts the lists of commits the page has started, so a page of commits that arrives for an earlier list is dropped
let commitList = 0

const fullScreen = ref(false)

const copied = ref<string | null>(null)
let copiedTimer: ReturnType<typeof setTimeout> | undefined

const repoHostName = computed(() => project.value?.repoHost === RepoHostType.GITHUB ? 'GitHub' : 'another host')

const repoName = computed(() => {
  const fullName = project.value?.repoFullName ?? ''
  return fullName.slice(fullName.lastIndexOf('/') + 1)
})

/**
 * The ref the page reads the repository at: the one its address names, else the default branch, else any ref.
 * Null until the repository's refs are loaded, so everything read at a ref is read once they are.
 */
const currentRef = computed<string | null>(() => {
  const named = route.query.ref
  const fallback = refs.value.find(each => each.name === project.value?.repoDefaultBranch) ?? refs.value[0]
  let ret: string | null = null
  if (!loading.value && refs.value.length > 0) {
    ret = typeof named === 'string' && named ? named : refValue(fallback)
  }
  return ret
})

/** The path of the file the page shows, or null when it shows a directory. */
const currentPath = computed<string | null>(() => {
  const named = route.query.path
  return typeof named === 'string' && named ? named : null
})

/** The path of the directory the page shows, '' for the repository's root, when it shows no file. */
const currentDirectory = computed<string>(() => {
  const named = route.query.dir
  return !currentPath.value && typeof named === 'string' ? named.replace(/^\/+|\/+$/g, '') : ''
})

/** The path of what the page shows, '' for the repository's root. */
const location = computed(() => currentPath.value ?? currentDirectory.value)

const parentDirectory = computed(() => currentDirectory.value.slice(0, Math.max(0, currentDirectory.value.lastIndexOf('/'))))

const crumbs = computed(() => {
  const segments = location.value ? location.value.split('/') : []
  return segments.map((name, index) => ({ name, path: segments.slice(0, index + 1).join('/') }))
})

const selectionKeys = computed(() => location.value ? { [location.value]: true } : {})

const branchCount = computed(() => refs.value.filter(each => each.type === RepositoryRefType.BRANCH).length)
const tagCount = computed(() => refs.value.filter(each => each.type === RepositoryRefType.TAG).length)

const refIcon = computed<Component>(() => {
  const short = currentRef.value?.replace(/^refs\/(heads|tags)\//, '')
  const named = refs.value.find(each => refValue(each) === currentRef.value)
                ?? refs.value.find(each => each.name === short && !currentRef.value?.startsWith('refs/'))
  let ret: Component
  if (!named) {
    ret = GitCommitHorizontal
  } else if (named.type === RepositoryRefType.TAG) {
    ret = Tag
  } else {
    ret = GitBranch
  }
  return ret
})

// A commit opened from the history is no branch or tag, so it is listed as a group of its own
const refGroups = computed(() => {
  const branches = refs.value.filter(each => each.type === RepositoryRefType.BRANCH)
  const tags = refs.value.filter(each => each.type === RepositoryRefType.TAG)
  const groups = [
    { label: 'Branches', refs: branches.map(each => ({ name: refValue(each), label: each.name })) },
    { label: 'Tags', refs: tags.map(each => ({ name: refValue(each), label: each.name })) }
  ]
  const current = currentRef.value
  if (current && !groups.some(each => each.refs.some(option => option.name === current))) {
    groups.push({ label: 'Commit', refs: [{ name: current, label: refLabel(current) }] })
  }
  return groups.filter(each => each.refs.length > 0)
})

const markdown = computed(() => file.value !== null && isMarkdown(file.value.path))

const lineCount = computed<number | null>(() => {
  const content = file.value?.content
  return content ? content.replace(/\r?\n$/, '').split('\n').length : null
})

// Commits arrive newest first, so a day's commits are consecutive
const commitDays = computed(() => {
  const days: { label: string, commits: RepositoryCommit[] }[] = []
  for (const commit of commits.value) {
    const label = DatetimeUtil.formatDayLabel(commit.authored)
    const last = days[days.length - 1]
    if (last && last.label === label) {
      last.commits.push(commit)
    } else {
      days.push({ label, commits: [commit] })
    }
  }
  return days
})

/**
 * The name the repository is read at for the given branch or tag. A short name shared by a branch and a tag reads
 * the tag, so the two are told apart by their full names.
 */
function refValue(each: RepositoryRef): string {
  const shared = refs.value.some(other => other.name === each.name && other.type !== each.type)
  const prefix = each.type === RepositoryRefType.BRANCH ? 'refs/heads/' : 'refs/tags/'
  return shared ? prefix + each.name : each.name
}

function refLabel(name: string): string {
  const short = name.replace(/^refs\/(heads|tags)\//, '')
  return refs.value.some(each => each.name === short) ? short : shortSha(name)
}

function subject(message: string): string {
  return message.split('\n', 1)[0]
}

function initials(name: string): string {
  return name.split(/\s+/).filter(Boolean).slice(0, 2).map(word => word[0].toUpperCase()).join('') || '?'
}

function extensionOf(name: string): string {
  const lower = name.toLowerCase().replace(/^\./, '')
  return lower.includes('.') ? lower.slice(lower.lastIndexOf('.') + 1) : lower
}

function entryIcon(entry: RepositoryEntry, expanded: boolean | undefined): Component {
  let ret: Component
  if (entry.type === RepositoryEntryType.DIRECTORY) {
    ret = expanded ? FolderOpen : Folder
  } else if (entry.type === RepositoryEntryType.SYMLINK) {
    ret = Link
  } else if (entry.type === RepositoryEntryType.SUBMODULE) {
    ret = Box
  } else {
    ret = FILE_ICONS[extensionOf(entry.name)] ?? (FILE_ICON_CLASSES[extensionOf(entry.name)] ? FileCode : File)
  }
  return ret
}

function entryIconClass(entry: RepositoryEntry): string {
  let ret: string
  if (entry.type === RepositoryEntryType.DIRECTORY) {
    ret = 'text-sky-500 dark:text-sky-400'
  } else {
    ret = FILE_ICON_CLASSES[extensionOf(entry.name)] ?? 'text-surface-500 dark:text-surface-400'
  }
  return ret
}

/** Whether the page can show the given entry: a link or a submodule has no text of its own. */
function opensFrom(entry: RepositoryEntry): boolean {
  return entry.type === RepositoryEntryType.DIRECTORY || entry.type === RepositoryEntryType.FILE
}

/** Shows the given directory, '' for the root, of the repository as it is at the given ref. */
function openDirectory(refName: string, dir: string): void {
  void router.push({ query: dir ? { ref: refName, dir } : { ref: refName } })
}

/** Shows the given file of the repository as it is at the given ref. */
function openFile(refName: string, path: string): void {
  void router.push({ query: { ref: refName, path } })
}

function openEntry(entry: RepositoryEntry): void {
  const refName = currentRef.value ?? ''
  if (entry.type === RepositoryEntryType.DIRECTORY) {
    openDirectory(refName, entry.path)
  } else {
    openFile(refName, entry.path)
  }
}

// A directory's name shows it and opens it, and closes it when it is already the one shown
function select(node: TreeNode): void {
  const entry = node.data as RepositoryEntry
  if (entry.type !== RepositoryEntryType.DIRECTORY) {
    openEntry(entry)
  } else if (expandedKeys.value[node.key] && currentDirectory.value === node.key && !currentPath.value) {
    const { [node.key]: _closed, ...rest } = expandedKeys.value
    expandedKeys.value = rest
  } else {
    expandedKeys.value = { ...expandedKeys.value, [node.key]: true }
    void loadChildren(node)
    openEntry(entry)
  }
}

async function copy(key: string, text: string): Promise<void> {
  await navigator.clipboard.writeText(text)
  copied.value = key
  clearTimeout(copiedTimer)
  copiedTimer = setTimeout(() => copied.value = null, 1500)
}

function toNode(entry: RepositoryEntry): TreeNode {
  const directory = entry.type === RepositoryEntryType.DIRECTORY
  return {
    key: entry.path,
    label: entry.name,
    data: entry,
    leaf: !directory,
    selectable: opensFrom(entry)
  }
}

function findNode(path: string, among: TreeNode[] = nodes.value): TreeNode | null {
  let ret: TreeNode | null = null
  for (const node of among) {
    if (node.key === path) {
      ret = node
    } else if (node.children && path.startsWith(`${node.key}/`)) {
      ret = findNode(path, node.children)
    }
    if (ret) {
      break
    }
  }
  return ret
}

async function loadChildren(node: TreeNode): Promise<void> {
  const refName = currentRef.value
  const started = tree
  if (!node.children && refName) {
    node.loading = true
    try {
      const loaded = await Kinotic.projectCode.findEntries(props.projectId, refName, node.key)
      node.children = loaded.map(toNode)
    } catch (err) {
      // the node of a tree the page has since replaced is shown nowhere, and neither is its failure
      if (started === tree) {
        error.value = errorMessage(err, 'The directory could not be read')
      }
    } finally {
      node.loading = false
    }
  }
}

// Opens every directory down to what the page shows, so a location opened from a link is shown where it is in the tree
async function reveal(): Promise<void> {
  const segments = location.value ? location.value.split('/') : []
  const depths = currentPath.value ? segments.length - 1 : segments.length
  const started = tree
  // a tree the page replaced while a directory loaded is left to its own reveal
  for (let depth = 1; depth <= depths && started === tree; depth++) {
    const directory = findNode(segments.slice(0, depth).join('/'))
    if (!directory) {
      break
    }
    await loadChildren(directory)
    if (started === tree) {
      expandedKeys.value = { ...expandedKeys.value, [directory.key]: true }
    }
  }
}

async function loadProject(): Promise<void> {
  // the page is reused for the next project, so a load that ends after the page moved on is dropped
  const projectId = props.projectId
  loading.value = true
  error.value = null
  project.value = null
  refs.value = []
  try {
    const loadedProject = await Kinotic.projects.findById(projectId)
    const loadedRefs = loadedProject?.repoHost === RepoHostType.GITEA ? await Kinotic.projectCode.findRefs(projectId) : []
    if (projectId === props.projectId) {
      project.value = loadedProject
      refs.value = loadedRefs
    }
  } catch (err) {
    if (projectId === props.projectId) {
      error.value = errorMessage(err, 'The repository could not be read')
    }
  } finally {
    if (projectId === props.projectId) {
      loading.value = false
    }
  }
}

async function loadTree(): Promise<void> {
  const projectId = props.projectId
  const refName = currentRef.value
  nodes.value = []
  expandedKeys.value = {}
  if (refName) {
    const started = ++tree
    const current = () => started === tree
    loadingTree.value = true
    try {
      const loaded = await Kinotic.projectCode.findEntries(projectId, refName, null)
      if (current()) {
        nodes.value = loaded.map(toNode)
        await reveal()
      }
    } catch (err) {
      if (current()) {
        error.value = errorMessage(err, 'The repository could not be read')
      }
    } finally {
      if (current()) {
        loadingTree.value = false
      }
    }
  } else {
    tree++
    loadingTree.value = false
  }
}

/** Loads the file the page shows, or the directory it shows and that directory's README. */
async function loadContent(): Promise<void> {
  const projectId = props.projectId
  const refName = currentRef.value
  const path = currentPath.value
  const directory = currentDirectory.value
  const started = ++contentRequest
  const current = () => started === contentRequest
  file.value = null
  entries.value = null
  readme.value = null
  fileMode.value = 'preview'
  if (refName) {
    loadingContent.value = true
    try {
      if (path) {
        const loaded = await Kinotic.projectCode.findFile(projectId, refName, path)
        if (current()) {
          file.value = loaded
        }
      } else {
        const loaded = await Kinotic.projectCode.findEntries(projectId, refName, directory || null)
        const readmeEntry = loaded.find(each => each.type === RepositoryEntryType.FILE && README.test(each.name))
        if (current()) {
          entries.value = loaded
          loadingContent.value = false
        }
        if (readmeEntry) {
          const loadedReadme = await Kinotic.projectCode.findFile(projectId, refName, readmeEntry.path)
          if (current()) {
            readme.value = loadedReadme
          }
        }
      }
    } catch (err) {
      if (current()) {
        error.value = errorMessage(err, path ? 'The file could not be read' : 'The directory could not be read')
      }
    } finally {
      if (current()) {
        loadingContent.value = false
      }
    }
  } else {
    loadingContent.value = false
  }
}

/** Loads the latest commit that changed what the page shows, and how many commits did. */
async function loadSummary(): Promise<void> {
  const projectId = props.projectId
  const refName = currentRef.value
  const path = location.value || null
  const started = ++summaryRequest
  const current = () => started === summaryRequest
  latestCommit.value = null
  commitCount.value = 0
  if (refName) {
    loadingSummary.value = true
    try {
      const page = await Kinotic.projectCode.findCommits(projectId, refName, path, Pageable.create(0, 1))
      if (current()) {
        latestCommit.value = page.content?.[0] ?? null
        commitCount.value = page.totalElements ?? 0
      }
    } catch (err) {
      if (current()) {
        error.value = errorMessage(err, 'The commits could not be read')
      }
    } finally {
      if (current()) {
        loadingSummary.value = false
      }
    }
  }
}

/** Loads the next page of the commits that changed what the page shows. */
async function loadCommits(): Promise<void> {
  const projectId = props.projectId
  const refName = currentRef.value
  const path = location.value || null
  const list = commitList
  if (refName) {
    loadingCommits.value = true
    try {
      const page = await Kinotic.projectCode.findCommits(projectId, refName, path,
                                                         Pageable.create(Math.floor(commits.value.length / COMMIT_PAGE_SIZE), COMMIT_PAGE_SIZE))
      if (list === commitList) {
        commits.value = commits.value.concat(page.content ?? [])
        totalCommits.value = page.totalElements ?? commits.value.length
      }
    } catch (err) {
      if (list === commitList) {
        error.value = errorMessage(err, 'The commits could not be read')
      }
    } finally {
      if (list === commitList) {
        loadingCommits.value = false
      }
    }
  }
}

function reloadCommits(): void {
  commitList++
  commits.value = []
  totalCommits.value = 0
  loadingCommits.value = false
  if (view.value === 'history') {
    void loadCommits()
  }
}

watch(() => props.projectId, () => void loadProject(), { immediate: true })

watch(currentRef, () => void loadTree())

watch([currentRef, location], () => {
  error.value = null
  void loadContent()
  void loadSummary()
  reloadCommits()
  void reveal()
})

watch(view, reloadCommits)

// Esc leaves full screen, unless an overlay such as the ref picker's panel is open and takes the key itself.
// It is heard in the capture phase because a focused PrimeVue Select stops the key's propagation.
function exitFullScreen(event: KeyboardEvent): void {
  if (event.key === 'Escape' && fullScreen.value && !document.querySelector('.p-select-overlay')) {
    fullScreen.value = false
  }
}

watch(fullScreen, on => {
  document.body.style.overflow = on ? 'hidden' : ''
  if (on) {
    window.addEventListener('keydown', exitFullScreen, true)
  } else {
    window.removeEventListener('keydown', exitFullScreen, true)
  }
})

onBeforeUnmount(() => {
  document.body.style.overflow = ''
  window.removeEventListener('keydown', exitFullScreen, true)
})
</script>

<style scoped>
.crumb {
  border-radius: 4px;
  padding: 0 0.125rem;
  color: var(--p-primary-color);
  white-space: nowrap;
}

.crumb:hover {
  text-decoration: underline;
}

.icon-button {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 1.75rem;
  height: 1.75rem;
  border-radius: 6px;
  color: var(--p-surface-500);
  transition: background-color 0.15s, color 0.15s;
}

.icon-button:hover {
  background: var(--p-surface-100);
  color: var(--p-surface-900);
}

.avatar {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 1.5rem;
  height: 1.5rem;
  border-radius: 9999px;
  background: color-mix(in srgb, var(--p-primary-color) 16%, transparent);
  color: var(--p-primary-color);
  font-size: 0.625rem;
  font-weight: 700;
  letter-spacing: 0.02em;
}

.history-toggle {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  gap: 0.375rem;
  border-radius: 6px;
  padding: 0.25rem 0.625rem;
  font-size: 0.8125rem;
  color: var(--p-surface-700);
  transition: background-color 0.15s;
}

.history-toggle:hover,
.history-toggle-on {
  background: var(--p-surface-100);
}

.sha-button {
  display: inline-flex;
  align-items: center;
  gap: 0.375rem;
  padding: 0.25rem 0.5rem;
  font-size: 0.75rem;
  color: var(--p-surface-600);
  transition: background-color 0.15s;
}

.sha-button:hover {
  background: var(--p-surface-100);
  color: var(--p-primary-color);
}

.entry-row {
  display: flex;
  width: 100%;
  align-items: center;
  gap: 0.75rem;
  border-bottom: 1px solid var(--p-surface-200);
  padding: 0.5rem 1rem;
  text-align: left;
  font-size: 0.875rem;
  transition: background-color 0.15s;
}

.entry-row:last-child {
  border-bottom: 0;
}

.entry-row:not(:disabled):hover {
  background: var(--p-surface-50);
}

.entry-row:not(:disabled):hover span:first-of-type {
  color: var(--p-primary-color);
  text-decoration: underline;
}

.entry-row:disabled {
  cursor: default;
}

/* A name stays on one line, and the tree scrolls sideways for a deep one */
.code-tree :deep(.p-tree-node-label) {
  min-width: 0;
  white-space: nowrap;
  font-size: 0.8125rem;
}

.code-tree :deep(.p-tree-node-content) {
  cursor: pointer;
}

.ref-select :deep(.p-select-label) {
  padding-block: 0.3125rem;
}

.file-mode :deep(.p-togglebutton) {
  font-size: 0.75rem;
  padding: 0.25rem 0.625rem;
}
</style>

<!-- The page's mode is a class of the document's root, outside this component, so these rules are unscoped -->
<style>
.dark .code-page .icon-button:hover {
  background: var(--p-surface-800);
  color: var(--p-surface-0);
}

.dark .code-page .history-toggle {
  color: var(--p-surface-200);
}

.dark .code-page .history-toggle:hover,
.dark .code-page .history-toggle-on {
  background: var(--p-surface-800);
}

.dark .code-page .sha-button {
  color: var(--p-surface-300);
}

.dark .code-page .sha-button:hover {
  background: var(--p-surface-800);
}

.dark .code-page .entry-row {
  border-color: var(--p-surface-700);
}

.dark .code-page .entry-row:not(:disabled):hover {
  background: color-mix(in srgb, var(--p-surface-800) 50%, transparent);
}
</style>
