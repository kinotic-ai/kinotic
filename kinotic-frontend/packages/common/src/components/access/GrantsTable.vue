<template>
  <DataTable :value="rows" data-key="key" :table-style="{ tableLayout: 'fixed' }">
    <Column header="Who" :style="{ width: widths.who }">
      <template #body="{ data, index }">
        <SubjectCell :subject="data.subject" :label="labelOf(data.subject)" :detail="detailOf?.(data.subject)" :index="index" />
      </template>
    </Column>
    <Column header="Roles" :style="{ width: widths.roles }">
      <template #body="{ data }">
        <span class="flex flex-wrap gap-1">
          <TableChip v-for="grant in data.grants" :key="grant.id" v-tooltip.top="permissionsOf(grant.roleId)">
            {{ roleName(grant.roleId) }}
            <button v-if="revoke" type="button" :aria-label="`Revoke ${roleName(grant.roleId)}`" v-tooltip.top="'Revoke'"
                    class="-mr-1 flex h-4 w-4 items-center justify-center rounded text-surface-400 transition-colors hover:bg-surface-200 hover:text-red-600 dark:hover:bg-surface-700 dark:hover:text-red-400"
                    @click="confirmRevoke(grant)">
              <X :size="12" :stroke-width="2" aria-hidden="true" />
            </button>
          </TableChip>
        </span>
      </template>
    </Column>
    <Column v-if="$slots.where" :header="whereHeader" :style="{ width: widths.where }">
      <template #body="{ data }"><slot name="where" :grant="data.grants[0]" /></template>
    </Column>
  </DataTable>
  <ConfirmDialog v-if="revoke" :group="confirmGroup" />
</template>

<script setup lang="ts">
import { computed, useId, useSlots } from 'vue'
import Column from 'primevue/column'
import ConfirmDialog from 'primevue/confirmdialog'
import DataTable from 'primevue/datatable'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import { X } from '@lucide/vue'
import type { Grant, RoleDefinition, Subject } from '@kinotic-ai/management-api'
import { describePermission } from '../../util/access'
import { showErrorToast } from '../../util/helpers'
import SubjectCell from '../SubjectCell.vue'
import TableChip from '../TableChip.vue'

/**
 * The grants of a store, a row for each subject and the resource its grants were made on: who holds which roles,
 * each role a chip, where the grants were made when the `where` slot says so, and, when a `revoke` is given, a
 * button on each chip that revokes that grant once the viewer confirms it.
 */
const props = defineProps<{
  grants: Grant[]
  /** The roles the grants name, for the name and the permissions of each. */
  roles: RoleDefinition[]
  labelOf: (subject: Subject) => string
  /** What a subject is, shown under its name; by default a member or a group, as its type says. */
  detailOf?: (subject: Subject) => string | undefined
  /** The header of the column the `where` slot fills. The slot is given one grant of the row, all made on one resource. */
  whereHeader?: string
  /** Revokes a grant in its store. Without it the chips have no Revoke button. */
  revoke?: (grant: Grant) => Promise<void>
  /** Where the confirmation says a grant is revoked, such as `here` or `on tenant acme`. */
  revokeWhere?: (grant: Grant) => string
  /** What the confirmation says becomes of the subject's access. */
  revokeConsequence?: string
}>()

const emit = defineEmits<{
  /** A grant was revoked in its store. */
  revoked: [grant: Grant]
}>()

const slots = useSlots()
const toast = useToast()
const confirm = useConfirm()
// the dialog this table hosts answers its own confirmations only, whatever else on the page hosts one
const confirmGroup = useId()

// a subject's grants on one resource share a row, placed where the first of them was listed
const rows = computed(() => {
  const ret = new Map<string, { key: string, subject: Subject, grants: Grant[] }>()
  for (const grant of props.grants) {
    const key = `${grant.subject.type}:${grant.subject.id}@${grant.resource.type}:${grant.resource.id}`
    const row = ret.get(key) ?? { key, subject: grant.subject, grants: [] }
    row.grants.push(grant)
    ret.set(key, row)
  }
  return [...ret.values()]
})

const widths = computed(() => slots.where ? { who: '32%', roles: '43%', where: '25%' } : { who: '40%', roles: '60%' })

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
    group: confirmGroup,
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
    emit('revoked', grant)
    toast.add({ severity: 'success', summary: 'Access revoked', life: 4000 })
  } catch (err) {
    showErrorToast(toast, 'Failed to revoke access', err, { life: 8000 })
  }
}
</script>
