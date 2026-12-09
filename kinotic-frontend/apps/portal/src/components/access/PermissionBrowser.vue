<template>
  <div>
    <slot />
    <div class="flex items-center gap-3 border-t border-surface-100 px-5 py-3 first:border-t-0 dark:border-surface-800">
      <IconField class="min-w-0 flex-1">
        <InputIcon><Search :size="15" :stroke-width="1.75" aria-hidden="true" /></InputIcon>
        <InputText v-model="filter" size="small" :placeholder="`Filter ${items.length} ${items.length === 1 ? noun : plural}`" :aria-label="`Filter the ${plural}`" class="w-full" />
      </IconField>
      <label class="flex shrink-0 cursor-pointer items-center gap-2 text-[0.8125rem] text-surface-700 dark:text-surface-200">
        <ToggleSwitch v-model="heldOnly" />
        Selected only ({{ heldCount }})
      </label>
    </div>
    <ul class="max-h-80 overflow-y-auto border-t border-surface-100 dark:border-surface-800">
      <li v-for="item in shown" :key="item.id" class="border-b border-surface-100 last:border-b-0 dark:border-surface-800">
        <!-- a few permissions fit on the row; more of them open below it -->
        <div v-if="item.options.length <= INLINE_OPTIONS" class="flex items-center justify-between gap-4 px-5 py-2">
          <span class="truncate text-sm text-surface-900 dark:text-surface-50" v-tooltip.top="item.id">{{ item.name }}</span>
          <span class="flex shrink-0 items-center gap-5">
            <label v-for="option in item.options" :key="option.name" class="flex cursor-pointer items-center gap-2 text-sm text-surface-800 dark:text-surface-100">
              <Checkbox binary :model-value="holds(item.id, option.name)" :disabled="disabled || everywhere.includes(option.name)"
                        @update:model-value="set(item.id, option.name, $event)" />
              {{ option.label }}
            </label>
          </span>
        </div>
        <template v-else>
          <button type="button" class="flex w-full items-center justify-between gap-4 px-5 py-2 text-left transition-colors hover:bg-surface-50 dark:hover:bg-surface-800/50"
                  :aria-expanded="opened === item.id" @click="opened = opened === item.id ? null : item.id">
            <span class="truncate text-sm text-surface-900 dark:text-surface-50" v-tooltip.top="item.id">{{ item.name }}</span>
            <span class="flex shrink-0 items-center gap-2 text-[0.8125rem]"
                  :class="tickedOn(item) > 0 ? 'font-medium text-surface-900 dark:text-surface-50' : 'text-muted-color'">
              {{ tickedOn(item) }} of {{ item.options.length }}
              <component :is="opened === item.id ? ChevronDown : ChevronRight" :size="15" :stroke-width="1.75" aria-hidden="true" />
            </span>
          </button>
          <div v-if="opened === item.id" class="bg-surface-50 px-5 pt-2 pb-3 dark:bg-surface-800/30">
            <div v-if="!disabled" class="mb-2 flex gap-3 text-[0.8125rem]">
              <button type="button" class="text-primary hover:underline" @click="setAll(item, true)">Select all</button>
              <button type="button" class="text-primary hover:underline" @click="setAll(item, false)">Clear</button>
            </div>
            <div class="grid gap-2 sm:grid-cols-2 @3xl:grid-cols-3 @5xl:grid-cols-4">
              <label v-for="option in item.options" :key="option.name" class="flex cursor-pointer items-center gap-2 text-sm text-surface-800 dark:text-surface-100">
                <Checkbox binary :model-value="holds(item.id, option.name)" :disabled="disabled || everywhere.includes(option.name)"
                          @update:model-value="set(item.id, option.name, $event)" />
                {{ option.label }}
              </label>
            </div>
          </div>
        </template>
      </li>
      <li v-if="matching.length === 0" class="px-5 py-6 text-center text-sm text-muted-color">
        {{ heldOnly && filter.trim() === '' ? `No ${noun} selected yet.` : `No ${noun} matches.` }}
      </li>
      <li v-if="matching.length > shown.length" class="px-5 py-2 text-center">
        <button type="button" class="text-[0.8125rem] text-primary hover:underline" @click="limit += PAGE">
          Show more ({{ shown.length }} of {{ matching.length }})
        </button>
      </li>
    </ul>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Checkbox from 'primevue/checkbox'
import IconField from 'primevue/iconfield'
import InputIcon from 'primevue/inputicon'
import InputText from 'primevue/inputtext'
import ToggleSwitch from 'primevue/toggleswitch'
import { ChevronDown, ChevronRight, Search } from '@lucide/vue'

/** One thing a role may hold permissions on, such as an entity or a service, with the permissions it offers. */
export interface PermissionItem {
  id: string
  name: string
  options: { name: string, label: string }[]
}

// how many rows are listed before Show more; a filter narrows them instead
const PAGE = 100
// the most permissions a row shows beside the name
const INLINE_OPTIONS = 4

/**
 * The permissions a role holds on single things of one sort, such as entities or services, for an application
 * that has hundreds of them: every one is listed in a scrolling list that a filter narrows and a switch cuts down
 * to the ones the role holds something on. The default slot is shown first, for what the role holds on all of them.
 * It runs edge to edge, as the body of the card that names the sort.
 */
const props = withDefaults(defineProps<{
  /** The permissions held, by the id of the thing they are held on. */
  modelValue: Record<string, string[]>
  /** Everything of the sort, in the order listed. */
  items: PermissionItem[]
  /** The permissions held on every thing already, which each row shows ticked and fixed. */
  everywhere?: string[]
  /** What one of the things is called, such as `entity`. */
  noun: string
  /** What several of them are called, such as `entities`. */
  plural: string
  /** Shows what is held without letting it be changed. */
  disabled?: boolean
}>(), {
  everywhere: () => []
})

const emit = defineEmits<{
  (e: 'update:modelValue', held: Record<string, string[]>): void
}>()

const filter = ref('')
const heldOnly = ref(false)
const limit = ref(PAGE)
const opened = ref<string | null>(null)

const heldCount = computed(() => props.items.filter(item => heldOn(item).length > 0).length)

const matching = computed(() => {
  const typed = filter.value.trim().toLowerCase()
  return props.items.filter(item => (!heldOnly.value || heldOn(item).length > 0) && item.name.toLowerCase().includes(typed))
})

const shown = computed(() => matching.value.slice(0, limit.value))

watch([filter, heldOnly], () => {
  limit.value = PAGE
})

// an id may be the name of something every object inherits, such as `constructor`, so only what the record
// itself holds counts
function heldAt(id: string): string[] {
  return Object.hasOwn(props.modelValue, id) ? props.modelValue[id]! : []
}

// what the role holds on the thing itself, among the permissions it offers
function heldOn(item: PermissionItem): string[] {
  const held = heldAt(item.id)
  return item.options.map(option => option.name).filter(permission => held.includes(permission))
}

// how many of the thing's permissions show ticked: those held on it and those held on every thing
function tickedOn(item: PermissionItem): number {
  return item.options.filter(option => holds(item.id, option.name)).length
}

function holds(id: string, permission: string): boolean {
  return props.everywhere.includes(permission) || heldAt(id).includes(permission)
}

function set(id: string, permission: string, held: boolean): void {
  const others = heldAt(id).filter(other => other !== permission)
  emit('update:modelValue', { ...props.modelValue, [id]: held ? [...others, permission] : others })
}

function setAll(item: PermissionItem, held: boolean): void {
  emit('update:modelValue', { ...props.modelValue, [item.id]: held ? item.options.map(option => option.name) : [] })
}
</script>
