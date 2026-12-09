<template>
  <DashboardSection :icon="KeyRound" :tint="tint" title="Access"
                    :description="applicationId ? 'What this user may do in the application: the roles of the groups they are in, and any role given to them directly.'
                                                : 'What this member may do: the roles of the groups they are in, and any role given to them directly.'">
    <Message v-if="loadError" severity="error" :closable="false" class="m-5">{{ loadError }}</Message>
    <div v-else-if="loading" class="flex flex-col gap-2 p-5">
      <Skeleton v-for="n in 3" :key="n" height="2.25rem" />
    </div>
    <form v-else class="flex flex-col gap-5 p-5" @submit.prevent="save">
      <div>
        <span class="mb-2 block text-sm font-medium">Groups</span>
        <p v-if="groups.length === 0" class="text-[0.8125rem] text-muted-color">No groups yet. Create one on the Groups page.</p>
        <div v-else class="divide-y divide-surface-100 rounded-xl border border-surface-200 dark:divide-surface-800 dark:border-surface-700">
          <label v-for="group in groups" :key="group.id!" :class="['flex items-start gap-3 px-4 py-3', manages ? 'cursor-pointer' : '']">
            <Checkbox v-model="tickedGroups" :value="group.id" :disabled="!manages" class="mt-0.5" />
            <span class="flex min-w-0 flex-col gap-1">
              <span class="flex items-center gap-2 text-sm text-surface-950 dark:text-surface-0">
                {{ group.name }}
                <Tag v-if="group.defaultGroup" value="Default" severity="secondary" class="!text-[10px]" />
              </span>
              <span v-if="rolesOf(group).length > 0" class="flex flex-wrap gap-1">
                <TableChip v-for="roleId in rolesOf(group)" :key="roleId">{{ held.roleName(roleId) }}</TableChip>
              </span>
              <span v-else class="text-xs text-muted-color">Holds no role yet</span>
            </span>
          </label>
        </div>
        <p class="mt-1.5 text-[0.8125rem] text-muted-color">They hold every role of the groups ticked.</p>
      </div>
      <HeldRolesField :held="held" label="Roles given directly" :resource-label="resourceLabel" :disabled="!manages"
                      :hint="applicationId ? 'Held by this user alone, within their own tenant, on top of what their groups give.'
                                           : 'Held by this member alone, on the organization and everything inside it, on top of what their groups give.'" />
      <div v-if="manages" class="flex justify-end">
        <Button type="submit" label="Save access" icon="pi pi-check" size="small" :loading="saving" :disabled="!changed" />
      </div>
    </form>
  </DashboardSection>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Button from 'primevue/button'
import Checkbox from 'primevue/checkbox'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Tag from 'primevue/tag'
import { useToast } from 'primevue/usetoast'
import { KeyRound } from '@lucide/vue'
import { type Grant, type Group, type Resource, type Subject, SubjectType } from '@kinotic-ai/management-api'
import { DashboardSection, TableChip, errorMessage, showErrorToast, typeLabel } from '@kinotic-ai/frontend-common'
import { useManagesAccess } from '@/composables/useAccess'
import { groupSourceOf } from './groupSource'
import HeldRolesField from './HeldRolesField.vue'
import { roleSourceOf } from './roleSource'
import { useHeldRoles } from './useHeldRoles'

/**
 * The access of one person, a member of the organization or a user of an application: the groups they are in,
 * each with the roles it holds, and the roles given to the person directly, which a member who manages access
 * ticks and unticks.
 */
const props = withDefaults(defineProps<{
  /** The person's id. */
  userId: string
  /** The application the person is a user of; left out for a member of the organization. */
  applicationId?: string
  /** Classes of the section's icon tile, one of TINTS. */
  tint: string
  /** How a resource a role was granted on is named; by its type and id when left out. */
  resourceLabel?: (resource: Resource) => string
}>(), {
  resourceLabel: (resource: Resource) => `${typeLabel(resource.type)} ${resource.id}`
})

const toast = useToast()
const manages = useManagesAccess(() => props.applicationId)
const held = useHeldRoles(() => props.applicationId)

const groups = ref<Group[]>([])
// the grants made to groups across the application, or on the organization
const groupGrants = ref<Grant[]>([])
// the ids of the groups the person was in when read, and of the ones ticked
const memberOf = ref<string[]>([])
const tickedGroups = ref<string[]>([])
const loading = ref(true)
const loadError = ref<string | null>(null)
const saving = ref(false)

const subject = computed<Subject>(() => ({ type: SubjectType.USER, id: props.userId }))
const joined = computed(() => tickedGroups.value.filter(id => !memberOf.value.includes(id)))
const left = computed(() => memberOf.value.filter(id => !tickedGroups.value.includes(id)))
const changed = computed(() => held.changed || joined.value.length > 0 || left.value.length > 0)

// only the latest load's answer is kept, so the drawer stepping to another person shows that person's access
let loads = 0

watch(() => [props.userId, props.applicationId], load, { immediate: true })

async function load(): Promise<void> {
  const thisLoad = ++loads
  const groupSource = groupSourceOf(props.applicationId)
  loading.value = true
  loadError.value = null
  try {
    const [found, made, ids] = await Promise.all([
      groupSource.findGroups(),
      roleSourceOf(props.applicationId).findHomeGrants(),
      groupSource.findGroupsOf(props.userId),
      held.load(subject.value)
    ])
    if (thisLoad === loads) {
      groups.value = [...found].sort((a, b) => Number(b.defaultGroup) - Number(a.defaultGroup) || a.name.localeCompare(b.name))
      groupGrants.value = made.filter(grant => grant.subject.type === SubjectType.GROUP)
      memberOf.value = ids
      tickedGroups.value = [...ids]
    }
  } catch (err) {
    if (thisLoad === loads) {
      loadError.value = errorMessage(err, 'Failed to load their access')
    }
  } finally {
    if (thisLoad === loads) {
      loading.value = false
    }
  }
}

function rolesOf(group: Group): string[] {
  return groupGrants.value.filter(grant => grant.subject.id === group.id).map(grant => grant.roleId)
}

async function save(): Promise<void> {
  const groupSource = groupSourceOf(props.applicationId)
  saving.value = true
  try {
    await Promise.all([
      ...joined.value.map(groupId => groupSource.addMember(groupId, props.userId)),
      ...left.value.map(groupId => groupSource.removeMember(groupId, props.userId)),
      held.apply(subject.value)
    ])
    toast.add({ severity: 'success', summary: 'Access saved', life: 4000 })
  } catch (err) {
    showErrorToast(toast, 'Not all of the access was saved', err, { life: 8000 })
  } finally {
    saving.value = false
    // what was saved and what was not both show as the stores hold them
    await load()
  }
}
</script>
