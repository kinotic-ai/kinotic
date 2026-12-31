<template>
  <AutoComplete v-model="entered" :input-id="inputId" :suggestions="suggestions" option-label="label"
                :option-group-label="grouped ? 'label' : undefined" :option-group-children="grouped ? 'options' : undefined"
                :placeholder="placeholder" :empty-search-message="emptyText" dropdown fluid
                @complete="complete($event.query)" @clear="cleared" @hide="closed" @keydown.esc="keepEscape">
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
 * sources are listed under their labels. A list opened before every source has its options says so, and fills once
 * they are all read.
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
// a source read again keeps the options it has, which are offered meanwhile
const waiting = computed(() => props.sources.some(source => source.loading && source.options.length === 0))
// PrimeVue also puts this text in a live region while the list is closed, so it is blank then, and changes only with
// an answer; an empty string would show PrimeVue's own text
const BLANK = ' '
const emptyText = ref(BLANK)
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

// a list opened while waiting is empty, so filling it moves no option from under the highlight, which PrimeVue keeps
// by position
watch(waiting, value => {
  if (!value && listed.value !== null && suggestions.value.length === 0) {
    complete(listed.value)
  }
})

function closed(): void {
  listed.value = null
  emptyText.value = BLANK
}

// emptying the input drops the search under way, whose answer would be for text no longer there
function cleared(): void {
  startSearch()
  closed()
}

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
  if (waiting.value) {
    suggestions.value = []
    emptyText.value = 'Loading…'
  } else {
    await list(text, isLatest)
  }
}

async function list(text: string, isLatest: () => boolean): Promise<void> {
  try {
    const found = await Promise.all(props.sources.map(source => matching(source, text)))
    if (isLatest()) {
      emptyText.value = text ? 'Nothing matches' : props.emptyMessage
      suggestions.value = grouped.value
          ? props.sources.map((source, index) => ({ label: source.label, options: found[index] ?? [] }))
                         .filter(source => source.options.length > 0)
          : [...found[0] ?? []]
    }
  } catch (err) {
    if (isLatest()) {
      emptyText.value = 'The search failed'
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
