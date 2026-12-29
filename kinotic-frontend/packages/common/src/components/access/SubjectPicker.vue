<template>
  <AutoComplete v-model="entered" :input-id="inputId" :suggestions="suggestions" option-label="label"
                :option-group-label="grouped ? 'label' : undefined" :option-group-children="grouped ? 'options' : undefined"
                :placeholder="placeholder" :empty-search-message="nothingListed" dropdown fluid
                @complete="complete($event.query)" @hide="listed = null" @keydown.esc="keepEscape">
    <template #option="{ option }">
      <SubjectOptionItem :option="option" />
    </template>
  </AutoComplete>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import AutoComplete from 'primevue/autocomplete'
import { useToast } from 'primevue/usetoast'
import { showErrorToast } from '../../util/helpers'
import { latestOnly } from '../../util/latestOnly'
import type { SubjectOption } from './SubjectOption'
import SubjectOptionItem from './SubjectOptionItem.vue'
import type { SubjectSource } from './SubjectSource'

/**
 * Picks one subject from the given sources: opening the list offers each source's options, and typing offers the
 * subjects that match, found by the source's search or, for a source without one, among its options. Several
 * sources are listed under their labels. A list opened before a source's options are read says so, and fills when
 * they arrive.
 */
const props = withDefaults(defineProps<{
  sources: SubjectSource[]
  placeholder: string
  /** What the list says when there is no one to offer. */
  emptyMessage: string
  inputId?: string
}>(), {
  inputId: undefined
})

const picked = defineModel<SubjectOption | null>({ required: true })

const toast = useToast()
// the input holds the text being typed until a suggestion is chosen, and text names no subject: labels are display
// names, which two subjects may share, so only a suggestion chosen from the list picks one
const entered = ref<SubjectOption | string | null>(picked.value)
const suggestions = ref<SubjectOption[] | SubjectSource[]>([])
const grouped = computed(() => props.sources.length > 1)
// the text the open list was asked for, empty when it was opened with none, or null while the list is closed
const listed = ref<string | null>(null)
const nothingListed = computed(() => {
  let ret: string
  if (props.sources.some(source => source.loading)) {
    ret = 'Loading…'
  } else {
    ret = listed.value ? 'Nothing matches' : props.emptyMessage
  }
  return ret
})
// a search may answer after a later one was started, so only the latest search's answer, or failure, is shown
const startSearch = latestOnly()

watch(entered, value => { picked.value = optionOf(value) })
watch(picked, value => {
  if (value !== optionOf(entered.value)) {
    entered.value = value
  }
})

// the suggestions of the sources shown before are none of the sources shown now, such as another tab's
watch(() => props.sources.map(source => source.label).join('\n'), () => {
  startSearch()
  suggestions.value = []
})

// options that arrive while the list is open are listed at once
watch(() => props.sources.map(source => source.options), (options, before) => {
  if (listed.value !== null && options.some((option, index) => option !== before[index])) {
    complete(listed.value)
  }
})

// Escape closes the open list and stops there: left to bubble, it would also close a drawer the picker is in.
// The input still says the list is open, since the component renders it closed after the event
function keepEscape(event: KeyboardEvent): void {
  if (event.target instanceof HTMLElement && event.target.getAttribute('aria-expanded') === 'true') {
    event.stopPropagation()
  }
}

function optionOf(value: SubjectOption | string | null): SubjectOption | null {
  return value !== null && typeof value === 'object' ? value : null
}

async function complete(query: string): Promise<void> {
  const isLatest = startSearch()
  const text = query.trim()
  listed.value = text
  try {
    const found = await Promise.all(props.sources.map(source => matching(source, text)))
    if (isLatest()) {
      suggestions.value = grouped.value
          ? props.sources.map((source, index) => ({ label: source.label, options: found[index] ?? [] }))
                         .filter(source => source.options.length > 0)
          : [...found[0] ?? []]
    }
  } catch (err) {
    if (isLatest()) {
      suggestions.value = []
      showErrorToast(toast, 'Failed to search', err, { life: 8000 })
    }
  }
}

function matching(source: SubjectSource, text: string): Promise<SubjectOption[]> {
  let ret: Promise<SubjectOption[]>
  if (text === '') {
    ret = Promise.resolve(source.options)
  } else if (source.search) {
    ret = source.search(text)
  } else {
    const lowered = text.toLowerCase()
    ret = Promise.resolve(source.options.filter(option => option.label.toLowerCase().includes(lowered)
        || (option.detail ?? '').toLowerCase().includes(lowered)))
  }
  return ret
}
</script>
