<template>
  <FormDrawer :visible="visible" :title="group?.id ? 'Edit group' : 'New group'"
              description="A group collects people and holds roles: every member holds every role the group does."
              @close="emit('update:visible', false)">
    <form id="group-form" class="flex flex-col gap-4" @submit.prevent="submit">
      <DashboardSection :icon="Info" :tint="tint" title="About" description="What the group is called and who it is for.">
        <div class="flex flex-col gap-5 p-5">
          <div>
            <label for="group-name" class="mb-2 block text-sm font-medium">Name</label>
            <InputText id="group-name" v-model="name" placeholder="QA" autocomplete="off" autofocus class="w-full" />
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
      <HeldRolesField v-else :held="held" label="Roles" :hint="rolesHint" :tint="tint" :resource-label="resourceLabel" />
    </form>

    <template #footer>
      <Button type="button" label="Cancel" severity="secondary" outlined @click="emit('update:visible', false)" />
      <Button type="submit" form="group-form" :label="group?.id ? 'Save' : 'Create group'" icon="pi pi-check" :loading="saving"
              :disabled="name.trim() === '' || loading || loadError !== null" />
    </template>
  </FormDrawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Textarea from 'primevue/textarea'
import { useToast } from 'primevue/usetoast'
import { Group, type Resource, type Subject, SubjectType } from '@kinotic-ai/management-api'
import { Info } from '@lucide/vue'
import { DashboardSection, FormDrawer, TINTS, errorMessage, showErrorToast } from '@kinotic-ai/frontend-common'
import { groupSourceOf } from './groupSource'
import HeldRolesField from './HeldRolesField.vue'
import { useHeldRoles } from './useHeldRoles'

/**
 * Creates or edits a group: its name, its description and the roles it holds. A role ticked is granted to the
 * group on the whole application, or on the organization for an organization's group, and one unticked is
 * revoked there. The roles the group was granted on one part alone, such as one tenant or one project, are
 * listed and can be removed.
 */
const props = defineProps<{
  visible: boolean
  /** The group to edit, or null for a new one. */
  group: Group | null
  /** The application whose group it is; left out for the organization's. */
  applicationId?: string
  /** How a resource a role was granted on is named. */
  resourceLabel: (resource: Resource) => string
}>()

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
  /** The group, or the roles it holds, changed. */
  (e: 'saved'): void
}>()

const toast = useToast()
const held = useHeldRoles(() => props.applicationId)
const name = ref('')
const description = ref('')
const saving = ref(false)
const loading = ref(false)
const loadError = ref<string | null>(null)

const tint = computed(() => props.applicationId ? TINTS.blue : TINTS.green)

// counts the times the drawer opened, so a load or a save that completes after the drawer was closed and opened
// again leaves the editor it did not start as it is
let opening = 0

const rolesHint = computed(() => {
  let ret: string
  if (!props.applicationId) {
    ret = 'Every member holds the ticked roles on the organization and everything inside it.'
  } else if (props.group?.defaultGroup) {
    ret = 'Every user joins this group when created, so the ticked roles are what a new user starts with, each within their own tenant.'
  } else {
    ret = 'Every member holds the ticked roles across the application, each within their own tenant.'
  }
  return ret
})

watch(() => props.visible, visible => {
  if (visible) {
    opening++
    name.value = props.group?.name ?? ''
    description.value = props.group?.description ?? ''
    void load(opening)
  }
})

function subjectOf(groupId: string): Subject {
  return { type: SubjectType.GROUP, id: groupId }
}

async function load(thisOpening: number): Promise<void> {
  loading.value = true
  loadError.value = null
  try {
    await held.load(props.group?.id ? subjectOf(props.group.id) : null)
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
  const existed = !!props.group?.id
  const applyRoles = held.plan()
  saving.value = true
  try {
    const group = Object.assign(new Group(), props.group ?? {}, { name: name.value.trim(), description: description.value.trim() || null })
    const saved = await groupSourceOf(props.applicationId).saveGroup(group)
    try {
      await applyRoles(subjectOf(saved.id!))
      toast.add({ severity: 'success', summary: existed ? 'Group saved' : 'Group created', life: 4000 })
    } catch (err) {
      showErrorToast(toast, 'The group was saved, but not all of its roles', err, { life: 8000 })
    }
    emit('saved')
    if (thisOpening === opening) {
      emit('update:visible', false)
    }
  } catch (err) {
    showErrorToast(toast, 'Failed to save group', err, { life: 8000 })
  } finally {
    saving.value = false
  }
}
</script>
