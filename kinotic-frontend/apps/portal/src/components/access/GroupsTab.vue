<template>
  <div class="flex flex-col gap-4 pt-4">
    <Message v-if="error" severity="error" :closable="false">{{ error }}</Message>

    <DashboardSection :icon="UsersRound" :tint="tint ?? TINTS.green" title="Groups" :count="loading ? undefined : groups.length"
                      :description="applicationId
                          ? 'Collect the application\'s users so one grant reaches all of them. Every user joins the default group when created, so its roles are what a new user starts with.'
                          : 'Collect members so one grant reaches all of them; a grant made to a group reaches whoever is in it at the time.'">
      <template #actions>
        <Button v-if="manages" label="New group" icon="pi pi-plus" size="small" @click="edit(null)" />
      </template>
      <div v-if="loading" class="flex flex-col gap-2 p-5">
        <Skeleton v-for="n in 2" :key="n" height="2.5rem" />
      </div>
      <EmptyChartCharacter v-else-if="groups.length === 0" class="py-6" title="No groups yet"
                           :hint="manages ? 'Create a group, add members to it, and grant it a role where they all need access.' : 'An administrator can create groups.'" />
      <DataTable v-else :value="groups">
        <Column header="Group" style="width: 40%">
          <template #body="{ data, index }">
            <span class="flex items-center gap-3">
              <InitialsTile :name="data.name" :index="index" />
              <span class="flex min-w-0 flex-col">
                <span class="flex items-center gap-2">
                  <span class="truncate text-sm text-surface-950 dark:text-surface-0">{{ data.name }}</span>
                  <Tag v-if="data.defaultGroup" value="Default" severity="secondary" />
                </span>
                <span v-if="data.description" class="truncate text-xs text-muted-color">{{ data.description }}</span>
              </span>
            </span>
          </template>
        </Column>
        <Column header="Created" style="width: 24%">
          <template #body="{ data }">{{ data.created ? formatDate(data.created) : '—' }}</template>
        </Column>
        <Column style="width: 36%">
          <template #body="{ data }">
            <div class="flex justify-end gap-1">
              <Button label="Members" icon="pi pi-users" size="small" severity="secondary" text @click="openMembers(data)" />
              <template v-if="manages">
                <Button label="Rename" icon="pi pi-pencil" size="small" severity="secondary" text @click="edit(data)" />
                <Button v-if="!data.defaultGroup" label="Delete" icon="pi pi-trash" size="small" severity="danger" text @click="confirmDelete(data)" />
              </template>
            </div>
          </template>
        </Column>
      </DataTable>
    </DashboardSection>

    <GroupDrawer v-model:visible="editorVisible" :group="editing" :application-id="applicationId" @saved="onSaved" />
    <GroupMembersDrawer v-model:visible="membersVisible" :group="opened" :application-id="applicationId" :can-manage="manages" :candidates="members"
                        :search-candidates="searchMembers" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Tag from 'primevue/tag'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import { UsersRound } from '@lucide/vue'
import type { Group } from '@kinotic-ai/management-api'
import { DashboardSection, DatetimeUtil, EmptyChartCharacter, InitialsTile, TINTS, showErrorToast } from '@kinotic-ai/frontend-common'
import { useAccess } from '@/composables/useAccess'
import GroupDrawer from './GroupDrawer.vue'
import GroupMembersDrawer from './GroupMembersDrawer.vue'
import { groupSourceOf } from './groupSource'
import { useSubjects } from './useSubjects'

/**
 * The groups of the organization, or of one application, with their members, and, for a member who manages
 * access, creating, renaming and deleting them. An application's default group is renamed but never deleted.
 */
const props = defineProps<{
  /** The application whose groups these are; left out for the organization's. */
  applicationId?: string
  /** Whether the member manages the application's access; the organization's is read here. */
  canManage?: boolean
  /** The section's tint; the organization's green when left out. */
  tint?: string
}>()

const emit = defineEmits<{
  /** A group was created, renamed or deleted. */
  (e: 'changed'): void
}>()

const toast = useToast()
const confirm = useConfirm()
const { canManageAccess } = useAccess()
const { members, load: loadSubjects, searchMembers } = useSubjects(() => props.applicationId ?? null)

const source = computed(() => groupSourceOf(props.applicationId))
const manages = computed(() => props.applicationId ? props.canManage === true : canManageAccess.value)

const groups = ref<Group[]>([])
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
    const found = await loadingFrom.findGroups()
    if (loadingFrom === source.value) {
      // an application's default group first, then the others by name
      groups.value = [...found].sort((a, b) => Number(b.defaultGroup) - Number(a.defaultGroup) || a.name.localeCompare(b.name))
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
    header: 'Delete group',
    message: `Delete ${group.name}? A group a grant still holds cannot be deleted; revoke those grants first.`,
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
