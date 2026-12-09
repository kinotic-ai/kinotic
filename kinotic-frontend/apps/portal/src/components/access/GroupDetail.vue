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
    </div>

    <form class="flex flex-col gap-4" @submit.prevent="save">
      <DashboardSection :icon="Info" :tint="tint" title="About" description="What the group is called and who it is for.">
        <div class="flex flex-col gap-5 p-5">
          <div>
            <label for="group-detail-name" class="mb-2 block text-sm font-medium">Name</label>
            <InputText id="group-detail-name" v-model="name" placeholder="Group name" autocomplete="off" :disabled="!canManage" class="w-full" />
          </div>
          <div>
            <label for="group-detail-description" class="mb-2 flex items-center justify-between text-sm font-medium">
              Description
              <span class="text-xs font-normal text-muted-color">Optional</span>
            </label>
            <Textarea id="group-detail-description" v-model="description" rows="2" auto-resize placeholder="Who is in it" :disabled="!canManage" class="w-full" />
          </div>
        </div>
      </DashboardSection>

      <Message v-if="rolesError" severity="error" :closable="false">{{ rolesError }}</Message>
      <div v-else-if="loadingRoles" class="flex flex-col gap-2">
        <Skeleton v-for="n in 3" :key="n" height="2.25rem" />
      </div>
      <HeldRolesField v-else :held="held" label="Roles" :hint="rolesHint" :tint="tint" :resource-label="resourceLabel" :disabled="!canManage" />

      <div v-if="canManage" class="flex justify-end">
        <Button type="submit" label="Save group" icon="pi pi-check" size="small" :loading="saving" :disabled="!canSave" />
      </div>
    </form>

    <DashboardSection :icon="UsersRound" :tint="tint" title="Members" :count="loading ? undefined : members.length"
                      :description="group.defaultGroup
                          ? 'Every user joins this group when created. A user taken out keeps only the roles granted elsewhere.'
                          : 'Who is in the group. A role the group holds reaches whoever is in it at the time.'">
      <form v-if="canManage" class="flex gap-2 border-b border-surface-100 px-5 py-4 dark:border-surface-800" @submit.prevent="add">
        <SubjectPicker v-model="adding" :sources="[addable]" placeholder="Add a member" empty-message="No member to add matches"
                       class="min-w-0 flex-1" />
        <Button type="submit" label="Add" icon="pi pi-plus" :loading="busy" :disabled="!adding" />
      </form>

      <div v-if="loading" class="flex flex-col gap-2 p-5">
        <Skeleton v-for="n in 2" :key="n" height="2.5rem" />
      </div>
      <EmptyChartCharacter v-else-if="members.length === 0" class="py-6" title="Nobody is in the group yet"
                           :hint="canManage ? 'Add a member above.' : 'An administrator can add members.'" />
      <ul v-else class="divide-y divide-surface-100 dark:divide-surface-800">
        <li v-for="(member, position) in members" :key="member.id ?? position" class="flex items-center gap-3 px-5 py-2.5">
          <InitialsTile :name="member.displayName || member.email" :index="position" />
          <span class="flex min-w-0 flex-1 flex-col">
            <span class="truncate text-sm text-surface-950 dark:text-surface-0">{{ member.displayName || member.email }}</span>
            <span v-if="member.displayName" class="truncate text-xs text-muted-color">{{ member.email }}</span>
          </span>
          <Button v-if="canManage" icon="pi pi-times" size="small" severity="danger" text aria-label="Remove from group"
                  v-tooltip.top="'Remove from group'" :loading="removing.has(member.id ?? '')" @click="remove(member)" />
        </li>
      </ul>
      <div v-if="next" class="flex justify-center border-t border-surface-100 py-3 dark:border-surface-800">
        <Button label="Load more" severity="secondary" outlined size="small" :loading="loadingMore" @click="loadMore" />
      </div>
    </DashboardSection>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Tag from 'primevue/tag'
import Textarea from 'primevue/textarea'
import { useToast } from 'primevue/usetoast'
import { Group, type Resource, type Subject, SubjectType, type UserParticipantIdentity } from '@kinotic-ai/management-api'
import { Info, UsersRound } from '@lucide/vue'
import { DashboardSection, EmptyChartCharacter, InitialsTile, errorMessage, latestOnly, settleAll, showErrorToast } from '@kinotic-ai/frontend-common'
import { type SubjectOption, SubjectPicker, type SubjectSource } from '@kinotic-ai/frontend-common/management'
import { groupSourceOf } from './groupSource'
import HeldRolesField from './HeldRolesField.vue'
import { useHeldRoles } from './useHeldRoles'

/**
 * One group of the organization, or of an application: its name and description, the roles it holds and its
 * members, all changed here by a member who manages access. A role added is granted to
 * the group on the whole application, or on the organization, and one removed is revoked there; the roles the
 * group was granted on one part alone, such as one tenant or one project, are listed and can be removed.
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
  /** Who can be added, as the picker offers them: the organization's members, or the application's users. */
  candidates: SubjectOption[]
  /** Finds those who can be added matching a name or an email, for one the candidates do not hold. */
  searchCandidates: (text: string) => Promise<SubjectOption[]>
}>()

const emit = defineEmits<{
  /** The group, or the roles it holds, changed. */
  (e: 'changed'): void
}>()

const toast = useToast()
const source = computed(() => groupSourceOf(props.applicationId))
const held = useHeldRoles(() => props.applicationId)
const loadingRoles = ref(true)
const rolesError = ref<string | null>(null)
const name = ref('')
const description = ref('')
const saving = ref(false)
const members = ref<UserParticipantIdentity[]>([])
// what reads the members after the ones listed, or null when all of them are
const next = ref<string | null>(null)
const loading = ref(false)
const loadingMore = ref(false)
const busy = ref(false)
const adding = ref<SubjectOption | null>(null)
// the ids of the members whose removal is in flight, so a second click sends nothing
const removing = ref(new Set<string>())

const subject = computed<Subject>(() => ({ type: SubjectType.GROUP, id: props.group.id! }))

const aboutChanged = computed(() => name.value.trim() !== props.group.name || description.value.trim() !== (props.group.description ?? ''))
const canSave = computed(() => name.value.trim() !== '' && (aboutChanged.value || held.changed))

const summary = computed(() => props.applicationId ? 'A group of the application\'s users.' : 'A group of the organization\'s members.')

const rolesHint = computed(() => {
  let ret: string
  if (!props.applicationId) {
    ret = 'Every member holds these roles on the organization and everything inside it.'
  } else if (props.group.defaultGroup) {
    ret = 'Every user joins this group when created, so these roles are what a new user starts with, each within their own tenant.'
  } else {
    ret = 'Every member holds these roles across the application, each within their own tenant.'
  }
  return ret
})

// the members the picker offers, listed and searched: whoever is listed as in the group is left out
const addable = computed<SubjectSource>(() => ({
  label: 'Members',
  options: outside(props.candidates),
  search: async text => outside(await props.searchCandidates(text))
}))

// Reads the group's members as it is called, so a search that answers after the members were read again leaves out
// whoever is in the group by then
function outside(options: SubjectOption[]): SubjectOption[] {
  const inGroup = new Set(members.value.map(member => member.id))
  return options.filter(option => !inGroup.has(option.subject.id))
}

// only the latest read of the roles is kept, so the drawer stepping to another group shows that group's roles
const startRolesLoad = latestOnly()

async function loadRoles(): Promise<void> {
  const isLatest = startRolesLoad()
  loadingRoles.value = true
  rolesError.value = null
  try {
    await held.load(subject.value)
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

async function save(): Promise<void> {
  if (!canSave.value) {
    return
  }
  // the drawer can step to another group while this one is saved, so the changes and the group are taken first
  const saved = subject.value
  const requests: Promise<unknown>[] = []
  if (aboutChanged.value) {
    requests.push(source.value.saveGroup(Object.assign(new Group(), props.group, { name: name.value.trim(), description: description.value.trim() || null })))
  }
  const rolesChanged = held.changed
  if (rolesChanged) {
    requests.push(held.plan()(saved))
  }
  saving.value = true
  try {
    await settleAll(requests)
    toast.add({ severity: 'success', summary: 'Group saved', life: 4000 })
  } catch (err) {
    showErrorToast(toast, 'Not all of the group was saved', err, { life: 8000 })
  } finally {
    saving.value = false
    emit('changed')
    // what was saved and what was not both show as the store holds them
    if (rolesChanged && saved.id === props.group.id) {
      await loadRoles()
    }
  }
}

// The drawer may step to another group while a read is in flight, so the list is emptied as a read starts and only
// the latest read's answer, or failure, reaches it
const startLoad = latestOnly()
// Whether the list still holds what the latest read from the start gave, which a page read after it follows
let listKept: () => boolean = () => false

async function load(): Promise<void> {
  const isLatest = startLoad()
  listKept = isLatest
  loading.value = true
  adding.value = null
  members.value = []
  next.value = null
  try {
    const found = await source.value.findMembers(props.group.id!, null)
    if (isLatest()) {
      members.value = found.members
      next.value = found.next
    }
  } catch (err) {
    if (isLatest()) {
      showErrorToast(toast, 'Failed to load the group\'s members', err, { life: 8000 })
    }
  } finally {
    if (isLatest()) {
      loading.value = false
    }
  }
}

async function loadMore(): Promise<void> {
  if (next.value === null || loadingMore.value) {
    return
  }
  // a read from the start, which the drawer stepping to another group makes too, replaces the list these members follow
  const follows = listKept
  loadingMore.value = true
  try {
    const found = await source.value.findMembers(props.group.id!, next.value)
    if (follows()) {
      members.value = [...members.value, ...found.members]
      next.value = found.next
    }
  } catch (err) {
    if (follows()) {
      showErrorToast(toast, 'Failed to load more of the group\'s members', err, { life: 8000 })
    }
  } finally {
    loadingMore.value = false
  }
}

async function add(): Promise<void> {
  if (!adding.value) {
    return
  }
  busy.value = true
  try {
    await source.value.addMember(props.group.id!, adding.value.subject.id)
    await load()
  } catch (err) {
    showErrorToast(toast, 'Failed to add the member', err, { life: 8000 })
  } finally {
    busy.value = false
  }
}

async function remove(member: UserParticipantIdentity): Promise<void> {
  if (!member.id || removing.value.has(member.id)) {
    return
  }
  const groupId = props.group.id!
  removing.value = new Set(removing.value).add(member.id)
  try {
    await source.value.removeMember(groupId, member.id)
    // the drawer may show another group by now, whose list this member stays in
    if (props.group.id === groupId) {
      if (loading.value) {
        // a read in flight may have been answered before the removal, so it is made again
        void load()
      } else {
        members.value = members.value.filter(listed => listed.id !== member.id)
      }
    }
  } catch (err) {
    showErrorToast(toast, 'Failed to remove the member', err, { life: 8000 })
  } finally {
    const remaining = new Set(removing.value)
    remaining.delete(member.id)
    removing.value = remaining
  }
}

// the drawer steps from one group to the next, so the form and both reads start again with each group; the same
// group read again after a save keeps what is typed
watch([() => props.group.id, () => props.applicationId], () => {
  name.value = props.group.name
  description.value = props.group.description ?? ''
  void loadRoles()
  void load()
}, { immediate: true })
</script>
