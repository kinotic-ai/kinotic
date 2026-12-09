<template>
  <FormDrawer :visible="visible" :title="group ? 'Edit group' : 'New group'"
              description="A group collects people and holds roles: every member holds every role the group does."
              @close="emit('update:visible', false)">
    <div class="flex flex-col gap-4">
      <form id="group-form" class="flex flex-col gap-4" @submit.prevent="submit">
        <DashboardSection :icon="Info" :tint="tint" title="About"
                          :description="group ? 'What the group is called and who it is for.'
                                              : 'What the group is called and who it is for. Its members are added once it is created.'">
          <div class="flex flex-col gap-5 p-5">
            <div>
              <label for="group-name" class="mb-2 block text-sm font-medium">Name</label>
              <InputText id="group-name" v-model="name" placeholder="Group name" autocomplete="off" autofocus class="w-full" />
            </div>
            <div>
              <label for="group-description" class="mb-2 flex items-center justify-between text-sm font-medium">
                Description
                <span class="text-xs font-normal text-muted-color">Optional</span>
              </label>
              <Textarea id="group-description" v-model="description" rows="2" auto-resize placeholder="Who is in it" class="w-full" />
            </div>
          </div>
        </DashboardSection>
        <Message v-if="loadError" severity="error" :closable="false">{{ loadError }}</Message>
        <div v-else-if="loading" class="flex flex-col gap-2">
          <Skeleton v-for="n in 3" :key="n" height="2.25rem" />
        </div>
        <HeldRolesField v-else :held="held" label="Roles" :hint="groupRolesHint(group, applicationId)" :tint="tint" :resource-label="resourceLabel" />
      </form>

      <!-- outside the form above: the card has a form of its own, which adds a member -->
      <GroupMembersCard v-if="group" :group="group" :application-id="applicationId" :tint="tint" :candidates="candidates"
                        @changed="emit('membersChanged')" />
    </div>

    <template #footer>
      <Button type="button" label="Cancel" severity="secondary" outlined @click="emit('update:visible', false)" />
      <Button type="submit" form="group-form" :label="group ? 'Save group' : 'Create group'" icon="pi pi-check" :loading="saving"
              :disabled="name.trim() === '' || loading || loadError !== null" />
    </template>
  </FormDrawer>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Textarea from 'primevue/textarea'
import { useToast } from 'primevue/usetoast'
import { Group, type Resource, SubjectType } from '@kinotic-ai/management-api'
import { Info } from '@lucide/vue'
import { DashboardSection, FormDrawer, errorMessage, showErrorToast } from '@kinotic-ai/frontend-common'
import type { SubjectSource } from '@kinotic-ai/frontend-common/management'
import GroupMembersCard from './GroupMembersCard.vue'
import { groupRolesHint, groupSourceOf } from './groupSource'
import HeldRolesField from './HeldRolesField.vue'
import { useHeldRoles } from './useHeldRoles'

/**
 * Creates or edits a group: its name, its description and the roles it holds, saved together, and for a group
 * that exists its members. A role added is granted to the group on the whole application, or on the organization,
 * and one removed is revoked there; the roles the group was granted on one part alone, such as one tenant or one
 * project, are listed and can be removed.
 */
const props = defineProps<{
  visible: boolean
  /** The group to edit, or null for a new one. */
  group: Group | null
  /** The application whose group it is; left out for the organization's. */
  applicationId?: string
  /** Classes of the cards' icon tiles, one of TINTS. */
  tint: string
  /** How a resource a role was granted on is named. */
  resourceLabel: (resource: Resource) => string
  /** Who can be added to the group: the organization's members, or the application's users. */
  candidates: SubjectSource
}>()

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
  /** The group as created, with the roles picked for it granted. */
  (e: 'created', group: Group): void
  /** The group, or the roles it holds, was saved. */
  (e: 'saved'): void
  /** A member was added to the group or taken out of it. */
  (e: 'membersChanged'): void
}>()

const toast = useToast()
const held = useHeldRoles(() => props.applicationId)
const name = ref('')
const description = ref('')
const saving = ref(false)
const loading = ref(false)
const loadError = ref<string | null>(null)

// counts the times the drawer opened, so a load or a save that completes after the drawer was closed and opened
// again leaves the editor it did not start as it is
let opening = 0

watch(() => props.visible, visible => {
  if (visible) {
    opening++
    name.value = props.group?.name ?? ''
    description.value = props.group?.description ?? ''
    void load(opening)
  }
})

async function load(thisOpening: number): Promise<void> {
  loading.value = true
  loadError.value = null
  try {
    await held.load(props.group ? { type: SubjectType.GROUP, id: props.group.id! } : null)
  } catch (err) {
    if (thisOpening === opening) {
      loadError.value = errorMessage(err, 'Failed to load the group\'s roles')
    }
  } finally {
    if (thisOpening === opening) {
      loading.value = false
    }
  }
}

async function submit(): Promise<void> {
  if (name.value.trim() === '') {
    return
  }
  const thisOpening = opening
  // the drawer can be closed and opened for another group while this one is saved, so what the save needs of
  // the editor is taken before it starts
  const edited = props.group
  const applyRoles = held.plan()
  saving.value = true
  try {
    const group = Object.assign(new Group(), edited ?? {}, { name: name.value.trim(), description: description.value.trim() || null })
    const saved = await groupSourceOf(props.applicationId).saveGroup(group)
    try {
      await applyRoles({ type: SubjectType.GROUP, id: saved.id! })
      toast.add({ severity: 'success', summary: edited ? 'Group saved' : 'Group created', life: 4000 })
    } catch (err) {
      showErrorToast(toast, 'The group was saved, but not all of its roles', err, { life: 8000 })
    }
    if (edited) {
      emit('saved')
    } else {
      emit('created', saved)
    }
    if (thisOpening === opening) {
      emit('update:visible', false)
    }
  } catch (err) {
    showErrorToast(toast, edited ? 'Failed to save group' : 'Failed to create group', err, { life: 8000 })
  } finally {
    saving.value = false
  }
}
</script>
