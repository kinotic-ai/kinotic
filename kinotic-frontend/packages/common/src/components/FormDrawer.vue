<template>
  <Drawer
    :visible="visible"
    position="right"
    modal
    blockScroll
    :class="['!w-full transition-[width] duration-200', expanded ? 'lg:!w-[min(72rem,92vw)]' : 'sm:!w-[40rem]']"
    :pt="pt"
    @update:visible="onVisibleChange"
  >
    <template #header>
      <div class="flex min-w-0 flex-1 items-center gap-3 pr-3">
        <span class="truncate text-sm font-medium text-surface-950 dark:text-surface-0">{{ title }}</span>
        <button v-if="expandable" type="button" :class="EXPAND_BUTTON_CLASS" :aria-label="expandLabel" :aria-pressed="expanded"
                v-tooltip.bottom="expandLabel" @click="expanded = !expanded">
          <component :is="expanded ? Minimize2 : Maximize2" :size="15" :stroke-width="1.75" aria-hidden="true" />
        </button>
      </div>
    </template>

    <template #closeicon>
      <X :size="20" :stroke-width="1.75" aria-hidden="true" />
    </template>

    <PageHeader :title="title" :description="description" />
    <slot />

    <template v-if="$slots.footer" #footer>
      <div class="flex justify-end gap-2">
        <slot name="footer" />
      </div>
    </template>
  </Drawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Drawer from 'primevue/drawer'
import { Maximize2, Minimize2, X } from '@lucide/vue'
import PageHeader from './PageHeader.vue'
import '../styles/modal-mask.css'
import '../styles/drawer-slide.css'

/**
 * A panel that slides in from the right over a dimmed, blurred page to create or edit one
 * thing: its title in the bar across the top, the title again with an optional description as the
 * heading of the panel's body, the form in the default slot, and the form's buttons in the
 * {@code footer} slot. The bar and the heading are those of {@code SteppingDrawer} and the page it shows. Emits {@code close} when dismissed by the close
 * button, Escape, or a click on the backdrop. An {@code expandable} drawer has a button in its header
 * that widens it for a form with more to show than the narrow panel holds, and opens narrow each time.
 */
const props = defineProps<{
  visible: boolean
  title: string
  description?: string
  expandable?: boolean
}>()

const emit = defineEmits<{
  (e: 'close'): void
}>()

const expanded = ref(false)
const expandLabel = computed(() => expanded.value ? 'Narrow the panel' : 'Widen the panel')

watch(() => props.visible, visible => {
  if (visible) {
    expanded.value = false
  }
})

const EXPAND_BUTTON_CLASS = 'ml-auto hidden h-8 w-8 shrink-0 items-center justify-center rounded-md border border-surface-200 text-surface-600 transition-colors hover:bg-surface-100 hover:text-surface-950 lg:flex dark:border-surface-700 dark:text-surface-300 dark:hover:bg-surface-800 dark:hover:text-surface-0'

const pt = {
  mask: { class: 'modal-mask' },
  transition: { name: 'drawer-slide' },
  header: { class: 'border-b border-surface-200 dark:border-surface-800' },
  footer: { class: 'border-t border-surface-200 dark:border-surface-800' },
  // A square hover tile matching the controls' 6px radius, rather than the default circle
  pcCloseButton: {
    root: {
      class: '!h-9 !w-9 !rounded-md !text-surface-700 hover:!bg-surface-100 hover:!text-surface-950 dark:!text-surface-300 dark:hover:!bg-surface-800 dark:hover:!text-surface-0'
    }
  }
}

function onVisibleChange(visible: boolean) {
  if (!visible) {
    emit('close')
  }
}
</script>
