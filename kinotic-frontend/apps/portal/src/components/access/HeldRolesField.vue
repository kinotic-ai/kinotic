<template>
  <div class="flex flex-col gap-5">
    <div>
      <span class="mb-2 block text-sm font-medium">{{ label }}</span>
      <p v-if="held.roles.length === 0" class="text-[0.8125rem] text-muted-color">No role can be granted here yet.</p>
      <div v-else class="divide-y divide-surface-100 rounded-xl border border-surface-200 dark:divide-surface-800 dark:border-surface-700">
        <label v-for="role in held.roles" :key="role.id!" :class="['flex items-start gap-3 px-4 py-3', disabled ? '' : 'cursor-pointer']">
          <Checkbox v-model="held.ticked" :value="role.id" :disabled="disabled" class="mt-0.5" />
          <span class="flex min-w-0 flex-col">
            <span class="flex items-center gap-2 text-sm text-surface-950 dark:text-surface-0">
              {{ role.name }}
              <Tag v-if="role.builtIn" value="Built-in" severity="secondary" class="!text-[10px]" />
            </span>
            <span class="text-xs text-muted-color">{{ role.description || summarizeRole(role) }}</span>
          </span>
        </label>
      </div>
      <p class="mt-1.5 text-[0.8125rem] text-muted-color">{{ hint }}</p>
    </div>
    <div v-if="held.elsewhere.length > 0">
      <span class="mb-2 block text-sm font-medium">Roles in one place only</span>
      <ul class="divide-y divide-surface-100 rounded-xl border border-surface-200 dark:divide-surface-800 dark:border-surface-700">
        <li v-for="grant in held.elsewhere" :key="`${grant.id}@${grant.resource.type}:${grant.resource.id}`" class="flex items-center justify-between gap-3 px-4 py-2.5">
          <span :class="['flex min-w-0 flex-wrap items-center gap-2 text-sm', held.isRemoved(grant) ? 'text-muted-color line-through' : 'text-surface-950 dark:text-surface-0']">
            {{ held.roleName(grant.roleId) }}
            <TableChip :icon="MapPin">{{ resourceLabel(grant.resource) }}</TableChip>
          </span>
          <template v-if="!disabled">
            <Button v-if="held.isRemoved(grant)" type="button" label="Keep" size="small" severity="secondary" text @click="held.setRemoved(grant, false)" />
            <Button v-else type="button" label="Remove" icon="pi pi-times" size="small" severity="danger" text @click="held.setRemoved(grant, true)" />
          </template>
        </li>
      </ul>
    </div>
  </div>
</template>

<script setup lang="ts">
import Button from 'primevue/button'
import Checkbox from 'primevue/checkbox'
import Tag from 'primevue/tag'
import { MapPin } from '@lucide/vue'
import type { Resource } from '@kinotic-ai/management-api'
import { TableChip, summarizeRole } from '@kinotic-ai/frontend-common'
import type { HeldRoles } from './useHeldRoles'

/**
 * The roles a person or a group holds, as tick boxes: one per role granted on the whole application or on the
 * organization, then the roles the subject was granted on one part alone, each with the part it names.
 */
defineProps<{
  held: HeldRoles
  /** The heading of the tick boxes. */
  label: string
  /** What ticking a role gives, under the tick boxes. */
  hint: string
  /** How a resource a role was granted on is named. */
  resourceLabel: (resource: Resource) => string
  /** True for a viewer who may not change who holds what. */
  disabled?: boolean
}>()
</script>
