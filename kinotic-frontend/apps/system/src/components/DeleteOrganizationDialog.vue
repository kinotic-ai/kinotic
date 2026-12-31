<template>
  <DeleteConfirmDialog
    :visible="organization !== null"
    :name="organization?.name ?? ''"
    description="This permanently deletes the organization and everything kept for it: its members, its applications with their projects, users, tenants and stored data, and its sign-in providers."
    confirm-label="Delete organization"
    :loading="loading"
    :deleting="deleting"
    :removes="removes"
    :kept="kept"
    :note="note"
    @update:visible="close"
    @confirm="deleteOrganization"
  />
</template>

<script setup lang="ts">
import { markRaw, ref, watch } from 'vue'
import { useToast } from 'primevue/usetoast'
import { Building2, GitBranch, KeyRound, LayoutGrid, Users } from '@lucide/vue'
import { Kinotic, Pageable } from '@kinotic-ai/core'
import { createDebug, DeleteConfirmDialog, type DeleteImpactRow, ProjectsIcon, showErrorToast } from '@kinotic-ai/frontend-common'

/** The organization the dialog deletes: its id and the name the dialog shows. */
export interface OrganizationToDelete {
  id: string
  name: string
}

/**
 * Confirms deleting an organization, listing what the delete removes: its members, its applications
 * and their projects, and its sign-in data, and what it keeps: the projects' repositories on GitHub.
 * Confirming starts the server's delete job and emits started with the id of its run once the run
 * is recorded, or deleted when the organization is already gone.
 */
const props = defineProps<{
  /** The organization to delete; the dialog is open while this is set. */
  organization: OrganizationToDelete | null
}>()

const emit = defineEmits<{
  (e: 'started', organization: OrganizationToDelete, jobRunId: string): void
  (e: 'deleted', organization: OrganizationToDelete): void
  (e: 'close'): void
}>()

const debug = createDebug('delete-organization-dialog')
const toast = useToast()

/** How many applications are named in the impact. */
const APPLICATION_PAGE_SIZE = 100

const JOB_NOTE = 'The delete runs as a job, which opens under Jobs once it starts and stays there after the organization is gone. Deployments are torn down in the background.'

const loading = ref(false)
const deleting = ref(false)
const removes = ref<DeleteImpactRow[]>([])
const kept = ref<DeleteImpactRow[]>([])
const note = ref<string | undefined>()

watch(() => props.organization, loadImpact)

// each lookup takes the next number, so one that a newer lookup replaced changes nothing
let currentLookup = 0

function count(n: number, singular: string, plural = `${singular}s`): string {
  return `${n} ${n === 1 ? singular : plural}`
}

async function loadImpact(organization: OrganizationToDelete | null): Promise<void> {
  const lookup = ++currentLookup
  removes.value = []
  kept.value = []
  note.value = undefined
  if (!organization) {
    loading.value = false
    return
  }
  const organizationRow: DeleteImpactRow = { icon: markRaw(Building2), label: 'The organization', items: [organization.id] }
  // what the delete removes whatever the lookups below find
  const signInRow: DeleteImpactRow = { icon: markRaw(KeyRound), label: "Its sign-in providers, invitations, feature flags, alerts, GitHub link, deployment history and sites' DNS records" }
  loading.value = true
  try {
    const [applications, projectCount, memberCount] = await Promise.all([
      Kinotic.systemOrganizations.findApplications(organization.id, Pageable.create(0, APPLICATION_PAGE_SIZE)),
      Kinotic.systemOrganizations.findProjects(organization.id, Pageable.create(0, 1)).then(page => page.totalElements ?? 0),
      Kinotic.systemOrganizations.findMembers(organization.id, Pageable.create(0, 1)).then(page => page.totalElements ?? 0)
    ])
    if (lookup !== currentLookup) {
      return
    }
    const listed = applications.content ?? []
    const applicationCount = applications.totalElements ?? listed.length
    const memberRows: DeleteImpactRow[] = memberCount > 0
      ? [{ icon: markRaw(Users), label: `${count(memberCount, 'member')} with their sign-in methods and sessions` }]
      : []
    const applicationRows: DeleteImpactRow[] = applicationCount > 0
      ? [{ icon: markRaw(LayoutGrid), label: `${count(applicationCount, 'application')} with their users, tenants and stored data`,
           items: listed.map(application => application.name) }]
      : []
    const projectRows: DeleteImpactRow[] = projectCount > 0
      ? [{ icon: markRaw(ProjectsIcon), label: `${count(projectCount, 'project')} with their deployments and the repositories Kinotic hosts` }]
      : []
    removes.value = [organizationRow, ...memberRows, ...applicationRows, ...projectRows, signInRow]
    kept.value = projectCount > 0
      ? [{ icon: markRaw(GitBranch), label: "The projects' repositories on GitHub" }]
      : []
    note.value = applicationCount > listed.length
      ? `Only its first ${listed.length} applications are named here; every application is deleted. ${JOB_NOTE}`
      : JOB_NOTE
  } catch (error) {
    debug('Failed to look up what deleting %s affects: %O', organization.id, error)
    if (lookup === currentLookup) {
      removes.value = [organizationRow, signInRow]
      note.value = 'Could not look up its applications and members; they are still deleted with it.'
    }
  } finally {
    if (lookup === currentLookup) {
      loading.value = false
    }
  }
}

async function deleteOrganization(): Promise<void> {
  const organization = props.organization
  if (!organization) {
    return
  }
  deleting.value = true
  try {
    // resolves once the run is recorded, while the job executes
    const run = await Kinotic.systemOrganizations.startOrganizationDelete(organization.id)
    if (run?.id) {
      emit('started', organization, run.id)
    } else {
      toast.add({ severity: 'success', summary: 'Organization deleted', life: 4000 })
      emit('deleted', organization)
    }
  } catch (error) {
    showErrorToast(toast, 'Failed to start deleting the organization', error, { life: 8000 })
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
