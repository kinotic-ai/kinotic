<template>
  <CrudTable ref="crudTable" :headers="headers" :data-source="dataSource" :search="tableSearch" :create-new-button-text="addLabel"
             :empty-state-text="emptyText" :is-show-add-new="addLabel !== undefined" :row-actions="rowActions"
             @update:search="tableSearch = $event" @add-item="emit('add')">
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
</template>

<script setup lang="ts">
import { computed, useSlots } from 'vue'
import type { MenuItem } from 'primevue/menuitem'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import type { Grant, RoleDefinition, Subject } from '@kinotic-ai/management-api'
import type { CrudHeader } from '../../types/CrudHeader'
import type { DescriptiveIdentifiable } from '../../types/DescriptiveIdentifiable'
import { describePermission, isAuthorizationError } from '../../util/access'
import { showErrorToast } from '../../util/helpers'
import CrudTable from '../CrudTable.vue'
import SubjectCell from '../SubjectCell.vue'
import TableChip from '../TableChip.vue'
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
 * searched and paged, a button starts a new grant when `addLabel` names it, and, when a `revoke` is given, a row's
 * menu revokes each of its grants once the viewer confirms it. The `toolbar` slot holds the page's filters.
 */
const props = defineProps<{
  /** Reads the grants to list. A refusal is shown in place of the rows. */
  load: () => Promise<Grant[]>
  /** The roles the grants name, for the name and the permissions of each. */
  roles: RoleDefinition[]
  labelOf: (subject: Subject) => string
  /** What a subject is, shown under its name; by default a member or a group, as its type says. */
  detailOf?: (subject: Subject) => string | undefined
  /** The header of the column the `where` slot fills. The slot is given one grant of the row, all made on one resource. */
  whereHeader?: string
  /** The label of the button that starts a grant, which emits `add`. Without it the list has no such button. */
  addLabel?: string
  /** What the list says when it holds no grant. */
  emptyText?: string
  /** Revokes a grant in its store. Without it the rows have no menu. */
  revoke?: (grant: Grant) => Promise<void>
  /** Whether a grant is revoked from this list; every grant when left out. */
  revocable?: (grant: Grant) => boolean
  /** Where the confirmation says a grant is revoked, such as `here` or `on tenant acme`. */
  revokeWhere?: (grant: Grant) => string
  /** What the confirmation says becomes of the subject's access. */
  revokeConsequence?: string
}>()

const emit = defineEmits<{
  /** The button that starts a grant was pressed. */
  add: []
  /** A grant was revoked in its store. */
  revoked: [grant: Grant]
}>()

const slots = useSlots()
const toast = useToast()
const confirm = useConfirm()

const { tableSearch, dataSource, refreshTable } = useCrudTablePage(listPageLoader(fetchRows, row =>
    [props.labelOf(row.subject), props.detailOf?.(row.subject), ...row.grants.map(grant => roleName(grant.roleId))]))

defineExpose({
  /** Reads the grants again, as after a grant was made or the page looks at another resource. */
  refresh: refreshTable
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
      const id = `${grant.subject.type}:${grant.subject.id}@${grant.resource.type}:${grant.resource.id}`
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

function rowActions(row: GrantRow): MenuItem[] {
  return props.revoke
      ? row.grants.filter(grant => props.revocable?.(grant) ?? true)
          .map(grant => ({ label: `Revoke ${roleName(grant.roleId)}`, icon: 'pi pi-ban', command: () => confirmRevoke(grant) }))
      : []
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
    refreshTable()
    emit('revoked', grant)
    toast.add({ severity: 'success', summary: 'Access revoked', life: 4000 })
  } catch (err) {
    showErrorToast(toast, 'Failed to revoke access', err, { life: 8000 })
  }
}
</script>
