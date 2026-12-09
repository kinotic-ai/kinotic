<template>
  <DrawerFrame :visible="visible" width="form" @update:visible="onVisibleChange">
    <template #header>
      <span class="truncate text-sm font-medium text-surface-950 dark:text-surface-0">{{ title }}</span>
    </template>

    <PageHeader :title="title" :description="description" />
    <slot />

    <template v-if="$slots.footer" #footer>
      <slot name="footer" />
    </template>
  </DrawerFrame>
</template>

<script setup lang="ts">
import DrawerFrame from './DrawerFrame.vue'
import PageHeader from './PageHeader.vue'

/**
 * A drawer that creates or edits one thing: its title in the bar across the top, the title again with an
 * optional description as the heading of the drawer's body, the form in the default slot, and the form's buttons
 * in the {@code footer} slot. Emits {@code close} when dismissed by the close button, Escape, or a click on the
 * backdrop.
 */
defineProps<{
  visible: boolean
  title: string
  description?: string
}>()

const emit = defineEmits<{
  (e: 'close'): void
}>()

function onVisibleChange(visible: boolean) {
  if (!visible) {
    emit('close')
  }
}
</script>
