<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { InitialsTile, showErrorToast, TimePill } from '@kinotic-ai/frontend-common'
import { useToast } from 'primevue/usetoast'
import { CrudTable, SteppingDrawer, useSteppingDrawer } from '@kinotic-ai/frontend-common'
import ProjectOverview from '@/pages/ProjectOverview.vue'
import NewProjectSidebar from '@/components/NewProjectSidebar.vue'
import DeleteProjectDialog from '@/components/DeleteProjectDialog.vue'
import type { IDataSource, IterablePage, Pageable } from '@kinotic-ai/core'
import { Kinotic } from '@kinotic-ai/core'
import { Project, RepositoryConnectionStatus } from '@kinotic-ai/management-api'
import type { CrudHeader } from '@kinotic-ai/frontend-common'
import { createDebug } from '@kinotic-ai/frontend-common'

const debug = createDebug('project-list');

const props = defineProps<{
  applicationId: string
}>()

const route = useRoute()
const router = useRouter()
const toast = useToast()

const crudTable = ref<InstanceType<typeof CrudTable>>()

const searchText = ref<string>('')
const showProjectSidebar = ref(false)
const isInitialized = ref(false)

const projectTableHeaders: CrudHeader[] = [
  { field: 'name', header: 'Project Name', sortable: true, width: '19%' },
  { field: 'repoConnectionStatus', header: 'Repository', sortable: false, width: '17%', optional: true },
  { field: 'sourceOfTruth', header: 'Source of Truth', sortable: true, width: '15%', optional: true },
  { field: 'description', header: 'Description', sortable: false, width: '21%', optional: true },
  { field: 'created', header: 'Created', sortable: false, width: '14%', optional: true },
  { field: 'updated', header: 'Updated', sortable: false, width: '14%', optional: true }
]

// Ids of projects whose repository initialization is currently being retried,
// to drive the per-row Retry button's loading state.
const retryingIds = ref<string[]>([])

const RepoStatus = RepositoryConnectionStatus

onMounted(() => {
  searchText.value = (route.query['search-project'] as string) || ''
  isInitialized.value = true
  handleOpenNewProjectQuery()
})

/**
 * Opens the new-project sidebar when the page is reached with `?openNewProject=1`: after a
 * GitHub link started from that sidebar (`GitHubInstallCallback` redirects back here), and
 * straight after creating an application, so the user carries on to its first project.
 */
function handleOpenNewProjectQuery(): void {
  if (route.query.openNewProject === '1') {
    showProjectSidebar.value = true
    const cleaned = { ...route.query }
    delete cleaned.openNewProject
    router.replace({ query: cleaned }).catch(() => {})
  }
}

watch(() => route.query['search-project'] as string, (newVal) => {
  if (isInitialized.value) {
    searchText.value = newVal || ''
    refreshTable()
  }
})

watch(() => props.applicationId, () => {
  refreshTable()
})

const dataSource = computed<IDataSource<Project>>(() => ({
  findAll: async (pageable: Pageable): Promise<IterablePage<Project>> => {
    return Kinotic.projects.findAllForApplication(props.applicationId, pageable)
  },
  search: async (_searchText: string, pageable: Pageable): Promise<IterablePage<Project>> => {
    const search = `applicationId:${props.applicationId} && ${searchText.value}`
    return Kinotic.projects.search(search, pageable)
  }
}))

function refreshTable(): void {
  crudTable.value?.find?.()
}

function updateRouteQuery(newSearch: string) {
  searchText.value = newSearch
  const newQuery = { ...route.query }

  if (newSearch) {
    newQuery['search-project'] = newSearch
  } else {
    delete newQuery['search-project']
  }

  router.replace({ query: newQuery }).catch(() => {})
  refreshTable()
}

function onAddProject(): void {
  showProjectSidebar.value = true
}

function onProjectSidebarClose(): void {
  showProjectSidebar.value = false
}

async function onProjectSubmit(): Promise<void> {
  try {
    refreshTable()
  } catch (error) {
    debug('Refresh after project creation failed: %O', error)
    showErrorToast(toast, 'Failed to refresh project list', error)
  } finally {
    showProjectSidebar.value = false
  }
}

const projectToDelete = ref<Project | null>(null)

// A failed delete leaves the project marked as being deleted, so its row reloads to show it
function onDeleteDialogClose(): void {
  projectToDelete.value = null
  refreshTable()
}

function onProjectDeleted(deleted: Project): void {
  projectToDelete.value = null
  if (deleted.id) {
    crudTable.value?.removeRow(deleted.id)
  }
  refreshTable()
}

function projectPath(projectId: string): string {
  return `/application/${encodeURIComponent(props.applicationId)}/project/${encodeURIComponent(projectId)}`
}

const shownProjects = computed(() => (crudTable.value?.items ?? []) as Project[])
const { selected: selectedProject, visible: drawerVisible, position, open: openProject, step: stepProject,
        highlighted: highlightedProject, hover: hoverProject } =
    useSteppingDrawer(shownProjects, project => project.id)

function isRetrying(id: string | null): boolean {
  return id != null && retryingIds.value.includes(id)
}

/**
 * Re-runs repository initialization for a project left INITIALIZATION_FAILED
 * at create time, then refreshes the list so the updated status shows.
 */
async function retryRepoInit(project: Project): Promise<void> {
  if (!project.id) return
  retryingIds.value = [...retryingIds.value, project.id]
  try {
    await Kinotic.projects.retryRepoInitialization(project.id)
    toast.add({
      severity: 'success',
      summary: 'Repository initialized',
      detail: `Initialization succeeded for ${project.name}.`,
      life: 3000
    })
    refreshTable()
  } catch (error) {
    debug('Retry repo initialization failed for %s: %O', project.id, error)
    showErrorToast(toast, 'Retry failed', error, { fallback: `Repository initialization failed again for ${project.name}.` })
  } finally {
    retryingIds.value = retryingIds.value.filter(id => id !== project.id)
  }
}
</script>

<template>
  <div class="flex flex-1 flex-col">
    <CrudTable
      ref="crudTable"
      :data-source="dataSource"
      :headers="projectTableHeaders"
      :singleExpand="false"
      :search="searchText"
      @update:search="updateRouteQuery"
      @add-item="onAddProject"
      @delete-item="projectToDelete = $event"
      :selected-id="highlightedProject?.id"
      @row-hover="row => hoverProject(row as Project)"
      @onRowClick="row => openProject(row as Project)"
      createNewButtonText="New Project"
      emptyStateText="No projects yet"
      :isShowDelete="true"
      :isShowAddNew="true"
      class="!text-sm"
    >
      <template #item.name="{ item, index }">
        <span class="flex min-w-0 items-center gap-2.5">
          <InitialsTile :name="item.name || item.id" :index="index" />
          <span class="truncate" v-tooltip.top="item.name">{{ item.name }}</span>
          <Tag v-if="item.deleting" value="Deleting" severity="warn" class="shrink-0"
               v-tooltip.top="'Being deleted: it takes no changes. If the delete failed, its run under Jobs shows why; delete it again to finish.'" />
        </span>
      </template>
      <template #item.id="{ item }">
        <span>{{ item.id }}</span>
      </template>
      <template #item.repoConnectionStatus="{ item }">
        <div
          v-if="item.repoConnectionStatus === RepoStatus.INITIALIZATION_FAILED"
          class="flex items-center gap-2"
        >
          <Tag value="Init failed" severity="danger" />
          <Button
            label="Retry"
            size="small"
            :loading="isRetrying(item.id)"
            @click.stop="retryRepoInit(item)"
          />
        </div>
        <Tag
          v-else-if="item.repoConnectionStatus === RepoStatus.DISCONNECTED"
          value="Not connected"
          severity="danger"
        />
        <Tag v-else value="Connected" severity="success" />
      </template>
      <template #item.updated="{ item }">
        <TimePill :date="item.updated" />
      </template>
      <template #item.created="{ item }">
        <TimePill :date="item.created" />
      </template>
    </CrudTable>

    <!-- The picked project opens beside the list; the arrows step through the rows the table shows -->
    <SteppingDrawer v-model:visible="drawerVisible" :position="position" :total="shownProjects.length"
                    :expand-to="selectedProject?.id ? projectPath(selectedProject.id) : undefined"
                    expand-label="Open the project" @step="stepProject">
      <template #title>
        <span v-if="selectedProject" class="truncate text-sm font-medium text-surface-950 dark:text-surface-0">{{ selectedProject.name }}</span>
      </template>
      <ProjectOverview v-if="selectedProject?.id" :key="selectedProject.id" :application-id="applicationId" :project-id="selectedProject.id" />
    </SteppingDrawer>

    <DeleteProjectDialog
      :project="projectToDelete"
      @deleted="onProjectDeleted"
      @close="onDeleteDialogClose"
    />

    <NewProjectSidebar
      :visible="showProjectSidebar"
      @close="onProjectSidebarClose"
      @submit="onProjectSubmit"
    />
  </div>
</template>
