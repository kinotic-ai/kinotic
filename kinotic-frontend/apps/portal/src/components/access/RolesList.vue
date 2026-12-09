<template>
  <CrudTable ref="crudTable" :headers="HEADERS" :data-source="dataSource" :search="tableSearch" create-new-button-text="New role"
             empty-state-text="No roles yet" :is-show-add-new="manages" :row-actions="rowActions" :selected-id="highlightedRole?.id"
             @update:search="tableSearch = $event" @row-hover="row => hoverRole(row as RoleRow)"
             @on-row-click="row => openRole(row as RoleRow)" @add-item="openCreator">
    <template #item.name="{ item, index }">
      <span class="flex min-w-0 items-center gap-2.5">
        <InitialsTile :name="item.name" :index="index" />
        <span class="flex min-w-0 flex-col font-sans">
          <span class="flex items-center gap-2 text-sm text-surface-950 dark:text-surface-0">
            <span class="truncate" v-tooltip.top="item.name">{{ item.name }}</span>
            <Tag v-if="item.builtIn" value="Built-in" severity="secondary" class="shrink-0 !text-[10px]" />
          </span>
          <span v-if="item.description" class="truncate text-xs text-muted-color" v-tooltip.top="item.description">{{ item.description }}</span>
          <span v-if="applicationId && item.role.tenantAssignable" class="text-xs text-muted-color">Granted by tenant administrators</span>
        </span>
      </span>
    </template>
    <template #item.permissions="{ item }">
      <span class="flex flex-wrap gap-1">
        <TableChip v-for="permission in item.permissions" :key="permission">{{ permission }}</TableChip>
      </span>
    </template>
  </CrudTable>

  <!-- The picked role opens beside the list; the arrows step through the rows the table shows -->
  <SteppingDrawer v-model:visible="drawerVisible" :position="position" :total="shownRoles.length" @step="stepRole">
    <template #title>
      <span v-if="shownRole" class="truncate text-sm font-medium text-surface-950 dark:text-surface-0">{{ shownRole.name }}</span>
    </template>
    <div v-if="shownRole" class="flex flex-col gap-4">
      <div class="flex items-center gap-4 rounded-xl border border-surface-200 bg-surface-0 p-5 dark:border-surface-700 dark:bg-surface-800/30">
        <InitialsTile :name="shownRole.name" :index="Math.max(position - 1, 0)" size="lg" />
        <div class="min-w-0 flex-1">
          <div class="flex items-center gap-2">
            <h2 class="truncate text-lg font-semibold text-surface-950 dark:text-surface-0">{{ shownRole.name }}</h2>
            <Tag v-if="shownRole.builtIn" value="Built-in" severity="secondary" />
          </div>
          <p class="mt-0.5 text-sm text-muted-color">{{ shownRole.description || (shownRole.builtIn ? 'A built-in role. It cannot be changed.' : 'A role of your own.') }}</p>
        </div>
      </div>
      <RoleForm ref="detailForm" form-id="role-detail-form" :role="shownRole.role" :catalog="catalog" :roles="roles" :application-id="applicationId"
                :definitions="definitions" :disabled="!changeable(shownRole)" :save="save" />
      <div v-if="changeable(shownRole)" class="flex justify-end">
        <Button type="submit" form="role-detail-form" label="Save role" icon="pi pi-check" size="small" :loading="detailForm?.saving"
                :disabled="!detailForm?.canSave" />
      </div>
    </div>
  </SteppingDrawer>

  <FormDrawer :visible="creatorVisible" title="New role"
              :description="applicationId
                  ? 'A role says what its holders may do with each entity and each service. It is granted on a tenant or on the whole application.'
                  : 'A role bundles permissions; a grant of it on a resource gives them there and on everything inside it.'"
              @close="creatorVisible = false">
    <RoleForm ref="newForm" form-id="new-role-form" :role="null" :catalog="catalog" :roles="roles" :application-id="applicationId"
              :definitions="definitions" :save="create" />
    <template #footer>
      <Button type="button" label="Cancel" severity="secondary" outlined @click="creatorVisible = false" />
      <Button type="submit" form="new-role-form" label="Create role" icon="pi pi-check" :loading="newForm?.saving" :disabled="!newForm?.canSave" />
    </template>
  </FormDrawer>
</template>

<script setup lang="ts">
import { computed, ref, useTemplateRef, watch } from 'vue'
import Button from 'primevue/button'
import type { MenuItem } from 'primevue/menuitem'
import Tag from 'primevue/tag'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import type { RoleDefinition } from '@kinotic-ai/management-api'
import { type CrudHeader, CrudTable, type DescriptiveIdentifiable, FormDrawer, InitialsTile, SteppingDrawer, TableChip, describePermission,
         isAuthorizationError, latestOnly, listPageLoader, permissionLabel, showErrorToast, splitPermission, useCrudTablePage,
         useSteppingDrawer } from '@kinotic-ai/frontend-common'
import { useManagesAccess } from '@/composables/useAccess'
import { type DefinitionOption, definitionName } from './applicationResources'
import RoleForm from './RoleForm.vue'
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
 * The roles of the organization, or of one application. A role's row opens the role beside the list, with
 * everything it bundles: a built-in role as it is, and a custom one for a member who manages access to change.
 * Such a member also defines new roles, and deletes a custom one once no grant holds it.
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

const { tableSearch, dataSource, refreshTable, restartTable, shownRows, removeRow } =
    useCrudTablePage(listPageLoader(fetchRows, row => [row.name, row.description, ...row.permissions]))
const shownRoles = computed(() => shownRows.value as RoleRow[])
const { selected: selectedRole, visible: drawerVisible, position, open: openRole, step: stepRole,
        highlighted: highlightedRole, hover: hoverRole } = useSteppingDrawer(shownRoles, role => role.id)
// the row as the table holds it now, so a role saved while its drawer is open shows as saved
const shownRole = computed(() => shownRoles.value.find(row => row.id === selectedRole.value?.id) ?? selectedRole.value)

// every role and the catalog as last read, which a role's form offers its level and permissions from
const roles = ref<RoleDefinition[]>([])
const catalog = ref<Record<string, string[]>>({})
const detailForm = useTemplateRef<InstanceType<typeof RoleForm>>('detailForm')
const newForm = useTemplateRef<InstanceType<typeof RoleForm>>('newForm')
const creatorVisible = ref(false)
// counts the times the New role drawer opened, so a role created after the drawer was closed and opened again
// leaves the drawer it was not created from open
let creatorOpening = 0

// the page is kept when the header switches the application in place
watch(() => props.applicationId, () => {
  drawerVisible.value = false
  restartTable()
})

// a read may answer after a later one began, as when the header switches the application, so only the latest
// read's roles and catalog reach the forms
const startFetch = latestOnly()

async function fetchRows(): Promise<RoleRow[]> {
  const isLatest = startFetch()
  const source = roleSourceOf(props.applicationId)
  try {
    const [loadedRoles, loadedCatalog] = await Promise.all([source.findRoles(), source.findPermissions()])
    if (isLatest()) {
      roles.value = loadedRoles
      catalog.value = loadedCatalog
    }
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
  return changeable(item)
      ? [{ label: 'Edit role', icon: 'pi pi-pencil', command: () => openRole(item) },
         { label: 'Delete role', icon: 'pi pi-trash', command: () => confirmDelete(item.role) }]
      : []
}

/** Whether the viewer may change the role: a custom role, for a member who manages access. */
function changeable(row: RoleRow): boolean {
  return manages.value && !row.builtIn
}

/** What a role holds on one definition it names: Invoice: read, edit. */
function describeDefinition(definitionId: string, held: string[]): string {
  const verbs = held.map(permission => permissionLabel(splitPermission(permission).permission).toLowerCase())
  return `${definitionName(definitionId, props.definitions ?? [])}: ${verbs.join(', ')}`
}

function openCreator(): void {
  creatorOpening++
  creatorVisible.value = true
}

async function save(role: RoleDefinition): Promise<void> {
  await roleSourceOf(props.applicationId).saveRole(role)
  toast.add({ severity: 'success', summary: 'Role saved', life: 4000 })
  onChanged()
}

async function create(role: RoleDefinition): Promise<void> {
  const thisOpening = creatorOpening
  await roleSourceOf(props.applicationId).saveRole(role)
  toast.add({ severity: 'success', summary: 'Role created', life: 4000 })
  onChanged()
  if (thisOpening === creatorOpening) {
    creatorVisible.value = false
  }
}

function onChanged(): void {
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
    if (selectedRole.value?.id === role.id) {
      drawerVisible.value = false
    }
    emit('changed')
    toast.add({ severity: 'success', summary: 'Role deleted', life: 4000 })
  } catch (err) {
    showErrorToast(toast, 'Failed to delete role', err, { life: 8000 })
  }
}
</script>
