<template>
  <div class="flex flex-col gap-4">
    <Message v-if="error" severity="error" :closable="false">{{ error }}</Message>

    <AccessCheckPanel :tint="tint" description="Ask whether someone holds a permission here, and which grants give it."
                      :subject-groups="[{ label: 'Members', options: members, loading: subjectsLoading, search: searchMembers }, { label: 'Groups', options: groups, loading: subjectsLoading }]"
                      subject-placeholder="Member or group" :permission-options="permissionOptions" :roles="roles" :label-of="labelOf"
                      :held-without-grant="`Held, but no grant on this ${resourceTypeLabel} or above it accounts for it.`"
                      :no-grant="`No grant on this ${resourceTypeLabel} or above it gives the permission.`" :explain="explain">
      <template #grant-resource="{ grant }">
        <span class="text-muted-color">on</span>
        <TableChip :icon="MapPin" :to="accessPath(grant.resource, context) ?? undefined">{{ typeLabel(grant.resource.type) }} {{ grant.resource.id }}</TableChip>
      </template>
    </AccessCheckPanel>

    <div class="flex flex-col">
      <h2 class="text-base font-semibold text-surface-950 dark:text-surface-0">Grants</h2>
      <p class="mt-1 mb-4 text-sm text-muted-color">{{ grantsDescription }}</p>
      <GrantsTable ref="grantsTable" :load="loadGrants" :roles="roles" :offered-roles="fittingRoles" :tint="tint" :label-of="labelOf"
                   where-header="Granted on" :add-label="canManageAccess ? 'Grant access' : undefined" empty-text="No grants here yet"
                   :grant="canManageAccess ? grantOn : undefined" :revoke="canManageAccess ? revoke : undefined" :revocable="madeHere" :revoke-where="() => 'here'"
                   revoke-consequence="They keep whatever other grants reach them." @add="grantDrawerVisible = true">
        <!-- nothing is above the organization, so every grant on it was made here -->
        <template v-if="resource.type !== 'organization'" #where="{ grant }">
          <span v-if="madeHere(grant)" class="font-sans text-sm text-muted-color">This {{ resourceTypeLabel }}</span>
          <TableChip v-else :icon="MapPin" :to="accessPath(grant.resource, context) ?? undefined">
            {{ typeLabel(grant.resource.type) }} {{ grant.resource.id }}
          </TableChip>
        </template>
      </GrantsTable>
    </div>

    <GrantAccessDrawer v-model:visible="grantDrawerVisible" :description="`Give a member or a group a role on this ${resourceTypeLabel}.`"
                       :tint="tint" :tabs="grantTabs" :roles="fittingRoles"
                       :role-hint="`The role's permissions reach this ${resourceTypeLabel} and everything inside it.`"
                       :grant="grant" @granted="grantsTable?.refresh()" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, useTemplateRef, watch } from 'vue'
import Message from 'primevue/message'
import { MapPin } from '@lucide/vue'
import { Kinotic } from '@kinotic-ai/core'
import type { Grant, Resource, RoleDefinition, Subject } from '@kinotic-ai/management-api'
import { TableChip, latestOnly, permissionLabel, splitPermission, typeLabel } from '@kinotic-ai/frontend-common'
import { AccessCheckPanel, type CheckedAccess, GrantAccessDrawer, GrantsTable, type SubjectPickerTab } from '@kinotic-ai/frontend-common/management'
import { useAccess } from '@/composables/useAccess'
import { accessPath, sameResource } from '@/util/access'
import { useSubjects } from './useSubjects'

/**
 * The access of a resource: a check of anyone's access, and the list of the grants that reach it, those made on
 * the resource first and then those made on its ancestors, each with a link to where it was made. A member who
 * manages the organization's access grants a role here and revokes a grant made here.
 */
const props = defineProps<{
  resource: Resource
  /** Classes of the cards' icon tiles, one of TINTS. */
  tint: string
  /** The ids of the ancestors the caller is looking at, for the links to where a grant was made. */
  applicationId?: string
  projectId?: string
}>()

const { canManageAccess } = useAccess()
const { members, groups, loading: subjectsLoading, load: loadSubjects, searchMembers, labelOf } = useSubjects()

const roles = ref<RoleDefinition[]>([])
const catalog = ref<Record<string, string[]>>({})
const error = ref<string | null>(null)
const grantDrawerVisible = ref(false)
const grantsTable = useTemplateRef<InstanceType<typeof GrantsTable>>('grantsTable')

const context = computed(() => ({ applicationId: props.applicationId, projectId: props.projectId }))
const fittingRoles = computed(() => roles.value.filter(role => role.grantableOn.includes(props.resource.type)))
const resourceTypeLabel = computed(() => typeLabel(props.resource.type).toLowerCase())
const grantsDescription = computed(() => props.resource.type === 'organization'
    ? 'Who holds a role on the organization, and so on everything inside it.'
    : `Who holds a role on this ${resourceTypeLabel.value}, and so on everything inside it, and who holds one through a grant made above it. A grant made above is revoked where it was made.`)

// explain answers for a permission of the resource's own type, checked on the resource
const permissionOptions = computed(() => (catalog.value[props.resource.type] ?? []).map(name => ({
  name,
  label: permissionLabel(splitPermission(name).permission)
})))

const grantTabs = computed<SubjectPickerTab[]>(() => [
  { label: 'Member', options: members.value, loading: subjectsLoading.value, search: searchMembers, placeholder: 'Name or email of a member', emptyMessage: 'No member matches' },
  { label: 'Group', options: groups.value, loading: subjectsLoading.value, placeholder: 'Choose a group', emptyMessage: 'No groups yet' }
])

// the panel is kept when the header switches the resource in place, so a load may start while an earlier one is
// in flight; only the latest load's answer, or failure, reaches the panel
const startLoad = latestOnly()

watch([() => props.resource.type, () => props.resource.id], () => {
  grantsTable.value?.restart()
  load()
}, { immediate: true })

// what the check and the grant drawer offer: the roles, the permissions and who can be picked
async function load(): Promise<void> {
  const isLatest = startLoad()
  error.value = null
  try {
    const [loadedRoles, loadedCatalog] = await Promise.all([
      Kinotic.permissions.findRoles(),
      Kinotic.permissions.findPermissions(),
      loadSubjects()
    ])
    if (isLatest()) {
      roles.value = loadedRoles
      catalog.value = loadedCatalog
    }
  } catch (err) {
    if (isLatest()) {
      error.value = err instanceof Error ? err.message : String(err)
    }
  }
}

// the grants made on the resource, then those reaching it from above, nearest ancestor first
async function loadGrants(): Promise<Grant[]> {
  const found = await Kinotic.permissions.findGrants(props.resource)
  return [...found.filter(madeHere), ...found.filter(grant => !madeHere(grant))]
}

function madeHere(grant: Grant): boolean {
  return sameResource(grant.resource, props.resource)
}

async function explain(subject: Subject, permission: string): Promise<CheckedAccess> {
  const split = splitPermission(permission)
  const explanation = await Kinotic.permissions.explain(subject, split.permission, props.resource)
  return { explanation, asked: `${permissionLabel(split.permission).toLowerCase()} on this ${resourceTypeLabel.value}` }
}

function grant(subject: Subject, roleId: string): Promise<Grant> {
  return grantOn(subject, roleId, props.resource)
}

function grantOn(subject: Subject, roleId: string, resource: Resource): Promise<Grant> {
  return Kinotic.permissions.grant(subject, roleId, resource)
}

function revoke(grant: Grant): Promise<void> {
  return Kinotic.permissions.revoke(props.resource, grant.id)
}
</script>
