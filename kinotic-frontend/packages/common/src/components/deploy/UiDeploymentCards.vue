<template>
  <ul class="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
    <!-- a UI as the website it is: a small browser window showing its address -->
    <li v-for="ui in deployments" :key="ui.id ?? `${ui.projectId}/${ui.name}`"
        class="flex flex-col overflow-hidden rounded-xl border border-surface-200 dark:border-surface-700">
      <div class="flex items-center gap-2 border-b border-surface-200 bg-surface-50 px-3 py-2 dark:border-surface-700 dark:bg-surface-800/60">
        <span class="flex shrink-0 gap-1" aria-hidden="true">
          <span class="h-2 w-2 rounded-full bg-surface-300 dark:bg-surface-600" />
          <span class="h-2 w-2 rounded-full bg-surface-300 dark:bg-surface-600" />
          <span class="h-2 w-2 rounded-full bg-surface-300 dark:bg-surface-600" />
        </span>
        <span class="flex min-w-0 flex-1 items-center gap-1.5 rounded-md bg-surface-0 px-2 py-0.5 dark:bg-surface-900">
          <Globe :size="11" :stroke-width="1.75" class="shrink-0 text-surface-400" aria-hidden="true" />
          <span class="truncate font-mono text-[0.6875rem] text-surface-600 dark:text-surface-300" v-tooltip.top="ui.url">{{ ui.url }}</span>
        </span>
      </div>
      <div class="flex flex-1 items-center gap-3 px-4 py-4">
        <span :class="['flex h-9 w-9 shrink-0 items-center justify-center rounded-lg', tint]">
          <AppWindow :size="18" :stroke-width="1.75" aria-hidden="true" />
        </span>
        <div class="min-w-0 flex-1">
          <div class="truncate text-sm font-semibold text-surface-950 dark:text-surface-0">{{ ui.name }}</div>
          <div class="flex items-center gap-1.5 text-xs">
            <template v-if="projectPath">
              <RouterLink :to="projectPath(ui.projectId)" class="truncate text-muted-color hover:underline">{{ ui.projectId }}</RouterLink>
              <span class="text-muted-color" aria-hidden="true">·</span>
            </template>
            <a :href="ui.url" target="_blank" rel="noopener" class="inline-flex shrink-0 items-center gap-1 font-medium text-primary hover:underline">
              Open site <ArrowUpRight :size="12" :stroke-width="1.75" aria-hidden="true" />
            </a>
          </div>
        </div>
        <Tag :value="observedPhase(ui.state.observed)" :severity="observedPhaseSeverity(ui.state.observed)" />
      </div>
    </li>
  </ul>
</template>

<script setup lang="ts">
import Tag from 'primevue/tag'
import { AppWindow, ArrowUpRight, Globe } from '@lucide/vue'
import { RouterLink } from 'vue-router'
import type { UiDeployment } from '@kinotic-ai/management-api'

import { TINTS } from '../../util/tints'
import { observedPhase, observedPhaseSeverity } from './deploymentDisplay'

/**
 * UI deployments as the websites they are, one card each with the site's address, a link that
 * opens it, and the phase it reports. When projectPath is given, each card also links to the
 * project that published its UI.
 */
withDefaults(defineProps<{
  deployments: UiDeployment[]
  /** The route of the page of the project with the given id. */
  projectPath?: (projectId: string) => string
  /** The icon tile's tint, one of TINTS. */
  tint?: string
}>(), {
  projectPath: undefined,
  tint: TINTS.blue
})
</script>
