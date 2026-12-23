<template>
  <Drawer :visible="visible" position="right" modal blockScroll
          :class="['!w-full transition-[width] duration-200', expanded ? '' : WIDTH_CLASSES[width]]" :pt="DRAWER_PT"
          @update:visible="emit('update:visible', $event)" @hide="emit('hide')">
    <template #header>
      <div class="flex min-w-0 flex-1 items-center gap-3 pr-3">
        <slot name="header" />
        <RouterLink v-if="expandTo" :to="expandTo" :class="[DRAWER_BUTTON_CLASS, 'ml-auto']" :aria-label="expandLabel" v-tooltip.bottom="expandLabel">
          <Maximize2 :size="15" :stroke-width="1.75" aria-hidden="true" />
        </RouterLink>
        <!-- below the breakpoint the drawer already fills the screen -->
        <button v-else type="button" :class="[DRAWER_BUTTON_CLASS, 'ml-auto !hidden', BREAKPOINT_CLASSES[width]]" :aria-label="fullScreenLabel"
                :aria-pressed="expanded" v-tooltip.bottom="fullScreenLabel" @click="expanded = !expanded">
          <component :is="expanded ? Minimize2 : Maximize2" :size="15" :stroke-width="1.75" aria-hidden="true" />
        </button>
      </div>
    </template>
    <template #closeicon>
      <X :size="20" :stroke-width="1.75" aria-hidden="true" />
    </template>

    <slot />

    <template v-if="$slots.footer" #footer>
      <div class="flex justify-end gap-2">
        <slot name="footer" />
      </div>
    </template>
  </Drawer>
</template>

<script lang="ts">
/** The square, bordered button of a drawer's header: its expand button, and the controls a drawer adds beside it. */
export const DRAWER_BUTTON_CLASS = 'flex h-8 w-8 shrink-0 items-center justify-center rounded-md border border-surface-200 text-surface-600 transition-colors hover:bg-surface-100 hover:text-surface-950 disabled:pointer-events-none disabled:opacity-40 dark:border-surface-700 dark:text-surface-300 dark:hover:bg-surface-800 dark:hover:text-surface-0'
</script>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink, type RouteLocationRaw } from 'vue-router'
import Drawer from 'primevue/drawer'
import { Maximize2, Minimize2, X } from '@lucide/vue'
import '../styles/modal-mask.css'
import '../styles/drawer-slide.css'

/**
 * The frame every drawer of the apps shares: a panel that slides in from the right over a dimmed, blurred page,
 * with a bar across the top holding the {@code header} slot, an expand button and the close button, the content
 * in the default slot, and the {@code footer} slot's buttons along the bottom. The expand button fills the screen
 * with the drawer, which opens at its own width each time; given {@code expandTo} it is a link to the page that
 * shows the drawer's content in full. Emits {@code update:visible} with false when dismissed by the close button,
 * Escape, or a click on the backdrop.
 */
const props = withDefaults(defineProps<{
  visible: boolean
  /** How wide the drawer opens: form for one thing being created or edited, detail for an item of a list. */
  width: 'form' | 'detail'
  /** The page the expand button opens; the button fills the screen with the drawer when left out. */
  expandTo?: RouteLocationRaw
  expandLabel?: string
}>(), {
  expandLabel: 'Open the full page'
})

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
  (e: 'hide'): void
}>()

const WIDTH_CLASSES = {
  form: 'sm:!w-[40rem]',
  detail: 'lg:!w-[min(72rem,92vw)]'
}
// where each width stops filling the screen, so the button that fills it has something to do
const BREAKPOINT_CLASSES = {
  form: 'sm:!flex',
  detail: 'lg:!flex'
}
const DRAWER_PT = {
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

const expanded = ref(false)
const fullScreenLabel = computed(() => expanded.value ? 'Exit full screen' : 'Full screen')

watch(() => props.visible, visible => {
  if (visible) {
    expanded.value = false
  }
})
</script>
