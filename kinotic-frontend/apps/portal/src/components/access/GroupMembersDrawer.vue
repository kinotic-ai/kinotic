<template>
  <FormDrawer :visible="visible" :title="group?.name ?? 'Group'"
              :description="group?.defaultGroup
                  ? 'Every user joins this group when created, so its roles are what a new user starts with. A user taken out keeps only the roles granted elsewhere.'
                  : 'Who is in the group. A grant made to the group reaches whoever is in it at the time.'"
              @close="emit('update:visible', false)">
    <DashboardSection :icon="UsersRound" :tint="tint" title="Members" :count="loading ? undefined : members.length">
      <form v-if="canManage" id="group-member-form" class="flex gap-2 border-b border-surface-100 px-5 py-4 dark:border-surface-800" @submit.prevent="add">
        <SubjectPicker v-model="adding" :sources="[addable]" placeholder="Add a member" empty-message="No member to add matches"
                       class="min-w-0 flex-1" />
        <Button type="submit" label="Add" icon="pi pi-plus" :loading="busy" :disabled="!adding" />
      </form>

      <div v-if="loading" class="flex flex-col gap-2 p-5">
        <Skeleton v-for="n in 2" :key="n" height="2.5rem" />
      </div>
      <p v-else-if="members.length === 0" class="px-5 py-8 text-center text-sm text-muted-color">
        Nobody is in the group yet.
      </p>
      <ul v-else class="divide-y divide-surface-100 dark:divide-surface-800">
        <li v-for="(member, index) in members" :key="member.id ?? index" class="flex items-center gap-3 px-5 py-2.5">
          <InitialsTile :name="member.displayName || member.email" :index="index" />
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

    <template #footer>
      <Button type="button" label="Done" severity="secondary" outlined @click="emit('update:visible', false)" />
    </template>
  </FormDrawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Button from 'primevue/button'
import Skeleton from 'primevue/skeleton'
import { useToast } from 'primevue/usetoast'
import type { Group, UserParticipantIdentity } from '@kinotic-ai/management-api'
import { UsersRound } from '@lucide/vue'
import { DashboardSection, FormDrawer, InitialsTile, TINTS, latestOnly, showErrorToast } from '@kinotic-ai/frontend-common'
import { type SubjectOption, SubjectPicker, type SubjectSource } from '@kinotic-ai/frontend-common/management'
import { groupSourceOf } from './groupSource'

/** The members of a group, with adding and removing for a member who manages the access the group is part of. */
const props = defineProps<{
  visible: boolean
  group: Group | null
  /** The application whose group it is; left out for the organization's. */
  applicationId?: string
  /** Whether the member may add to the group and remove from it. */
  canManage: boolean
  /** Who can be added, as the picker offers them: the organization's members, or the application's users. */
  candidates: SubjectOption[]
  /** Finds those who can be added matching a name or an email, for one the candidates do not hold. */
  searchCandidates: (text: string) => Promise<SubjectOption[]>
}>()

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
}>()

const toast = useToast()
const source = computed(() => groupSourceOf(props.applicationId))
const tint = computed(() => props.applicationId ? TINTS.blue : TINTS.green)
const members = ref<UserParticipantIdentity[]>([])
// what reads the members after the ones listed, or null when all of them are
const next = ref<string | null>(null)
const loading = ref(false)
const loadingMore = ref(false)
const busy = ref(false)
const adding = ref<SubjectOption | null>(null)
// the ids of the members whose removal is in flight, so a second click sends nothing
const removing = ref(new Set<string>())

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

watch(() => [props.visible, props.group?.id], ([visible]) => {
  if (visible && props.group?.id) {
    void load()
  }
})

// The drawer may be opened for another group while a read is in flight, so the list is emptied as a read starts
// and only the latest read's answer, or failure, reaches it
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
    const found = await source.value.findMembers(props.group!.id!, null)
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
  if (!props.group?.id || next.value === null || loadingMore.value) {
    return
  }
  // a read from the start, which the drawer opened for another group makes too, replaces the list these members follow
  const follows = listKept
  loadingMore.value = true
  try {
    const found = await source.value.findMembers(props.group.id, next.value)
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
  if (!adding.value || !props.group?.id) {
    return
  }
  busy.value = true
  try {
    await source.value.addMember(props.group.id, adding.value.subject.id)
    await load()
  } catch (err) {
    showErrorToast(toast, 'Failed to add the member', err, { life: 8000 })
  } finally {
    busy.value = false
  }
}

async function remove(member: UserParticipantIdentity): Promise<void> {
  if (!props.group?.id || !member.id || removing.value.has(member.id)) {
    return
  }
  const groupId = props.group.id
  removing.value = new Set(removing.value).add(member.id)
  try {
    await source.value.removeMember(groupId, member.id)
    // the drawer may show another group by now, whose list this member stays in
    if (props.group?.id === groupId) {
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
    const next = new Set(removing.value)
    next.delete(member.id)
    removing.value = next
  }
}
</script>
