<template>
  <div class="flex flex-col">
    <PageHeader title="Service directory"
                description="Every service registered in the directory, the system's own and those of every organization's applications, with the MCP tools each serves and whether it is online.">
      <template #actions>
        <Button label="Refresh" icon="pi pi-refresh" severity="secondary" outlined :loading="loading" @click="load" />
      </template>
    </PageHeader>

    <Message v-if="error" severity="error" :closable="false" class="mb-4">{{ error }}</Message>

    <div class="mb-4 flex flex-wrap items-center justify-between gap-3">
      <StatusChips v-model="statusFilter" :chips="chips" />
      <IconField class="w-full sm:w-80">
        <InputIcon class="pi pi-search" />
        <InputText v-model="searchText" placeholder="Search name, zone, organization or tool" size="small" class="w-full" />
      </IconField>
    </div>

    <DataTable :value="shown" data-key="id" selection-mode="single" :selection="highlighted" :loading="loading && services.length === 0"
               size="small" class="text-sm" row-hover paginator :rows="25" :rows-per-page-options="[25, 50, 100]"
               @row-click="open($event.data)">
      <template #empty>
        <div class="py-6 text-center text-sm text-muted-color">
          {{ services.length === 0 ? 'No service is registered in the directory' : 'No service matches' }}
        </div>
      </template>
      <Column header="Service">
        <template #body="{ data }">
          <div class="cursor-pointer font-medium text-surface-950 dark:text-surface-0">{{ data.name }}</div>
          <div class="max-w-[28rem] truncate font-mono text-xs text-muted-color" v-tooltip.top="qualifiedServiceName(data)">{{ data.namespace }}</div>
        </template>
      </Column>
      <Column header="Scope" class="hidden md:table-cell">
        <template #body="{ data }">
          <RouterLink v-if="scopeLink(data)" :to="scopeLink(data)!" class="font-mono text-primary hover:underline" @click.stop>{{ scopeLabel(data) }}</RouterLink>
          <span v-else class="text-muted-color">System</span>
        </template>
      </Column>
      <Column header="Zone" class="hidden lg:table-cell">
        <template #body="{ data }"><span class="font-mono text-xs">{{ data.zone }}</span></template>
      </Column>
      <Column header="Version" class="hidden lg:table-cell">
        <template #body="{ data }"><span class="font-mono text-xs">{{ data.version ?? '—' }}</span></template>
      </Column>
      <Column header="MCP tools" style="width: 7rem">
        <template #body="{ data }">
          <span v-if="data.mcpTools?.length" class="tabular-nums">{{ data.mcpTools.length }}</span>
          <span v-else class="text-muted-color">—</span>
        </template>
      </Column>
      <Column header="Status" style="width: 7rem">
        <template #body="{ data }"><Tag :value="data.online ? 'Online' : 'Offline'" :severity="data.online ? 'success' : 'secondary'" /></template>
      </Column>
      <Column header="Since" class="hidden md:table-cell" style="width: 9rem">
        <template #body="{ data }"><TimePill v-if="data.lastStatusChange" :date="data.lastStatusChange" /></template>
      </Column>
    </DataTable>

    <SteppingDrawer v-model:visible="drawerVisible" :position="position" :total="shown.length" @step="step">
      <template #title>
        <template v-if="selected">
          <span class="truncate text-sm font-medium text-surface-950 dark:text-surface-0" v-tooltip.bottom="selected.id">{{ selected.name }}</span>
          <Tag :value="selected.online ? 'Online' : 'Offline'" :severity="selected.online ? 'success' : 'secondary'" class="shrink-0" />
        </template>
      </template>
      <RegisteredServiceDetail v-if="selected" :key="selected.id" :service="selected" />
    </SteppingDrawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import IconField from 'primevue/iconfield'
import InputIcon from 'primevue/inputicon'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import type { RegisteredService } from '@kinotic-ai/system-api'
import { PageHeader, StatusChips, SteppingDrawer, TimePill, errorMessage, useSteppingDrawer, type StatusChip } from '@kinotic-ai/frontend-common'

import RegisteredServiceDetail from '@/components/RegisteredServiceDetail.vue'
import { loadRegisteredServices, qualifiedServiceName, scopeLabel, scopeLink } from '@/util/serviceDirectory'

/** The filters the chips offer, each a test a service passes. */
const FILTERS: Record<string, { label: string, test: (service: RegisteredService) => boolean, severity?: string }> = {
  ONLINE: { label: 'Online', test: service => service.online, severity: 'success' },
  OFFLINE: { label: 'Offline', test: service => !service.online, severity: 'secondary' },
  MCP: { label: 'MCP tools', test: service => (service.mcpTools?.length ?? 0) > 0, severity: 'info' },
  SYSTEM: { label: 'System', test: service => !service.organizationId },
  APPLICATIONS: { label: 'Applications', test: service => !!service.organizationId }
}

const route = useRoute()
const router = useRouter()

const services = ref<RegisteredService[]>([])
const loading = ref(false)
const error = ref<string | null>(null)
const searchText = ref('')

// The filter lives in the URL so a link can open the page on the MCP-exposed services
const statusFilter = computed<string | null>({
  get: () => {
    const status = route.query.status
    return typeof status === 'string' && Object.hasOwn(FILTERS, status) ? status : null
  },
  set: value => { router.replace({ query: { ...route.query, status: value ?? undefined } }) }
})

const chips = computed<StatusChip[]>(() => [
  { label: 'All', value: null, count: services.value.length },
  ...Object.entries(FILTERS).map(([value, filter]) => ({
    label: filter.label,
    value,
    count: services.value.filter(filter.test).length,
    severity: filter.severity
  }))
])

const shown = computed(() => {
  const filter = statusFilter.value ? FILTERS[statusFilter.value] : null
  const needle = searchText.value.trim().toLowerCase()
  return services.value.filter(service => (!filter || filter.test(service)) && (!needle || matches(service, needle)))
})

const { selected, visible: drawerVisible, position, open, step, highlighted } = useSteppingDrawer(shown, service => service.id)

function matches(service: RegisteredService, needle: string): boolean {
  const fields = [service.id, service.zone, service.organizationId, service.applicationId, service.projectId,
                  service.description, ...(service.mcpTools ?? []).flatMap(tool => [tool.name, tool.title])]
  return fields.some(field => (field ?? '').toLowerCase().includes(needle))
}

async function load() {
  loading.value = true
  error.value = null
  try {
    services.value = await loadRegisteredServices()
  } catch (err) {
    error.value = errorMessage(err, 'Could not load the service directory')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
