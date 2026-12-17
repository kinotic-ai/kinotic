<template>
  <DataTable :value="deployments">
    <Column header="UI" style="width: 20%">
      <template #body="{ data }"><span class="font-mono">{{ data.name }}</span></template>
    </Column>
    <Column header="Status" style="width: 14%">
      <template #body="{ data }">
        <span v-tooltip.top="data.observation ?? undefined">
          <Tag :value="observedPhase(data.state.observed)" :severity="observedPhaseSeverity(data.state.observed)" />
        </span>
        <Tag v-if="data.state.deletionRequested" value="removing" severity="secondary" class="ml-1" />
      </template>
    </Column>
    <Column header="Site" style="width: 34%">
      <template #body="{ data }">
        <a :href="data.url" target="_blank" rel="noopener" class="font-mono break-all">{{ data.url }}</a>
      </template>
    </Column>
    <Column header="Commit" style="width: 12%">
      <template #body="{ data }">
        <span class="font-mono text-muted-color" v-tooltip.top="data.state.observed?.commitSha ?? undefined">
          {{ data.state.observed?.commitSha ? shortSha(data.state.observed.commitSha) : '—' }}
        </span>
      </template>
    </Column>
    <Column v-if="$slots.actions" style="width: 20%">
      <template #body="{ data }">
        <div class="flex justify-end gap-1">
          <slot name="actions" :deployment="data" />
        </div>
      </template>
    </Column>
  </DataTable>
</template>

<script setup lang="ts">
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import Tag from 'primevue/tag'
import type { UiDeployment } from '@kinotic-ai/management-api'

import { shortSha } from '../../util/helpers'
import { observedPhase, observedPhaseSeverity } from './deploymentDisplay'

/**
 * The UIs a project's deployments have published, one row each with its site, the phase it
 * reports and the commit the site serves. The actions slot, given the row's deployment, fills a
 * trailing column with what the console offers for it.
 */
defineProps<{
  deployments: UiDeployment[]
}>()

defineSlots<{
  actions?: (props: { deployment: UiDeployment }) => unknown
}>()
</script>
