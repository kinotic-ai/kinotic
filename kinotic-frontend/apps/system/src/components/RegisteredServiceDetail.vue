<template>
  <div class="flex flex-col gap-6 p-5">
    <p v-if="service.description" class="text-sm text-surface-800 dark:text-surface-100">{{ service.description }}</p>

    <FactList :facts="facts" class="!mt-0" />

    <section>
      <h3 class="mb-2 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">
        Functions <span class="tabular-nums">· {{ functions.length }}</span>
      </h3>
      <p v-if="functions.length === 0" class="text-sm text-muted-color">The definition declares no function.</p>
      <ul v-else class="flex flex-col divide-y divide-surface-100 rounded-lg border border-surface-200 dark:divide-surface-800 dark:border-surface-700">
        <li v-for="fn in functions" :key="fn.name" class="break-all px-3 py-2 font-mono text-xs text-surface-800 dark:text-surface-100">
          {{ signatureOf(fn) }}
        </li>
      </ul>
    </section>

    <section>
      <h3 class="mb-2 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">
        MCP tools <span class="tabular-nums">· {{ tools.length }}</span>
      </h3>
      <p v-if="tools.length === 0" class="text-sm text-muted-color">The service exposes no function as an MCP tool.</p>
      <template v-else>
        <p v-if="!service.online" class="mb-2 text-sm text-amber-700 dark:text-amber-300">
          The service is offline, so tools/list serves none of its tools until it is back.
        </p>
        <ul class="flex flex-col gap-3">
          <li v-for="tool in tools" :key="tool.name" class="rounded-lg border border-surface-200 p-3 dark:border-surface-700">
            <div class="flex flex-wrap items-center gap-2">
              <span class="font-medium text-surface-950 dark:text-surface-0">{{ tool.title || tool.name }}</span>
              <Tag v-for="hint in hintLabels(tool.annotations)" :key="hint" :value="hint"
                   :severity="hint === 'destructive' ? 'warn' : 'secondary'" />
            </div>
            <div class="mt-0.5 font-mono text-xs text-muted-color">{{ tool.name }}</div>
            <p class="mt-2 whitespace-pre-line text-sm text-surface-800 dark:text-surface-100">{{ tool.description }}</p>
            <div v-if="tool.cri" class="mt-2 break-all font-mono text-xs text-muted-color">{{ tool.cri }}</div>
            <details class="mt-2">
              <summary class="cursor-pointer text-xs text-primary">Input schema</summary>
              <pre class="mt-2 max-h-80 overflow-auto rounded-md bg-surface-100 p-3 font-mono text-xs dark:bg-surface-800">{{ JSON.stringify(tool.inputSchema, null, 2) }}</pre>
            </details>
          </li>
        </ul>
      </template>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import Tag from 'primevue/tag'
import { Building2, Clock, FolderGit2, Globe, LayoutGrid, Megaphone, Network, Tag as TagIcon } from '@lucide/vue'
import type { RegisteredService } from '@kinotic-ai/system-api'
import { DatetimeUtil, FactList } from '@kinotic-ai/frontend-common'

import { applicationPath, organizationPath, projectPath } from '@/util/scope'
import { hintLabels, signatureOf } from '@/util/serviceDirectory'

/** One service of the directory: where it is addressed, whom it belongs to, its functions and its MCP tools. */
const props = defineProps<{
  service: RegisteredService
}>()

const functions = computed(() => props.service.serviceDefinition?.functions ?? [])
const tools = computed(() => props.service.mcpTools ?? [])

const facts = computed(() => {
  const s = props.service
  return [
    { label: 'Address', icon: Network, value: s.serviceAddress, mono: true },
    { label: 'Zone', icon: Globe, value: s.zone, mono: true },
    { label: 'Version', icon: TagIcon, value: s.version, mono: true },
    { label: 'Organization', icon: Building2, value: s.organizationId, mono: true,
      to: s.organizationId ? organizationPath(s.organizationId) : undefined },
    { label: 'Application', icon: LayoutGrid, value: s.applicationId, mono: true,
      to: s.organizationId && s.applicationId ? applicationPath(s.organizationId, s.applicationId) : undefined },
    { label: 'Project', icon: FolderGit2, value: s.projectId, mono: true,
      to: s.organizationId && s.applicationId && s.projectId ? projectPath(s.organizationId, s.applicationId, s.projectId) : undefined },
    { label: 'Advertised', icon: Megaphone, value: s.advertised ? 'Yes' : 'No' },
    { label: s.online ? 'Online since' : 'Offline since', icon: Clock,
      value: s.lastStatusChange ? DatetimeUtil.formatDateTime(s.lastStatusChange) : null }
  ]
})
</script>
