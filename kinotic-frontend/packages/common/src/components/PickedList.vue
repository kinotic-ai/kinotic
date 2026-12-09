<template>
  <div v-if="!disabled" class="border-b border-surface-100 px-5 py-4 dark:border-surface-800">
    <!-- The list takes the field's width as its least width, so a width of none keeps it as wide as the field -->
    <Select v-model="adding" :options="addable" option-label="name" filter :placeholder="addPlaceholder" :aria-label="addPlaceholder"
            :empty-message="noneLeftText" overlay-class="!w-0" class="w-full">
      <template #option="{ option }">
        <span class="min-w-0"><slot name="item" :item="option as T">{{ option.name }}</slot></span>
      </template>
    </Select>
  </div>
  <p v-if="picked.length === 0" class="px-5 py-4 text-[0.8125rem] text-muted-color">{{ emptyText }}</p>
  <ul v-else class="divide-y divide-surface-100 dark:divide-surface-800">
    <li v-for="item in picked" :key="item.id!" class="flex items-center justify-between gap-3 px-5 py-2.5">
      <span class="min-w-0"><slot name="item" :item="item">{{ item.name }}</slot></span>
      <Button v-if="!disabled" type="button" icon="pi pi-times" size="small" severity="danger" text :aria-label="`Remove ${item.name}`"
              v-tooltip.top="'Remove'" @click="remove(item)" />
    </li>
  </ul>
</template>

<script setup lang="ts" generic="T extends { id?: string | null, name: string }">
import { computed, ref, watch } from 'vue'
import Button from 'primevue/button'
import Select from 'primevue/select'

/**
 * The things picked out of a set, such as the roles someone holds: a searchable picker that adds one of those not
 * picked yet, then the picked ones as a list, each with a button that takes it out. Suits a set of any size, since
 * only what is picked is listed. The `item` slot shows one thing, in the picker and in the list alike.
 */
const props = defineProps<{
  /** Everything that can be picked. */
  options: T[]
  /** What the picker says before one is chosen, such as `Add a role`. */
  addPlaceholder: string
  /** What the list says when nothing is picked. */
  emptyText: string
  /** What the picker says when everything is picked already. */
  noneLeftText: string
  /** True for a viewer who may not change what is picked. */
  disabled?: boolean
}>()

/** The ids of the things picked. */
const ids = defineModel<string[]>({ required: true })

const adding = ref<T | null>(null)

const picked = computed(() => props.options.filter(option => ids.value.includes(option.id ?? '')))
const addable = computed(() => props.options.filter(option => !ids.value.includes(option.id ?? '')))

// one chosen in the picker joins the list, and the picker is free for the next
watch(adding, chosen => {
  if (chosen?.id) {
    ids.value = [...ids.value, chosen.id]
    adding.value = null
  }
})

function remove(item: T): void {
  ids.value = ids.value.filter(id => id !== item.id)
}
</script>
