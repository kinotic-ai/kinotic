<template>
  <form class="flex items-end gap-2 rounded-xl border border-surface-200 bg-surface-0 p-3 focus-within:border-surface-500 dark:border-surface-700 dark:bg-surface-900"
        @submit.prevent="send">
    <textarea ref="input" v-model="text" rows="1" :placeholder="placeholder" aria-label="Message Kin"
              class="max-h-40 min-h-8 flex-1 resize-none border-0 bg-transparent py-1 text-base leading-6 outline-none [field-sizing:content] placeholder:text-surface-400"
              @keydown.enter.exact="sendOnEnter" />
    <button v-if="dictation" type="button" :aria-pressed="dictating" aria-label="Dictate" v-tooltip.top="dictating ? 'Stop dictating' : 'Dictate'"
            :class="['flex h-8 w-8 items-center justify-center rounded-lg transition-colors',
                     dictating ? 'bg-red-50 text-red-600 dark:bg-red-500/10' : 'text-surface-500 hover:bg-surface-100 dark:hover:bg-surface-800']"
            @click="toggleDictation">
      <Mic :size="16" :stroke-width="1.75" aria-hidden="true" />
    </button>
    <button type="submit" aria-label="Send" :disabled="disabled || text.trim().length === 0"
            class="flex h-8 w-8 items-center justify-center rounded-lg bg-surface-950 text-surface-0 transition-opacity disabled:opacity-30 dark:bg-surface-0 dark:text-surface-950">
      <ArrowUp :size="16" :stroke-width="2" aria-hidden="true" />
    </button>
  </form>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { ArrowUp, Mic } from '@lucide/vue'

/** Where the person types, or dictates, a message to Kin. */
const props = defineProps<{
  placeholder: string
  /** Whether a message can be written but not sent yet. */
  disabled: boolean
}>()

const emit = defineEmits<{
  /** The person sent a message, which is never blank. */
  send: [string]
}>()

// The browser's speech recognition, where it has one
interface Dictation {
  lang: string
  continuous: boolean
  onresult: ((event: { resultIndex: number, results: ArrayLike<ArrayLike<{ transcript: string }> & { isFinal: boolean }> }) => void) | null
  onend: (() => void) | null
  start(): void
  stop(): void
}

const text = ref('')
const input = ref<HTMLTextAreaElement | null>(null)
const dictating = ref(false)

function send(): void {
  const message = text.value.trim()
  if (message.length === 0 || props.disabled) return
  dictation?.stop()
  text.value = ''
  emit('send', message)
}

function sendOnEnter(event: KeyboardEvent): void {
  // the Enter that confirms an input method's composition is part of the typing
  if (event.isComposing) return
  event.preventDefault()
  send()
}

onMounted(() => {
  // on a touch screen the focus would open the keyboard over the answers
  if (window.matchMedia('(pointer: fine)').matches) {
    input.value?.focus()
  }
})

function createDictation(): Dictation | null {
  const scope = window as unknown as Record<string, (new () => Dictation) | undefined>
  const Recognition = scope['SpeechRecognition'] ?? scope['webkitSpeechRecognition']
  return Recognition ? new Recognition() : null
}

const dictation = createDictation()
if (dictation) {
  dictation.lang = navigator.language
  dictation.continuous = true
  dictation.onresult = event => {
    for (let i = event.resultIndex; i < event.results.length; i++) {
      const result = event.results[i]!
      if (result.isFinal) {
        text.value = `${text.value} ${result[0]!.transcript.trim()}`.trim()
      }
    }
  }
  dictation.onend = () => { dictating.value = false }
}

function toggleDictation(): void {
  if (dictating.value) {
    dictation?.stop()
  } else {
    dictating.value = true
    dictation?.start()
  }
}

onUnmounted(() => dictation?.stop())

defineExpose({
  /** Puts the cursor in the input. */
  focus: () => input.value?.focus()
})
</script>
