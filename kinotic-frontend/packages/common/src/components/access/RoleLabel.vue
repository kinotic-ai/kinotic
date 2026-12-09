<template>
  <span class="flex min-w-0 flex-col">
    <span class="flex items-center gap-2 text-sm text-surface-950 dark:text-surface-0">
      <span class="truncate">{{ role.name }}</span>
      <Tag v-if="role.builtIn" value="Built-in" severity="secondary" class="shrink-0 !text-[10px]" />
    </span>
    <span class="truncate text-xs text-muted-color">{{ role.description || summarizeRole(role) }}</span>
  </span>
</template>

<script setup lang="ts">
import Tag from 'primevue/tag'
import type { RoleDefinition } from '@kinotic-ai/management-api'
import { summarizeRole } from '../../util/access'

/** A role as a picker and a list of roles show it: its name, whether it is built in, and what it gives in one line. */
defineProps<{
  role: RoleDefinition
}>()
</script>
