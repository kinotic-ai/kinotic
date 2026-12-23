<template>
  <DrawerFrame :visible="visible" width="detail" :expand-to="expandTo" :expand-label="expandLabel"
               @update:visible="emit('update:visible', $event)" @hide="emit('hide')">
    <template #header>
      <span class="shrink-0 text-sm tabular-nums text-surface-600 dark:text-surface-300">{{ position }} of {{ total }}</span>
      <span class="flex shrink-0 gap-1">
        <button v-for="step in STEPS" :key="step.delta" type="button" :class="DRAWER_BUTTON_CLASS" :aria-label="step.label"
                v-tooltip.bottom="step.label" :disabled="!canStep(step.delta)" @click="emit('step', step.delta)">
          <component :is="step.icon" :size="16" :stroke-width="1.75" aria-hidden="true" />
        </button>
      </span>
      <span class="ml-2 flex min-w-0 items-center gap-2 border-l border-surface-200 pl-4 dark:border-surface-700">
        <slot name="title" />
      </span>
    </template>
    <slot />
  </DrawerFrame>
</template>

<script lang="ts">
/** The open drawers, in the order they opened. */
const OPEN_DRAWERS: symbol[] = []
</script>

<script setup lang="ts">
import { onBeforeUnmount, watch } from 'vue'
import type { RouteLocationRaw } from 'vue-router'
import { ChevronDown, ChevronUp } from '@lucide/vue'
import DrawerFrame, { DRAWER_BUTTON_CLASS } from './DrawerFrame.vue'

/**
 * A drawer showing one item of a list beside it: the item's place in the list, arrows and the
 * arrow keys to step to the previous or next item (emitted as step with -1 or 1), the item's
 * title, and the expand button, which opens the item's own page given {@code expandTo} and fills the screen
 * with the drawer otherwise.
 */
const props = defineProps<{
  visible: boolean
  /** The shown item's place in the list, from 1. */
  position: number
  total: number
  expandTo?: RouteLocationRaw
  expandLabel?: string
}>()

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
  (e: 'step', delta: number): void
  (e: 'hide'): void
}>()

const STEPS = [
  { delta: -1, label: 'Previous', icon: ChevronUp },
  { delta: 1, label: 'Next', icon: ChevronDown }
]

// Drawers open over one another (a node's drawer holds a workloads table with its own); the arrow
// keys belong to the one on top, the last opened
const drawerToken = Symbol('stepping-drawer')

function canStep(delta: number): boolean {
  const next = props.position + delta
  return props.position > 0 && next >= 1 && next <= props.total
}

// The arrow keys step while the drawer is open, unless a field inside it has the focus
function onKeydown(event: KeyboardEvent) {
  const target = event.target
  const typing = target instanceof Element && target.closest('input, textarea, select, [contenteditable="true"]')
  const onTop = OPEN_DRAWERS[OPEN_DRAWERS.length - 1] === drawerToken
  if (onTop && !typing && (event.key === 'ArrowUp' || event.key === 'ArrowDown')) {
    const delta = event.key === 'ArrowUp' ? -1 : 1
    event.preventDefault()
    if (canStep(delta)) {
      emit('step', delta)
    }
  }
}

function release() {
  window.removeEventListener('keydown', onKeydown)
  const index = OPEN_DRAWERS.indexOf(drawerToken)
  if (index >= 0) {
    OPEN_DRAWERS.splice(index, 1)
  }
}

watch(() => props.visible, visible => {
  if (visible) {
    OPEN_DRAWERS.push(drawerToken)
    window.addEventListener('keydown', onKeydown)
  } else {
    release()
  }
}, { immediate: true })

onBeforeUnmount(release)
</script>
