<template>
  <p v-if="roles.length === 0" class="px-5 py-4 text-[0.8125rem] text-muted-color">No role can be granted here yet.</p>
  <div v-else class="divide-y divide-surface-100 dark:divide-surface-800">
    <label v-for="role in roles" :key="role.id!" :class="['flex items-start gap-3 px-5 py-3', disabled ? '' : 'cursor-pointer']">
      <Checkbox v-model="ticked" :value="role.id" :disabled="disabled" class="mt-0.5" />
      <span class="flex min-w-0 flex-col">
        <span class="flex items-center gap-2 text-sm text-surface-950 dark:text-surface-0">
          {{ role.name }}
          <Tag v-if="role.builtIn" value="Built-in" severity="secondary" class="!text-[10px]" />
        </span>
        <span class="text-xs text-muted-color">{{ role.description || summarizeRole(role) }}</span>
      </span>
    </label>
  </div>
</template>

<script setup lang="ts">
import Checkbox from 'primevue/checkbox'
import Tag from 'primevue/tag'
import type { RoleDefinition } from '@kinotic-ai/management-api'
import { summarizeRole } from '../../util/access'

/** Roles as tick boxes, each with what it gives: the body of a card that says which roles someone holds. */
defineProps<{
  roles: RoleDefinition[]
  /** True for a viewer who may not change who holds what. */
  disabled?: boolean
}>()

/** The ids of the roles ticked. */
const ticked = defineModel<string[]>({ required: true })
</script>
