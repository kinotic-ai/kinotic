<template>
  <Message v-if="loadError" severity="error" :closable="false">{{ loadError }}</Message>
  <div v-else-if="loading" class="flex flex-col gap-2">
    <Skeleton v-for="n in 3" :key="n" height="2.25rem" />
  </div>
  <form v-else :id="formId" class="flex flex-col gap-4" @submit.prevent="save">
    <DashboardSection :icon="UsersRound" :tint="tint" title="Groups"
                      :description="applicationId ? 'The user holds every role of the groups they are in.' : 'The member holds every role of the groups they are in.'">
      <PickedList v-model="pickedGroups" :options="groups" add-placeholder="Add to a group" empty-text="In no group yet"
                  :none-left-text="groups.length === 0 ? 'No groups yet. Create one on the Groups page.' : 'In every group already'" :disabled="disabled">
        <template #item="{ item }">
          <span class="flex min-w-0 flex-col gap-1">
            <span class="flex items-center gap-2 text-sm text-surface-950 dark:text-surface-0">
              <span class="truncate">{{ item.name }}</span>
              <Tag v-if="item.defaultGroup" value="Default" severity="secondary" class="shrink-0 !text-[10px]" />
            </span>
            <span v-if="rolesOf(item).length > 0" class="flex flex-wrap gap-1">
              <TableChip v-for="roleId in rolesOf(item)" :key="roleId">{{ held.roleName(roleId) }}</TableChip>
            </span>
            <span v-else class="text-xs text-muted-color">Holds no role yet</span>
          </span>
        </template>
      </PickedList>
    </DashboardSection>
    <HeldRolesField :held="held" label="Roles given directly" :tint="tint" :resource-label="resourceLabel" :disabled="disabled"
                    :hint="applicationId ? `Held by this user alone, on top of what their groups give. ${TENANT_REACH}`
                                         : 'Held by this member alone, on the organization and everything inside it, on top of what their groups give.'" />
  </form>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Tag from 'primevue/tag'
import { useToast } from 'primevue/usetoast'
import { UsersRound } from '@lucide/vue'
import { type Grant, type Group, type Resource, type Subject, SubjectType } from '@kinotic-ai/management-api'
import { DashboardSection, PickedList, TableChip, errorMessage, settleAll, showErrorToast, typeLabel } from '@kinotic-ai/frontend-common'
import { TENANT_REACH, groupSourceOf } from './groupSource'
import HeldRolesField from './HeldRolesField.vue'
import { roleSourceOf } from './roleSource'
import { useHeldRoles } from './useHeldRoles'

/**
 * The access of one person, a member of the organization or a user of an application, as two cards: the groups
 * they are in, each with the roles it holds, and the roles given to the person directly. It is a form, which adds
 * and removes both: a submit button elsewhere on the page names it by `formId`, and reads `saving` and `canSave`
 * from it.
 */
const props = withDefaults(defineProps<{
  /** The id of the form element, which the submit button names. */
  formId: string
  /** The person's id. */
  userId: string
  /** The application the person is a user of; left out for a member of the organization. */
  applicationId?: string
  /** Classes of the cards' icon tiles, one of TINTS. */
  tint: string
  /** How a resource a role was granted on is named; by its type and id when left out. */
  resourceLabel?: (resource: Resource) => string
  /** Shows the access without letting it be changed. */
  disabled?: boolean
}>(), {
  resourceLabel: (resource: Resource) => `${typeLabel(resource.type)} ${resource.id}`
})

const emit = defineEmits<{
  /** All of the access was saved. */
  (e: 'saved'): void
}>()

const toast = useToast()
const held = useHeldRoles(() => props.applicationId)

const groups = ref<Group[]>([])
// the grants made to groups across the application, or on the organization
const groupGrants = ref<Grant[]>([])
// the ids of the groups the person was in when read, and of the ones picked
const memberOf = ref<string[]>([])
const pickedGroups = ref<string[]>([])
const loading = ref(true)
const loadError = ref<string | null>(null)
const saving = ref(false)

const subject = computed<Subject>(() => ({ type: SubjectType.USER, id: props.userId }))
const joined = computed(() => pickedGroups.value.filter(id => !memberOf.value.includes(id)))
const left = computed(() => memberOf.value.filter(id => !pickedGroups.value.includes(id)))
const canSave = computed(() => !props.disabled && !loading.value && (held.changed || joined.value.length > 0 || left.value.length > 0))

defineExpose({ saving, canSave })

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
      pickedGroups.value = [...ids]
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
  if (!canSave.value) {
    return
  }
  const groupSource = groupSourceOf(props.applicationId)
  saving.value = true
  try {
    await settleAll([
      ...joined.value.map(groupId => groupSource.addMember(groupId, props.userId)),
      ...left.value.map(groupId => groupSource.removeMember(groupId, props.userId)),
      held.plan()(subject.value)
    ])
    toast.add({ severity: 'success', summary: 'Access saved', life: 4000 })
    emit('saved')
  } catch (err) {
    showErrorToast(toast, 'Not all of the access was saved', err, { life: 8000 })
  } finally {
    saving.value = false
    // what was saved and what was not both show as the stores hold them
    await load()
  }
}
</script>
