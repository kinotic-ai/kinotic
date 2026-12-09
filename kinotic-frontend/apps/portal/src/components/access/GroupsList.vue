<template>
  <div class="flex flex-col gap-4">
    <Message v-if="error" severity="error" :closable="false">{{ error }}</Message>

    <DashboardSection :icon="UsersRound" :tint="tint ?? TINTS.green" title="Groups" :count="loading ? undefined : groups.length"
                      :description="applicationId
                          ? 'Every member of a group holds the group\'s roles. Every user joins the default group when created, so its roles are what a new user starts with.'
                          : 'Every member of a group holds the group\'s roles, for as long as they are in it.'">
      <template #actions>
        <Button v-if="manages" label="New group" icon="pi pi-plus" size="small" @click="edit(null)" />
      </template>
      <div v-if="loading" class="flex flex-col gap-2 p-5">
        <Skeleton v-for="n in 2" :key="n" height="2.5rem" />
      </div>
      <EmptyChartCharacter v-else-if="groups.length === 0" class="py-6" title="No groups yet"
                           :hint="manages ? 'Create a group, give it roles and add its members.' : 'An administrator can create groups.'" />
      <DataTable v-else :value="groups" :table-style="{ tableLayout: 'fixed' }">
        <Column header="Group" style="width: 28%">
          <template #body="{ data, index }">
            <span class="flex min-w-0 items-center gap-3">
              <InitialsTile :name="data.name" :index="index" />
              <span class="flex min-w-0 flex-col">
                <span class="flex items-center gap-2">
                  <span class="truncate text-sm text-surface-950 dark:text-surface-0">{{ data.name }}</span>
                  <Tag v-if="data.defaultGroup" value="Default" severity="secondary" />
                </span>
                <span v-if="data.description" class="truncate text-xs text-muted-color" v-tooltip.top="data.description">{{ data.description }}</span>
              </span>
            </span>
          </template>
        </Column>
        <Column header="Roles" style="width: 36%">
          <template #body="{ data }">
            <span v-if="rolesOf(data).length > 0" class="flex flex-wrap gap-1">
              <TableChip v-for="roleId in rolesOf(data)" :key="roleId">{{ roleName(roleId) }}</TableChip>
            </span>
            <span v-else class="text-sm text-muted-color">None</span>
          </template>
        </Column>
        <Column header="Created" style="width: 12%">
          <template #body="{ data }">{{ data.created ? formatDate(data.created) : '—' }}</template>
        </Column>
        <Column style="width: 24%">
          <template #body="{ data }">
            <div class="flex justify-end gap-1">
              <Button label="Members" icon="pi pi-users" size="small" severity="secondary" text @click="openMembers(data)" />
              <template v-if="manages">
                <Button label="Edit" icon="pi pi-pencil" size="small" severity="secondary" text @click="edit(data)" />
                <Button v-if="!data.defaultGroup" label="Delete" icon="pi pi-trash" size="small" severity="danger" text @click="confirmDelete(data)" />
              </template>
            </div>
          </template>
        </Column>
      </DataTable>
    </DashboardSection>

    <GroupDrawer v-model:visible="editorVisible" :group="editing" :application-id="applicationId" :resource-label="resourceLabel" @saved="onSaved" />
    <GroupMembersDrawer v-model:visible="membersVisible" :group="opened" :application-id="applicationId" :can-manage="manages" :candidates="members"
                        :search-candidates="searchMembers" />
    <ConfirmDialog :group="confirmGroup" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, useId, watch } from 'vue'
import Button from 'primevue/button'
import ConfirmDialog from 'primevue/confirmdialog'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Tag from 'primevue/tag'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import { UsersRound } from '@lucide/vue'
import { type Grant, type Group, type Resource, type RoleDefinition, SubjectType } from '@kinotic-ai/management-api'
import { DashboardSection, DatetimeUtil, EmptyChartCharacter, InitialsTile, TINTS, TableChip, showErrorToast, typeLabel } from '@kinotic-ai/frontend-common'
import { useManagesAccess } from '@/composables/useAccess'
import GroupDrawer from './GroupDrawer.vue'
import GroupMembersDrawer from './GroupMembersDrawer.vue'
import { groupSourceOf } from './groupSource'
import { roleSourceOf } from './roleSource'
import { useSubjects } from './useSubjects'

/**
 * The groups of the organization, or of one application, each with the roles it holds across the application or
 * the organization and its members, and, for a member who manages access, creating, editing and deleting them. An
 * application's default group is edited but never deleted.
 */
const props = withDefaults(defineProps<{
  /** The application whose groups these are; left out for the organization's. */
  applicationId?: string
  /** The section's tint; the organization's green when left out. */
  tint?: string
  /** How a resource a group was granted a role on is named; by its type and id when left out. */
  resourceLabel?: (resource: Resource) => string
}>(), {
  resourceLabel: (resource: Resource) => `${typeLabel(resource.type)} ${resource.id}`
})

const emit = defineEmits<{
  /** A group, or the roles one holds, was created, changed or deleted. */
  (e: 'changed'): void
}>()

const toast = useToast()
const confirm = useConfirm()
// the dialog this list hosts answers its own confirmations only, whatever else on the page hosts one
const confirmGroup = useId()
const { members, load: loadSubjects, searchMembers } = useSubjects(() => props.applicationId ?? null)

const source = computed(() => groupSourceOf(props.applicationId))
const manages = useManagesAccess(() => props.applicationId)

const groups = ref<Group[]>([])
const roles = ref<RoleDefinition[]>([])
// the grants made to groups across the application, or on the organization
const grants = ref<Grant[]>([])
const loading = ref(true)
const error = ref<string | null>(null)
const editorVisible = ref(false)
const editing = ref<Group | null>(null)
const membersVisible = ref(false)
const opened = ref<Group | null>(null)

const formatDate = DatetimeUtil.formatLocaleDate

// the page is kept when the header switches the application in place
watch(() => props.applicationId, async () => {
  await load()
  try {
    await loadSubjects()
  } catch (err) {
    showErrorToast(toast, 'Failed to load who can be added to a group', err, { life: 8000 })
  }
}, { immediate: true })

async function load(): Promise<void> {
  const loadingFrom = source.value
  loading.value = true
  error.value = null
  try {
    const roleSource = roleSourceOf(props.applicationId)
    const [found, defined, made] = await Promise.all([loadingFrom.findGroups(), roleSource.findRoles(), roleSource.findHomeGrants()])
    if (loadingFrom === source.value) {
      // an application's default group first, then the others by name
      groups.value = [...found].sort((a, b) => Number(b.defaultGroup) - Number(a.defaultGroup) || a.name.localeCompare(b.name))
      roles.value = defined
      grants.value = made.filter(grant => grant.subject.type === SubjectType.GROUP)
    }
  } catch (err) {
    if (loadingFrom === source.value) {
      error.value = err instanceof Error ? err.message : String(err)
    }
  } finally {
    if (loadingFrom === source.value) {
      loading.value = false
    }
  }
}

function rolesOf(group: Group): string[] {
  return grants.value.filter(grant => grant.subject.id === group.id).map(grant => grant.roleId)
}

function roleName(roleId: string): string {
  return roles.value.find(role => role.id === roleId)?.name ?? roleId
}

async function onSaved(): Promise<void> {
  emit('changed')
  await load()
}

function edit(group: Group | null): void {
  editing.value = group
  editorVisible.value = true
}

function openMembers(group: Group): void {
  opened.value = group
  membersVisible.value = true
}

function confirmDelete(group: Group): void {
  confirm.require({
    group: confirmGroup,
    header: 'Delete group',
    message: `Delete ${group.name}? A group that still holds a role cannot be deleted; untick its roles in Edit first.`,
    icon: 'pi pi-exclamation-triangle',
    acceptProps: { label: 'Delete', severity: 'danger' },
    rejectProps: { label: 'Keep', severity: 'secondary', outlined: true },
    accept: () => deleteGroup(group)
  })
}

async function deleteGroup(group: Group): Promise<void> {
  try {
    await source.value.deleteGroup(group.id!)
    groups.value = groups.value.filter(listed => listed.id !== group.id)
    emit('changed')
    toast.add({ severity: 'success', summary: 'Group deleted', life: 4000 })
  } catch (err) {
    showErrorToast(toast, 'Failed to delete group', err, { life: 8000 })
  }
}
</script>
