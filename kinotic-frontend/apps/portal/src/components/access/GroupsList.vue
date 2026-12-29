<template>
  <CrudTable ref="crudTable" :headers="HEADERS" :data-source="dataSource" :search="tableSearch" create-new-button-text="New group"
             empty-state-text="No groups yet" :is-show-add-new="manages" :row-actions="rowActions" :selected-id="highlightedGroup?.id"
             @update:search="tableSearch = $event" @row-hover="row => hoverGroup(row as GroupRow)"
             @on-row-click="row => openGroup(row as GroupRow)" @add-item="openEditor(null)">
    <template #item.name="{ item, index }">
      <span class="flex min-w-0 items-center gap-2.5">
        <InitialsTile :name="item.name" :index="index" />
        <span class="truncate" v-tooltip.top="item.name">{{ item.name }}</span>
        <Tag v-if="item.defaultGroup" value="Default" severity="secondary" class="shrink-0" />
      </span>
    </template>
    <template #item.description="{ item }">
      <span class="block truncate font-sans" v-tooltip.top="item.description">{{ item.description || '—' }}</span>
    </template>
    <template #item.roles="{ item }">
      <span v-if="item.roles.length > 0" class="flex flex-wrap gap-1">
        <TableChip v-for="role in item.roles" :key="role">{{ role }}</TableChip>
      </span>
      <span v-else class="font-sans text-muted-color">None</span>
    </template>
    <template #item.created="{ item }">
      <TimePill :date="item.created" />
    </template>
  </CrudTable>

  <!-- The picked group opens beside the list; the arrows step through the rows the table shows -->
  <SteppingDrawer v-model:visible="drawerVisible" :position="position" :total="shownGroups.length" @step="stepGroup">
    <template #title>
      <span v-if="shownGroup" class="truncate text-sm font-medium text-surface-950 dark:text-surface-0">{{ shownGroup.name }}</span>
    </template>
    <!-- the key reads the group again once its editor changed it -->
    <GroupDetail v-if="shownGroup" :key="detailVersion" :group="shownGroup.group" :application-id="applicationId" :tint="cardTint"
                 :index="Math.max(position - 1, 0)" :can-manage="manages" :resource-label="resourceLabel" @edit="openEditor(shownGroup.group)" />
  </SteppingDrawer>

  <GroupDrawer v-model:visible="editorVisible" :group="editing" :application-id="applicationId" :tint="cardTint" :resource-label="resourceLabel"
               :candidates="candidates" @created="onCreated" @saved="onSaved" @members-changed="detailVersion++" />
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { MenuItem } from 'primevue/menuitem'
import Tag from 'primevue/tag'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import { type Group, type Resource, SubjectType } from '@kinotic-ai/management-api'
import { type CrudHeader, CrudTable, type DescriptiveIdentifiable, InitialsTile, SteppingDrawer, TINTS, TableChip, TimePill,
         isAuthorizationError, listPageLoader, showErrorToast, typeLabel, useCrudTablePage, useSteppingDrawer } from '@kinotic-ai/frontend-common'
import type { SubjectSource } from '@kinotic-ai/frontend-common/management'
import { useManagesAccess } from '@/composables/useAccess'
import GroupDetail from './GroupDetail.vue'
import GroupDrawer from './GroupDrawer.vue'
import { groupSourceOf } from './groupSource'
import { roleSourceOf } from './roleSource'
import { useSubjects } from './useSubjects'

/** A group as the table lists it: the group, and the names of the roles it holds across the application, or on the organization. */
interface GroupRow extends DescriptiveIdentifiable {
  id: string
  name: string
  description: string
  defaultGroup: boolean
  created: string | null
  roles: string[]
  group: Group
}

/**
 * The groups of the organization, or of one application, each with the roles it holds. A group's row opens the
 * group beside the list, showing its roles and its members, and a member who manages access creates, edits and
 * deletes groups, a group's name, description, roles and members all in its editor. An application's default
 * group is edited but never deleted.
 */
const props = withDefaults(defineProps<{
  /** The application whose groups these are; left out for the organization's. */
  applicationId?: string
  /** The tint of a group's cards; the organization's green when left out. */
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

const HEADERS: CrudHeader[] = [
  { field: 'name', header: 'Group', sortable: false, width: '26%' },
  { field: 'description', header: 'Description', sortable: false, width: '28%', optional: true },
  { field: 'roles', header: 'Roles', sortable: false, width: '30%' },
  { field: 'created', header: 'Created', sortable: false, width: '16%', optional: true }
]

const toast = useToast()
const confirm = useConfirm()
const { members, loading: subjectsLoading, load: loadSubjects, searchMembers } = useSubjects(() => props.applicationId ?? null)
const manages = useManagesAccess(() => props.applicationId)

const { tableSearch, dataSource, refreshTable, restartTable, shownRows, removeRow } =
    useCrudTablePage(listPageLoader(fetchRows, row => [row.name, row.description, ...row.roles]))
const shownGroups = computed(() => shownRows.value as GroupRow[])
const { selected: selectedGroup, visible: drawerVisible, position, open: openGroup, step: stepGroup,
        highlighted: highlightedGroup, hover: hoverGroup } = useSteppingDrawer(shownGroups, group => group.id)
// the row as the table holds it now, so a group edited while its drawer is open shows as saved
const shownGroup = computed(() => shownGroups.value.find(row => row.id === selectedGroup.value?.id) ?? selectedGroup.value)

const cardTint = computed(() => props.tint ?? TINTS.green)
// who a group's editor can add to it
const candidates = computed<SubjectSource>(() => ({ label: 'Members', options: members.value, loading: subjectsLoading.value, search: searchMembers }))

const editorVisible = ref(false)
// the group the editor shows, or null for a new one
const editing = ref<Group | null>(null)
// counts the changes an editor made to a group, each of which has the open group read again
const detailVersion = ref(0)

// the page is kept when the header switches the application in place
watch(() => props.applicationId, async () => {
  drawerVisible.value = false
  restartTable()
  try {
    await loadSubjects()
  } catch (err) {
    showErrorToast(toast, 'Failed to load who can be added to a group', err, { life: 8000 })
  }
}, { immediate: true })

async function fetchRows(): Promise<GroupRow[]> {
  const roleSource = roleSourceOf(props.applicationId)
  try {
    const [found, defined, made] = await Promise.all([groupSourceOf(props.applicationId).findGroups(), roleSource.findRoles(), roleSource.findHomeGrants()])
    // an application's default group first, then the others by name
    return [...found].sort((a, b) => Number(b.defaultGroup) - Number(a.defaultGroup) || a.name.localeCompare(b.name))
        .map(group => rowOf(group, made.filter(grant => grant.subject.type === SubjectType.GROUP && grant.subject.id === group.id)
            .map(grant => defined.find(role => role.id === grant.roleId)?.name ?? grant.roleId)))
  } catch (err) {
    // a refusal is shown by the table in place of its rows
    if (!isAuthorizationError(err)) {
      showErrorToast(toast, 'Failed to load the groups', err, { life: 8000 })
    }
    throw err
  }
}

function rowOf(group: Group, roles: string[]): GroupRow {
  return { id: group.id!, name: group.name, description: group.description ?? '', defaultGroup: group.defaultGroup, created: group.created, roles, group }
}

function rowActions(item: GroupRow): MenuItem[] {
  const actions: MenuItem[] = []
  if (manages.value) {
    actions.push({ label: 'Edit group', icon: 'pi pi-pencil', command: () => openEditor(item.group) })
    if (!item.defaultGroup) {
      actions.push({ label: 'Delete group', icon: 'pi pi-trash', command: () => confirmDelete(item) })
    }
  }
  return actions
}

function onChanged(): void {
  emit('changed')
  refreshTable()
}

function openEditor(group: Group | null): void {
  editing.value = group
  editorVisible.value = true
}

function onSaved(): void {
  onChanged()
  detailVersion.value++
}

function onCreated(group: Group): void {
  onChanged()
  // the new group opens beside the list, where the table's row replaces this one once it is read again
  openGroup(rowOf(group, []))
}

function confirmDelete(group: GroupRow): void {
  confirm.require({
    header: 'Delete group',
    message: `Delete ${group.name}? A group that still holds a role cannot be deleted; remove its roles first.`,
    icon: 'pi pi-exclamation-triangle',
    acceptProps: { label: 'Delete', severity: 'danger' },
    rejectProps: { label: 'Keep', severity: 'secondary', outlined: true },
    accept: () => deleteGroup(group)
  })
}

async function deleteGroup(group: GroupRow): Promise<void> {
  try {
    await groupSourceOf(props.applicationId).deleteGroup(group.id)
    removeRow(group.id)
    if (selectedGroup.value?.id === group.id) {
      drawerVisible.value = false
    }
    emit('changed')
    toast.add({ severity: 'success', summary: 'Group deleted', life: 4000 })
  } catch (err) {
    showErrorToast(toast, 'Failed to delete group', err, { life: 8000 })
  }
}
</script>
