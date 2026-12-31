<template>
  <DeleteConfirmDialog
    :visible="application !== null"
    :name="application?.name ?? ''"
    description="This permanently deletes the application and everything kept for it: its projects, users, tenants, sign-in providers, and entity definitions with the data stored under them."
    confirm-label="Delete application"
    :loading="loading"
    :deleting="deleting"
    :removes="removes"
    :kept="kept"
    :note="note"
    @update:visible="close"
    @confirm="deleteApplication"
  />
</template>

<script setup lang="ts">
import { markRaw, ref, watch } from 'vue'
import { useToast } from 'primevue/usetoast'
import { Building2, Database, KeyRound, LayoutGrid, Users } from '@lucide/vue'
import { Kinotic, Pageable } from '@kinotic-ai/core'
import type { Application } from '@kinotic-ai/management-api'
import { createDebug, DeleteConfirmDialog, type DeleteImpactRow, ProjectsIcon,
         showErrorToast } from '@kinotic-ai/frontend-common'
import { count, findProjectTeardown, teardownRows } from '@/util/deleteImpact'

/**
 * Confirms deleting an application, listing everything the delete removes: its projects and
 * everything their deployments run, its users and tenants, its sign-in data, and its entity
 * definitions with their data and named queries, and what it keeps, such as the projects'
 * repositories. Confirming starts the server's delete job, listed under Jobs, and emits started with
 * the id of its run once the run is recorded, or deleted when the application is already gone.
 */
const props = defineProps<{
  /** The application to delete; the dialog is open while this is set. */
  application: Application | null
}>()

const emit = defineEmits<{
  (e: 'started', application: Application, jobRunId: string): void
  (e: 'deleted', application: Application): void
  (e: 'close'): void
}>()

const debug = createDebug('delete-application-dialog')
const toast = useToast()

/** How many projects are looked up for the impact. */
const PROJECT_PAGE_SIZE = 200

const JOB_NOTE = 'The delete runs as a job, which opens under Jobs once it starts. Deployments are torn down in the background.'

const loading = ref(false)
const deleting = ref(false)
const removes = ref<DeleteImpactRow[]>([])
const kept = ref<DeleteImpactRow[]>([])
const note = ref<string | undefined>()

watch(() => props.application, loadImpact)

async function loadImpact(application: Application | null): Promise<void> {
  removes.value = []
  kept.value = []
  note.value = undefined
  if (!application) {
    return
  }
  const applicationRow: DeleteImpactRow = { icon: markRaw(LayoutGrid), label: 'The application', items: [application.id] }
  // what the delete removes whatever the lookups below find
  const signInRow: DeleteImpactRow = { icon: markRaw(KeyRound), label: 'Its sign-in providers, invitations and API clients' }
  loading.value = true
  try {
    const [page, entityCount, userCount, tenantCount] = await Promise.all([
      Kinotic.projects.findAllForApplication(application.id, Pageable.create(0, PROJECT_PAGE_SIZE)),
      Kinotic.entityDefinitions.countForApplication(application.id).catch(() => 0),
      Kinotic.members.findApplicationUsers(application.id, Pageable.create(0, 1)).then(users => users.totalElements ?? 0).catch(() => 0),
      Kinotic.tenants.countForApplication(application.id).catch(() => 0)
    ])
    const projects = page.content ?? []
    const projectCount = page.totalElements ?? projects.length
    const teardowns = await Promise.all(projects.map(findProjectTeardown))
    // the dialog may have moved on to another application while the lookups ran
    if (props.application?.id !== application.id) {
      return
    }

    const rows = teardownRows(teardowns)
    const projectRows: DeleteImpactRow[] = projectCount > 0
      ? [{ icon: markRaw(ProjectsIcon), label: count(projectCount, 'project'), items: projects.map(project => project.name) },
         ...rows.removes]
      : []
    const userRows: DeleteImpactRow[] = userCount > 0
      ? [{ icon: markRaw(Users), label: `${count(userCount, 'user')} with their sign-in methods and sessions` }]
      : []
    const tenantRows: DeleteImpactRow[] = tenantCount > 0
      ? [{ icon: markRaw(Building2), label: count(tenantCount, 'tenant') }]
      : []
    // its projects' migration history and named queries go whether or not it has entity definitions
    const dataRow: DeleteImpactRow = {
      icon: markRaw(Database),
      label: entityCount > 0
        ? `${count(entityCount, 'entity definition')} with all stored data, and its projects' migration history and named queries`
        : "Its projects' migration history and named queries"
    }
    removes.value = [applicationRow, ...projectRows, ...userRows, ...tenantRows, signInRow, dataRow]
    kept.value = rows.kept
    note.value = projectCount > projects.length
      ? `Only its first ${projects.length} projects are listed here; every project is deleted. ${JOB_NOTE}`
      : JOB_NOTE
  } catch (error) {
    debug('Failed to look up what deleting %s affects: %O', application.id, error)
    removes.value = [applicationRow, signInRow]
    note.value = 'Could not look up its projects; they are still deleted with it, as are its users, tenants and data.'
  } finally {
    loading.value = false
  }
}

async function deleteApplication(): Promise<void> {
  const application = props.application
  if (!application) {
    return
  }
  deleting.value = true
  try {
    // resolves once the run is recorded, while the job executes
    const run = await Kinotic.applications.startDelete(application.id)
    if (run?.id) {
      emit('started', application, run.id)
    } else {
      toast.add({ severity: 'success', summary: 'Application deleted', life: 4000 })
      emit('deleted', application)
    }
  } catch (error) {
    showErrorToast(toast, 'Failed to start deleting the application', error, { life: 8000 })
  } finally {
    deleting.value = false
  }
}

function close(): void {
  if (!deleting.value) {
    emit('close')
  }
}
</script>
