<template>
  <FormDrawer :visible="visible" title="Grant access" :description="description" @close="emit('update:visible', false)">
    <form :id="formId" class="flex flex-col gap-4" @submit.prevent="submit">
      <DashboardSection :icon="UserRound" :tint="tint" title="Who" description="Who is given the role.">
        <div class="flex flex-col gap-3 p-5">
          <SelectButton v-model="tabLabel" :options="tabs.map(tab => tab.label)" :allow-empty="false" aria-label="What is given the role" />
          <SubjectPicker v-model="picked" :sources="tab ? [tab] : []" :placeholder="tab?.placeholder ?? ''"
                         :empty-message="tab?.emptyMessage ?? ''" />
        </div>
      </DashboardSection>
      <slot />
      <DashboardSection :icon="ShieldCheck" :tint="tint" title="Role" :description="roleHint">
        <div class="p-5">
          <!-- The list takes the field's width as its least width, so a width of none keeps it as wide as the field
               and inside the drawer; a summary longer than that is cut off -->
          <Select v-model="roleId" :options="roles" option-label="name" option-value="id" filter placeholder="Choose a role"
                  aria-label="Role" class="w-full" overlay-class="!w-0">
            <template #option="{ option }">
              <div class="flex min-w-0 flex-col">
                <span class="flex items-center gap-2 text-sm">
                  <span class="truncate">{{ option.name }}</span>
                  <Tag v-if="option.builtIn" value="Built-in" severity="secondary" class="shrink-0 !text-[10px]" />
                </span>
                <span class="truncate text-xs text-muted-color">{{ summarizeRole(option) }}</span>
              </div>
            </template>
          </Select>
        </div>
      </DashboardSection>
    </form>

    <template #footer>
      <Button type="button" label="Cancel" severity="secondary" outlined @click="emit('update:visible', false)" />
      <Button type="submit" :form="formId" label="Grant" icon="pi pi-check" :loading="granting" :disabled="!picked || !roleId || !ready" />
    </template>
  </FormDrawer>
</template>

<script setup lang="ts">
import { computed, ref, useId, watch } from 'vue'
import Button from 'primevue/button'
import Select from 'primevue/select'
import SelectButton from 'primevue/selectbutton'
import Tag from 'primevue/tag'
import { useToast } from 'primevue/usetoast'
import { ShieldCheck, UserRound } from '@lucide/vue'
import type { Grant, RoleDefinition, Subject } from '@kinotic-ai/management-api'
import DashboardSection from '../DashboardSection.vue'
import FormDrawer from '../FormDrawer.vue'
import { showErrorToast } from '../../util/helpers'
import { summarizeRole } from '../../util/access'
import type { SubjectOption } from './SubjectOption'
import SubjectPicker from './SubjectPicker.vue'
import type { SubjectPickerTab } from './SubjectPickerTab'

/**
 * Grants a role to a subject picked from one of the picker's tabs, through the given grant call: a card for who is
 * given the role and a card for the role. The default slot sits between the two, for the cards saying where the
 * grant is made.
 */
const props = withDefaults(defineProps<{
  visible: boolean
  description: string
  /** Classes of the cards' icon tiles, one of TINTS. */
  tint: string
  /** The tabs of the subject picker, the first shown when the drawer opens. */
  tabs: SubjectPickerTab[]
  /** The roles offered. */
  roles: RoleDefinition[]
  /** What the picked role reaches, shown under the role card's title. */
  roleHint?: string
  /** Whether everything the slot asks for is picked. */
  ready?: boolean
  grant: (subject: Subject, roleId: string) => Promise<Grant>
}>(), {
  roleHint: undefined,
  ready: true
})

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
  (e: 'granted', grant: Grant): void
}>()

const toast = useToast()
const formId = useId()
const tabLabel = ref(props.tabs[0]?.label ?? '')
const picked = ref<SubjectOption | null>(null)
const roleId = ref<string | null>(null)
const granting = ref(false)

const tab = computed(() => props.tabs.find(candidate => candidate.label === tabLabel.value) ?? props.tabs[0])

// counts the times the drawer opened, so a grant that completes after the drawer was closed and opened again
// leaves the picks it did not start open
let opening = 0

watch(() => props.visible, visible => {
  if (visible) {
    opening++
    tabLabel.value = props.tabs[0]?.label ?? ''
    picked.value = null
    roleId.value = null
  }
})

// a subject of one tab is not one of another, so switching the tab clears the pick
watch(tabLabel, () => { picked.value = null })

async function submit(): Promise<void> {
  if (!picked.value || !roleId.value || !props.ready) {
    return
  }
  const thisOpening = opening
  granting.value = true
  try {
    const grant = await props.grant(picked.value.subject, roleId.value)
    toast.add({ severity: 'success', summary: 'Access granted', life: 4000 })
    emit('granted', grant)
    if (thisOpening === opening) {
      emit('update:visible', false)
    }
  } catch (err) {
    showErrorToast(toast, 'Failed to grant access', err, { life: 8000 })
  } finally {
    granting.value = false
  }
}
</script>
