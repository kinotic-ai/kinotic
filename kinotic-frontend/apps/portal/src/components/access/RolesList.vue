<template>
  <CrudTable ref="crudTable" :headers="HEADERS" :data-source="dataSource" :search="tableSearch" create-new-button-text="New role"
             empty-state-text="No roles yet" :is-show-add-new="manages" :row-actions="rowActions" :selected-id="editorVisible ? editing?.id : undefined"
             @update:search="tableSearch = $event" @on-row-click="row => open(row as RoleRow)" @add-item="edit(null)">
    <template #item.name="{ item }">
      <span class="flex min-w-0 flex-col font-sans">
        <span class="flex items-center gap-2 text-sm text-surface-950 dark:text-surface-0">
          <span class="truncate" v-tooltip.top="item.name">{{ item.name }}</span>
          <Tag v-if="item.builtIn" value="Built-in" severity="secondary" class="shrink-0 !text-[10px]" />
        </span>
        <span v-if="item.description" class="truncate text-xs text-muted-color" v-tooltip.top="item.description">{{ item.description }}</span>
        <span v-if="applicationId && item.role.tenantAssignable" class="text-xs text-muted-color">Granted by tenant administrators</span>
      </span>
    </template>
    <template #item.permissions="{ item }">
      <span class="flex flex-wrap gap-1">
        <TableChip v-for="permission in item.permissions" :key="permission">{{ permission }}</TableChip>
      </span>
    </template>
  </CrudTable>

  <RoleEditorDrawer v-model:visible="editorVisible" :role="editing" :catalog="catalog" :roles="roles" :application-id="applicationId"
                    :definitions="definitions" @saved="onSaved" />
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type { MenuItem } from 'primevue/menuitem'
import Tag from 'primevue/tag'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import type { RoleDefinition } from '@kinotic-ai/management-api'
import { type CrudHeader, CrudTable, type DescriptiveIdentifiable, TableChip, describePermission, isAuthorizationError, listPageLoader, permissionLabel,
         showErrorToast, splitPermission, useCrudTablePage } from '@kinotic-ai/frontend-common'
import { useManagesAccess } from '@/composables/useAccess'
import { type DefinitionOption, definitionName } from './applicationResources'
import RoleEditorDrawer from './RoleEditorDrawer.vue'
import { roleSourceOf } from './roleSource'

/** A role as the table lists it: the role, and what it holds, each permission and each named definition in words. */
interface RoleRow extends DescriptiveIdentifiable {
  id: string
  name: string
  description: string
  builtIn: boolean
  permissions: string[]
  role: RoleDefinition
}

/**
 * The roles of the organization, or of one application: the built-in ones, read-only, and the custom ones a
 * member who manages access defines, edits and deletes once no grant holds them.
 */
const props = defineProps<{
  /** The application whose roles these are; left out for the organization's. */
  applicationId?: string
  /** The application's entity definitions, which a role of its own names. */
  definitions?: DefinitionOption[]
}>()

const emit = defineEmits<{
  /** A role was created, edited or deleted. */
  (e: 'changed'): void
}>()

const HEADERS: CrudHeader[] = [
  { field: 'name', header: 'Role', sortable: false, width: '34%' },
  { field: 'permissions', header: 'Permissions', sortable: false, width: '66%' }
]

const toast = useToast()
const confirm = useConfirm()
const manages = useManagesAccess(() => props.applicationId)

const { tableSearch, dataSource, refreshTable, removeRow } =
    useCrudTablePage(listPageLoader(fetchRows, row => [row.name, row.description, ...row.permissions]))

// every role and the catalog as last read, which the editor offers a role's level and permissions from
const roles = ref<RoleDefinition[]>([])
const catalog = ref<Record<string, string[]>>({})
const editorVisible = ref(false)
const editing = ref<RoleDefinition | null>(null)

// the page is kept when the header switches the application in place
watch(() => props.applicationId, refreshTable)

async function fetchRows(): Promise<RoleRow[]> {
  const source = roleSourceOf(props.applicationId)
  try {
    const [loadedRoles, loadedCatalog] = await Promise.all([source.findRoles(), source.findPermissions()])
    roles.value = loadedRoles
    catalog.value = loadedCatalog
    // the built-in roles first, then the custom ones, each set by name
    return [...loadedRoles].sort((a, b) => Number(b.builtIn) - Number(a.builtIn) || a.name.localeCompare(b.name)).map(role => ({
      id: role.id!,
      name: role.name,
      description: role.description ?? '',
      builtIn: role.builtIn,
      permissions: [
        ...role.permissions.map(describePermission),
        ...Object.entries(role.definitionPermissions ?? {}).map(([definitionId, held]) => describeDefinition(definitionId, held))
      ],
      role
    }))
  } catch (err) {
    // a refusal is shown by the table in place of its rows
    if (!isAuthorizationError(err)) {
      showErrorToast(toast, 'Failed to load the roles', err, { life: 8000 })
    }
    throw err
  }
}

function rowActions(item: RoleRow): MenuItem[] {
  return manages.value && !item.builtIn
      ? [{ label: 'Edit role', icon: 'pi pi-pencil', command: () => edit(item.role) },
         { label: 'Delete role', icon: 'pi pi-trash', command: () => confirmDelete(item.role) }]
      : []
}

// a built-in role cannot be changed, so only a custom role opens
function open(row: RoleRow): void {
  if (manages.value && !row.builtIn) {
    edit(row.role)
  }
}

/** What a role holds on one definition it names: Invoice: read, edit. */
function describeDefinition(definitionId: string, held: string[]): string {
  const verbs = held.map(permission => permissionLabel(splitPermission(permission).permission).toLowerCase())
  return `${definitionName(definitionId, props.definitions ?? [])}: ${verbs.join(', ')}`
}

function edit(role: RoleDefinition | null): void {
  editing.value = role
  editorVisible.value = true
}

function onSaved(): void {
  refreshTable()
  emit('changed')
}

function confirmDelete(role: RoleDefinition): void {
  confirm.require({
    header: 'Delete role',
    message: `Delete ${role.name}? A role a grant still holds cannot be deleted; revoke those grants first.`,
    icon: 'pi pi-exclamation-triangle',
    acceptProps: { label: 'Delete', severity: 'danger' },
    rejectProps: { label: 'Keep', severity: 'secondary', outlined: true },
    accept: () => deleteRole(role)
  })
}

async function deleteRole(role: RoleDefinition): Promise<void> {
  try {
    await roleSourceOf(props.applicationId).deleteRole(role.id!)
    removeRow(role.id!)
    emit('changed')
    toast.add({ severity: 'success', summary: 'Role deleted', life: 4000 })
  } catch (err) {
    showErrorToast(toast, 'Failed to delete role', err, { life: 8000 })
  }
}
</script>
