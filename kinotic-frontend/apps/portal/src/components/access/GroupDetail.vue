<template>
  <div class="flex flex-col gap-4">
    <div class="flex items-center gap-4 rounded-xl border border-surface-200 bg-surface-0 p-5 dark:border-surface-700 dark:bg-surface-800/30">
      <InitialsTile :name="group.name" :index="index" size="lg" />
      <div class="min-w-0 flex-1">
        <div class="flex items-center gap-2">
          <h2 class="truncate text-lg font-semibold text-surface-950 dark:text-surface-0">{{ group.name }}</h2>
          <Tag v-if="group.defaultGroup" value="Default" severity="secondary" />
        </div>
        <p class="mt-0.5 text-sm text-muted-color">{{ group.description || summary }}</p>
      </div>
      <Button v-if="canManage" label="Edit" icon="pi pi-pencil" severity="secondary" outlined class="shrink-0" @click="emit('edit')" />
    </div>

    <Message v-if="rolesError" severity="error" :closable="false">{{ rolesError }}</Message>
    <div v-else-if="loadingRoles" class="flex flex-col gap-2">
      <Skeleton v-for="n in 3" :key="n" height="2.25rem" />
    </div>
    <HeldRolesField v-else :held="held" label="Roles" :hint="groupRolesHint(group, applicationId)" :tint="tint" :resource-label="resourceLabel" disabled />

    <GroupMembersCard :group="group" :application-id="applicationId" :tint="tint" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Tag from 'primevue/tag'
import { type Group, type Resource, SubjectType } from '@kinotic-ai/management-api'
import { InitialsTile, errorMessage, latestOnly } from '@kinotic-ai/frontend-common'
import GroupMembersCard from './GroupMembersCard.vue'
import { groupRolesHint } from './groupSource'
import HeldRolesField from './HeldRolesField.vue'
import { useHeldRoles } from './useHeldRoles'

/**
 * One group of the organization, or of an application, as its row opens it: its name and description, the roles
 * it holds, on the whole application or organization and on one part alone, and its members. A member who manages
 * access is offered the group's editor.
 */
const props = defineProps<{
  group: Group
  /** The application whose group it is; left out for the organization's. */
  applicationId?: string
  /** Classes of the cards' icon tiles, one of TINTS. */
  tint: string
  /** The group's place in the list, which picks the avatar's colour as the list does. */
  index: number
  /** Whether the member may change the group, its roles and its members. */
  canManage: boolean
  /** How a resource a role was granted on is named. */
  resourceLabel: (resource: Resource) => string
}>()

const emit = defineEmits<{
  /** The Edit button was pressed. */
  (e: 'edit'): void
}>()

const held = useHeldRoles(() => props.applicationId)
const loadingRoles = ref(true)
const rolesError = ref<string | null>(null)

const summary = computed(() => props.applicationId ? 'A group of the application\'s users.' : 'A group of the organization\'s members.')

// only the latest read of the roles is kept, so the drawer stepping to another group shows that group's roles
const startRolesLoad = latestOnly()

async function loadRoles(): Promise<void> {
  const isLatest = startRolesLoad()
  loadingRoles.value = true
  rolesError.value = null
  try {
    await held.load({ type: SubjectType.GROUP, id: props.group.id! })
  } catch (err) {
    if (isLatest()) {
      rolesError.value = errorMessage(err, 'Failed to load the group\'s roles')
    }
  } finally {
    if (isLatest()) {
      loadingRoles.value = false
    }
  }
}

// the drawer steps from one group to the next, so the read starts again with each group
watch([() => props.group.id, () => props.applicationId], () => { void loadRoles() }, { immediate: true })
</script>
