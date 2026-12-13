<template>
  <div class="flex flex-col">
    <PageHeader title="Code"
                description="The project's repository as Kinotic hosts it: its files at any branch, tag or commit, and the commits that changed them.">
      <template v-if="currentRef" #actions>
        <Select :model-value="currentRef" :options="refGroups" option-group-label="label" option-group-children="refs"
                option-label="label" option-value="name" filter class="w-64" aria-label="Branch, tag or commit"
                @update:model-value="open($event, null)">
          <template #value>
            <span class="flex items-center gap-2">
              <GitBranch :size="14" :stroke-width="1.75" aria-hidden="true" />
              <span class="truncate font-mono text-sm">{{ refLabel(currentRef) }}</span>
            </span>
          </template>
        </Select>
      </template>
    </PageHeader>

    <Message v-if="error" severity="error" :closable="false" class="mb-4">{{ error }}</Message>

    <div v-if="loading" class="p-6 text-sm text-muted-color">Loading repository…</div>

    <EmptyChartCharacter v-else-if="project && project.repoHost !== RepoHostType.GITEA"
                         class="rounded-xl border border-dashed border-surface-300 py-14 dark:border-surface-700"
                         :title="`This project's code is on ${repoHostName}`"
                         hint="Open the repository from the project's overview to browse it there." />

    <EmptyChartCharacter v-else-if="project && !currentRef"
                         class="rounded-xl border border-dashed border-surface-300 py-14 dark:border-surface-700"
                         title="No commits yet" hint="The repository's files appear here with its first commit." />

    <div v-else-if="project && currentRef" class="grid items-start gap-4 lg:grid-cols-[18rem_minmax(0,1fr)]">
      <section :class="[cardClass, 'max-h-[calc(100vh-14rem)] overflow-auto']">
        <Tree :value="nodes" v-model:expanded-keys="expandedKeys" :selection-keys="selectionKeys" selection-mode="single"
              :loading="loadingTree" loading-mode="icon" class="code-tree border-0 bg-transparent p-2 text-sm"
              @node-expand="loadChildren" @node-select="select">
          <template #empty><span class="px-2 text-sm text-muted-color">The repository holds no files here.</span></template>
        </Tree>
      </section>

      <section :class="[cardClass, 'flex max-h-[calc(100vh-14rem)] min-w-0 flex-col']">
        <div class="flex items-center justify-between gap-3 border-b border-surface-200 px-4 py-2.5 dark:border-surface-700">
          <span class="flex min-w-0 items-center gap-2 text-sm text-surface-700 dark:text-surface-200">
            <FileCode :size="15" :stroke-width="1.75" class="shrink-0 text-surface-500" aria-hidden="true" />
            <span class="truncate font-mono">{{ currentPath ?? project.repoFullName }}</span>
          </span>
          <SelectButton v-model="view" :options="VIEWS" :allow-empty="false" size="small" />
        </div>

        <div class="min-h-0 flex-1 overflow-auto">
          <template v-if="view === 'History'">
            <div v-if="loadingCommits && commits.length === 0" class="px-5 py-10 text-center text-sm text-muted-color">Loading commits…</div>
            <ul v-else class="divide-y divide-surface-200 dark:divide-surface-700">
              <li v-for="commit in commits" :key="commit.sha">
                <button type="button" class="flex w-full items-center gap-4 px-4 py-3 text-left transition-colors hover:bg-surface-100 dark:hover:bg-surface-800/70"
                        v-tooltip.top="'Browse the repository at this commit'" @click="open(commit.sha, currentPath)">
                  <span class="min-w-0 flex-1">
                    <span class="block truncate text-sm font-medium text-surface-950 dark:text-surface-0">{{ subject(commit.message) }}</span>
                    <span class="block truncate text-xs text-muted-color">{{ commit.authorName }} · {{ DatetimeUtil.formatRelativeDate(commit.authored) }}</span>
                  </span>
                  <span class="shrink-0 font-mono text-xs text-surface-600 dark:text-surface-300">{{ shortSha(commit.sha) }}</span>
                </button>
              </li>
            </ul>
            <div v-if="commits.length < totalCommits" class="border-t border-surface-200 px-4 py-3 text-center dark:border-surface-700">
              <Button label="Load more" severity="secondary" outlined size="small" :loading="loadingCommits" @click="loadCommits" />
            </div>
          </template>
          <div v-else-if="loadingFile" class="px-5 py-10 text-center text-sm text-muted-color">Loading file…</div>
          <CodeFileView v-else-if="file" :file="file" />
          <div v-else-if="currentPath" class="px-5 py-10 text-center text-sm text-muted-color">
            The repository has no file at this path at {{ refLabel(currentRef) }}.
          </div>
          <div v-else class="px-5 py-10 text-center text-sm text-muted-color">Select a file to read it.</div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Select from 'primevue/select'
import SelectButton from 'primevue/selectbutton'
import Tree from 'primevue/tree'
import type { TreeNode } from 'primevue/treenode'
import { FileCode, GitBranch } from '@lucide/vue'
import { Kinotic, Pageable } from '@kinotic-ai/core'
import { type Project, RepoHostType, type RepositoryCommit, type RepositoryEntry, RepositoryEntryType, type RepositoryFile,
         type RepositoryRef, RepositoryRefType } from '@kinotic-ai/management-api'
import { DatetimeUtil, EmptyChartCharacter, errorMessage, PageHeader, shortSha } from '@kinotic-ai/frontend-common'
import CodeFileView from '@/components/CodeFileView.vue'

/**
 * A read-only browser of the repository Kinotic hosts for a project: the tree of its files at a
 * branch, tag or commit, the text of the file selected in it, and the commits that changed that
 * file or, with none selected, the repository. The ref and the file are the page's {@code ref} and
 * {@code path} query parameters, so a link to the page opens the same file.
 */
const props = defineProps<{
  applicationId: string
  projectId: string
}>()

const VIEWS = ['Code', 'History']
const COMMIT_PAGE_SIZE = 25

const cardClass = 'rounded-xl border border-surface-200 bg-surface-0 dark:border-surface-700 dark:bg-surface-800/30'

const ENTRY_ICONS: Record<RepositoryEntryType, string> = {
  [RepositoryEntryType.DIRECTORY]: 'pi pi-folder',
  [RepositoryEntryType.FILE]: 'pi pi-file',
  [RepositoryEntryType.SYMLINK]: 'pi pi-link',
  [RepositoryEntryType.SUBMODULE]: 'pi pi-box'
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
const loadingFile = ref(false)

const view = ref(VIEWS[0])
const commits = ref<RepositoryCommit[]>([])
const totalCommits = ref(0)
const loadingCommits = ref(false)
// Counts the lists of commits the page has started, so a page of commits that arrives for an earlier list is dropped
let commitList = 0
// Counts the file reads the page has started, so a file that arrives for an earlier selection is dropped
let fileRequest = 0

const repoHostName = computed(() => project.value?.repoHost === RepoHostType.GITHUB ? 'GitHub' : 'another host')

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

/** The path of the file the page shows, or null with none selected. */
const currentPath = computed<string | null>(() => {
  const named = route.query.path
  return typeof named === 'string' && named ? named : null
})

const selectionKeys = computed(() => currentPath.value ? { [currentPath.value]: true } : {})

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

/** Shows the given file, or none, of the repository as it is at the given ref. */
function open(refName: string, path: string | null): void {
  void router.push({ query: path ? { ref: refName, path } : { ref: refName } })
}

// A directory's name opens or closes it, as its toggle does; the selection stays on the open file
function select(node: TreeNode): void {
  if (node.leaf) {
    open(currentRef.value ?? '', node.key)
  } else if (expandedKeys.value[node.key]) {
    const { [node.key]: _closed, ...rest } = expandedKeys.value
    expandedKeys.value = rest
  } else {
    expandedKeys.value = { ...expandedKeys.value, [node.key]: true }
    void loadChildren(node)
  }
}

function toNode(entry: RepositoryEntry): TreeNode {
  const directory = entry.type === RepositoryEntryType.DIRECTORY
  return {
    key: entry.path,
    label: entry.name,
    icon: ENTRY_ICONS[entry.type],
    leaf: !directory,
    // a link or a submodule has no text of its own
    selectable: directory || entry.type === RepositoryEntryType.FILE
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
      const entries = await Kinotic.projectCode.findEntries(props.projectId, refName, node.key)
      node.children = entries.map(toNode)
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

// Opens every directory above the given file, so a file opened from a link is shown where it is in the tree
async function reveal(path: string): Promise<void> {
  const segments = path.split('/')
  const started = tree
  // a tree the page replaced while a directory loaded is left to its own reveal
  for (let depth = 1; depth < segments.length && started === tree; depth++) {
    const directory = findNode(segments.slice(0, depth).join('/'))
    if (!directory) {
      break
    }
    await loadChildren(directory)
    if (started === tree) {
      expandedKeys.value[directory.key] = true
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
      const entries = await Kinotic.projectCode.findEntries(projectId, refName, null)
      if (current()) {
        nodes.value = entries.map(toNode)
        if (currentPath.value) {
          await reveal(currentPath.value)
        }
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

async function loadFile(): Promise<void> {
  const projectId = props.projectId
  const refName = currentRef.value
  const path = currentPath.value
  const started = ++fileRequest
  const current = () => started === fileRequest
  file.value = null
  if (refName && path) {
    loadingFile.value = true
    try {
      const loaded = await Kinotic.projectCode.findFile(projectId, refName, path)
      if (current()) {
        file.value = loaded
      }
    } catch (err) {
      if (current()) {
        error.value = errorMessage(err, 'The file could not be read')
      }
    } finally {
      if (current()) {
        loadingFile.value = false
      }
    }
  } else {
    loadingFile.value = false
  }
}

/** Loads the next page of the commits that changed the selected file, or the repository with none selected. */
async function loadCommits(): Promise<void> {
  const projectId = props.projectId
  const refName = currentRef.value
  const path = currentPath.value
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
  if (view.value === 'History') {
    void loadCommits()
  }
}

watch(() => props.projectId, () => void loadProject(), { immediate: true })

watch(currentRef, () => void loadTree())

watch([currentRef, currentPath], () => {
  error.value = null
  void loadFile()
  reloadCommits()
  if (currentPath.value) {
    void reveal(currentPath.value)
  }
})

watch(view, reloadCommits)
</script>

<style scoped>
/* A file's name stays on one line, and the tree scrolls sideways for a deep one */
.code-tree :deep(.p-tree-node-label) {
  white-space: nowrap;
  font-family: var(--font-mono, ui-monospace, monospace);
  font-size: 0.8125rem;
}
</style>
