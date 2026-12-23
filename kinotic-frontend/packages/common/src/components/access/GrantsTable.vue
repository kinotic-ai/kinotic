<template>
  <CrudTable ref="crudTable" :headers="headers" :data-source="dataSource" :search="tableSearch" :create-new-button-text="addLabel"
             :empty-state-text="emptyText" :is-show-add-new="addLabel !== undefined" :row-actions="rowActions" :selected-id="highlighted?.id"
             @update:search="tableSearch = $event" @row-hover="row => hover(row as GrantRow)" @on-row-click="row => open(row as GrantRow)"
             @add-item="emit('add')">
    <template v-if="$slots.toolbar" #toolbar><slot name="toolbar" /></template>
    <template #item.who="{ item, index }">
      <SubjectCell class="font-sans" :subject="item.subject" :label="labelOf(item.subject)" :detail="detailOf?.(item.subject)" :index="index" />
    </template>
    <template #item.roles="{ item }">
      <span class="flex flex-wrap gap-1">
        <TableChip v-for="grant in item.grants" :key="grant.id" v-tooltip.top="permissionsOf(grant.roleId)">{{ roleName(grant.roleId) }}</TableChip>
      </span>
    </template>
    <template v-if="$slots.where" #item.where="{ item }"><slot name="where" :grant="item.grants[0]" /></template>
  </CrudTable>

  <!-- The picked row opens beside the list; the arrows step through the rows the table shows -->
  <SteppingDrawer v-model:visible="drawerVisible" :position="position" :total="shownGrantRows.length" @step="step">
    <template #title>
      <span v-if="shownRow" class="truncate text-sm font-medium text-surface-950 dark:text-surface-0">{{ labelOf(shownRow.subject) }}</span>
    </template>
    <div v-if="shownRow" class="flex flex-col gap-4">
      <div class="flex items-center gap-4 rounded-xl border border-surface-200 bg-surface-0 p-5 dark:border-surface-700 dark:bg-surface-800/30">
        <InitialsTile :name="labelOf(shownRow.subject)" :index="Math.max(position - 1, 0)" size="lg" />
        <div class="min-w-0 flex-1">
          <h2 class="truncate text-lg font-semibold text-surface-950 dark:text-surface-0">{{ labelOf(shownRow.subject) }}</h2>
          <p class="mt-0.5 flex flex-wrap items-center gap-2 text-sm text-muted-color">
            {{ detailOf?.(shownRow.subject) ?? (shownRow.subject.type === SubjectType.GROUP ? 'Group' : 'Member') }}
            <template v-if="$slots.where">
              <span aria-hidden="true">·</span>
              <slot name="where" :grant="shownRow.grants[0]" />
            </template>
          </p>
        </div>
        <Button v-if="changeable(shownRow)" label="Edit" icon="pi pi-pencil" severity="secondary" outlined class="shrink-0" @click="openEditor(shownRow)" />
      </div>
      <DashboardSection :icon="ShieldCheck" :tint="tint" title="Roles"
                        :description="changeable(shownRow) ? 'The roles held here.' : 'The roles held here. They are changed where they were granted.'">
        <ul class="divide-y divide-surface-100 dark:divide-surface-800">
          <li v-for="grant in shownRow.grants" :key="grant.id" class="px-5 py-2.5">
            <RoleLabel v-if="roleOf(grant.roleId)" :role="roleOf(grant.roleId)!" />
            <span v-else class="text-sm text-surface-950 dark:text-surface-0">{{ grant.roleId }}</span>
          </li>
        </ul>
      </DashboardSection>
    </div>
  </SteppingDrawer>

  <FormDrawer :visible="editing !== null" title="Edit access" description="The roles one member or group holds in one place." @close="editing = null">
    <form v-if="editing" id="grant-roles-form" class="flex flex-col gap-4" @submit.prevent="saveRoles">
      <DashboardSection :icon="UserRound" :tint="tint" title="Who" description="Whose access this is.">
        <div class="flex flex-wrap items-center gap-3 px-5 py-4">
          <SubjectCell class="font-sans" :subject="editing.subject" :label="labelOf(editing.subject)" :detail="detailOf?.(editing.subject)" :index="0" />
          <slot name="where" :grant="editing.grants[0]" />
        </div>
      </DashboardSection>
      <DashboardSection :icon="ShieldCheck" :tint="tint" title="Roles" description="A role added is granted here and one removed is revoked, once saved.">
        <PickedList v-model="picked" :options="offered" add-placeholder="Add a role" empty-text="No role yet"
                    none-left-text="No other role can be granted here">
          <template #item="{ item }"><RoleLabel :role="item" /></template>
        </PickedList>
      </DashboardSection>
    </form>
    <template #footer>
      <Button type="button" label="Cancel" severity="secondary" outlined @click="editing = null" />
      <Button type="submit" form="grant-roles-form" label="Save access" icon="pi pi-check" :loading="saving" :disabled="!changed" />
    </template>
  </FormDrawer>
</template>

<script setup lang="ts">
import { computed, ref, useSlots } from 'vue'
import Button from 'primevue/button'
import type { MenuItem } from 'primevue/menuitem'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import { ShieldCheck, UserRound } from '@lucide/vue'
import { type Grant, type Resource, type RoleDefinition, type Subject, SubjectType } from '@kinotic-ai/management-api'
import { useSteppingDrawer } from '../../composables/useSteppingDrawer'
import type { CrudHeader } from '../../types/CrudHeader'
import type { DescriptiveIdentifiable } from '../../types/DescriptiveIdentifiable'
import { describePermission, isAuthorizationError } from '../../util/access'
import { settleAll, showErrorToast } from '../../util/helpers'
import CrudTable from '../CrudTable.vue'
import DashboardSection from '../DashboardSection.vue'
import FormDrawer from '../FormDrawer.vue'
import InitialsTile from '../InitialsTile.vue'
import PickedList from '../PickedList.vue'
import SteppingDrawer from '../SteppingDrawer.vue'
import SubjectCell from '../SubjectCell.vue'
import TableChip from '../TableChip.vue'
import RoleLabel from './RoleLabel.vue'
import { listPageLoader, useCrudTablePage } from '../useCrudTablePage'

/** A subject's grants on one resource, as the table lists them in one row. */
interface GrantRow extends DescriptiveIdentifiable {
  id: string
  subject: Subject
  grants: Grant[]
}

/**
 * The grants of a store as a list: a row for each subject and the resource its grants were made on, saying who
 * holds which roles, each role a chip, and where the grants were made when the `where` slot says so. The list is
 * searched and paged, and a button starts a new grant when `addLabel` names it. A row opens beside the list,
 * showing its roles. A viewer given a `grant` and a `revoke` changes a row's roles in its editor, and a row's menu
 * revokes each of its grants once the viewer confirms it. The `toolbar` slot holds the page's filters.
 */
const props = defineProps<{
  /** Reads the grants to list. A refusal is shown in place of the rows. */
  load: () => Promise<Grant[]>
  /** The roles the grants name, for the name and the permissions of each. */
  roles: RoleDefinition[]
  /** The roles that can be added to a row; every role when left out. */
  offeredRoles?: RoleDefinition[]
  /** Classes of the icon tile of a row's card, one of TINTS. */
  tint: string
  labelOf: (subject: Subject) => string
  /** What a subject is, shown under its name; by default a member or a group, as its type says. */
  detailOf?: (subject: Subject) => string | undefined
  /** The header of the column the `where` slot fills. The slot is given one grant of the row, all made on one resource. */
  whereHeader?: string
  /** The label of the button that starts a grant, which emits `add`. Without it the list has no such button. */
  addLabel?: string
  /** What the list says when it holds no grant. */
  emptyText?: string
  /** Grants a role to a subject on a resource. Without it a row's roles are shown and not changed. */
  grant?: (subject: Subject, roleId: string, resource: Resource) => Promise<Grant>
  /** Revokes a grant in its store. Without it a row's roles are shown and not changed, and the rows have no menu. */
  revoke?: (grant: Grant) => Promise<void>
  /** Whether a grant is changed and revoked from this list; every grant when left out. */
  revocable?: (grant: Grant) => boolean
  /** Where the confirmation says a grant is revoked, such as `here` or `on tenant acme`. */
  revokeWhere?: (grant: Grant) => string
  /** What the confirmation says becomes of the subject's access. */
  revokeConsequence?: string
}>()

const emit = defineEmits<{
  /** The button that starts a grant was pressed. */
  add: []
}>()

const slots = useSlots()
const toast = useToast()
const confirm = useConfirm()

const { tableSearch, dataSource, refreshTable, restartTable, shownRows } = useCrudTablePage(listPageLoader(fetchRows, row =>
    [props.labelOf(row.subject), props.detailOf?.(row.subject), ...row.grants.map(grant => roleName(grant.roleId))]))
const shownGrantRows = computed(() => shownRows.value as GrantRow[])
const { selected, visible: drawerVisible, position, open, step, highlighted, hover } = useSteppingDrawer(shownGrantRows, row => row.id)
// the row as the table holds it now, so roles saved while the drawer is open show as saved
const shownRow = computed(() => shownGrantRows.value.find(row => row.id === selected.value?.id) ?? selected.value)

// the row whose roles the editor changes, as it was when the editor opened, or null while the editor is closed
const editing = ref<GrantRow | null>(null)
// the ids of the roles picked in the editor
const picked = ref<string[]>([])
const saving = ref(false)

// the roles the edited row can hold, and any it holds beyond them, so every role held is listed
const offered = computed(() => {
  const ret = [...props.offeredRoles ?? props.roles]
  for (const grant of editing.value?.grants ?? []) {
    const role = roleOf(grant.roleId)
    if (role && !ret.includes(role)) {
      ret.push(role)
    }
  }
  return ret
})

const changed = computed(() => {
  const held = editing.value?.grants.map(grant => grant.roleId) ?? []
  return picked.value.length !== held.length || held.some(roleId => !picked.value.includes(roleId))
})

defineExpose({
  /** Reads the grants again, as after a grant was made. */
  refresh: refreshTable,
  /** Lists the grants `load` now answers in place of the ones shown, as when the page looks at another resource. */
  restart: restartTable
})

const headers = computed<CrudHeader[]>(() => slots.where
    ? [{ field: 'who', header: 'Who', sortable: false, width: '32%' },
       { field: 'roles', header: 'Roles', sortable: false, width: '43%' },
       { field: 'where', header: props.whereHeader ?? '', sortable: false, width: '25%' }]
    : [{ field: 'who', header: 'Who', sortable: false, width: '40%' },
       { field: 'roles', header: 'Roles', sortable: false, width: '60%' }])

// a subject's grants on one resource share a row, placed where the first of them was listed
async function fetchRows(): Promise<GrantRow[]> {
  try {
    const ret = new Map<string, GrantRow>()
    for (const grant of await props.load()) {
      const id = rowId(grant)
      const row = ret.get(id) ?? { id, subject: grant.subject, grants: [] }
      row.grants.push(grant)
      ret.set(id, row)
    }
    return [...ret.values()]
  } catch (err) {
    // a refusal is shown by the table in place of its rows
    if (!isAuthorizationError(err)) {
      showErrorToast(toast, 'Failed to load the grants', err, { life: 8000 })
    }
    throw err
  }
}

/** Whether the viewer may change the roles of a row: one given a grant and a revoke, for grants changed from this list. */
function changeable(row: GrantRow): boolean {
  return !!props.grant && !!props.revoke && row.grants.every(grant => props.revocable?.(grant) ?? true)
}

function rowId(grant: Grant): string {
  return `${grant.subject.type}:${grant.subject.id}@${grant.resource.type}:${grant.resource.id}`
}

function rowActions(row: GrantRow): MenuItem[] {
  const actions: MenuItem[] = []
  if (changeable(row)) {
    actions.push({ label: 'Edit access', icon: 'pi pi-pencil', command: () => openEditor(row) })
  }
  if (props.revoke) {
    actions.push(...row.grants.filter(grant => props.revocable?.(grant) ?? true)
        .map(grant => ({ label: `Revoke ${roleName(grant.roleId)}`, icon: 'pi pi-ban', command: () => confirmRevoke(grant) })))
  }
  return actions
}

function openEditor(row: GrantRow): void {
  picked.value = row.grants.map(grant => grant.roleId)
  editing.value = row
}

// grants the roles added since the editor opened and revokes the ones removed
async function saveRoles(): Promise<void> {
  const row = editing.value
  if (!row || !props.grant || !props.revoke) {
    return
  }
  const resource = row.grants[0]!.resource
  const granted = picked.value.filter(roleId => !row.grants.some(grant => grant.roleId === roleId))
  const revoked = row.grants.filter(grant => !picked.value.includes(grant.roleId))
  // a row left with no role is no longer listed, so its drawer closes
  const emptied = picked.value.length === 0
  saving.value = true
  try {
    await settleAll([...granted.map(roleId => props.grant!(row.subject, roleId, resource)), ...revoked.map(grant => props.revoke!(grant))])
    toast.add({ severity: 'success', summary: 'Access saved', life: 4000 })
    if (emptied && selected.value?.id === row.id) {
      drawerVisible.value = false
    }
    // an editor opened for another row while this one was saved stays open
    if (editing.value === row) {
      editing.value = null
    }
  } catch (err) {
    showErrorToast(toast, 'Failed to save access', err, { life: 8000 })
  } finally {
    saving.value = false
    // read again after a failure too, since some of the changes may have been made
    refreshTable()
  }
}

function roleOf(roleId: string): RoleDefinition | undefined {
  return props.roles.find(role => role.id === roleId)
}

function roleName(roleId: string): string {
  return roleOf(roleId)?.name ?? roleId
}

function permissionsOf(roleId: string): string | undefined {
  return roleOf(roleId)?.permissions.map(describePermission).join('\n')
}

function confirmRevoke(grant: Grant): void {
  const where = props.revokeWhere ? ` ${props.revokeWhere(grant)}` : ''
  confirm.require({
    header: 'Revoke access',
    message: `Revoke ${roleName(grant.roleId)} from ${props.labelOf(grant.subject)}${where}? ${props.revokeConsequence ?? ''}`.trim(),
    icon: 'pi pi-exclamation-triangle',
    acceptProps: { label: 'Revoke', severity: 'danger' },
    rejectProps: { label: 'Keep', severity: 'secondary', outlined: true },
    accept: () => revokeConfirmed(grant)
  })
}

async function revokeConfirmed(grant: Grant): Promise<void> {
  try {
    await props.revoke?.(grant)
    // a row whose only grant was revoked is no longer listed, so its drawer closes
    if (shownRow.value?.id === rowId(grant) && shownRow.value.grants.length === 1) {
      drawerVisible.value = false
    }
    refreshTable()
    toast.add({ severity: 'success', summary: 'Access revoked', life: 4000 })
  } catch (err) {
    showErrorToast(toast, 'Failed to revoke access', err, { life: 8000 })
  }
}
</script>
