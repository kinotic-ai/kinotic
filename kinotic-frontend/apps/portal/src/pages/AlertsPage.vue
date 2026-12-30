<template>
  <div class="flex flex-col">
    <PageHeader title="Alerts"
                :description="`What needs attention in ${scope.where}, newest first. An alert is raised when the problem is found and clears itself once the problem is gone.`">
      <template #actions>
        <Button label="Refresh" icon="pi pi-refresh" severity="secondary" outlined :loading="loading" @click="load" />
      </template>
    </PageHeader>

    <Message v-if="error" severity="error" :closable="false" class="mb-4">{{ error }}</Message>

    <Message v-if="vulnerabilities" severity="warn" :closable="false" class="mb-4">
      {{ vulnerabilities.toLocaleString() }} vulnerability {{ vulnerabilities === 1 ? 'alert has' : 'alerts have' }} not been acknowledged.
      <RouterLink :to="scope.vulnerabilities" class="font-medium underline">Open Vulnerabilities</RouterLink>
    </Message>

    <DashboardSection :icon="Bell" :tint="alerts.length ? TINTS.red : TINTS.green" title="Alerts" :count="total ?? undefined"
                      description="Acknowledge marks an alert as seen; it stays until the problem is gone. Restart replaces a failing microservice's VM.">
      <DataTable :value="alerts" size="small" class="text-sm" data-key="id" :loading="loading">
        <template #empty>
          <EmptyChartCharacter class="py-6" title="Nothing needs attention" :hint="`No alert is open in ${scope.where}.`" />
        </template>
        <Column header="Alert">
          <template #body="{ data }">
            <div class="font-medium text-surface-950 dark:text-surface-0">{{ LABELS[data.type as AlertType] }}</div>
            <div class="text-[0.8125rem] text-surface-600 dark:text-surface-300">{{ data.reason }}</div>
          </template>
        </Column>
        <Column header="Project" style="width: 18%">
          <template #body="{ data }">
            <RouterLink v-if="data.projectId"
                        :to="{ name: 'project-deployment', params: { applicationId: data.applicationId, projectId: data.projectId } }"
                        class="font-medium text-primary hover:underline">{{ data.projectId }}</RouterLink>
            <div v-if="applicationId === null" class="text-xs text-muted-color">{{ data.applicationId }}</div>
          </template>
        </Column>
        <Column header="Raised" style="width: 10rem">
          <template #body="{ data }"><TimePill :date="data.created" /></template>
        </Column>
        <Column style="width: 15rem">
          <template #body="{ data }">
            <div class="flex items-center justify-end gap-2">
              <Button v-if="data.type === AlertType.MICROSERVICE_FAILING" label="Restart" size="small" severity="secondary" outlined
                      :loading="acting === data.id" @click="confirmRestart(data)" />
              <Tag v-if="data.acknowledged" value="Seen" severity="secondary" />
              <Button v-else label="Acknowledge" size="small" text :loading="acting === data.id" @click="acknowledge(data)" />
            </div>
          </template>
        </Column>
      </DataTable>
      <p v-if="total !== null && total > DEEPEST_PAGED" class="border-t border-surface-200 px-5 py-3 text-sm text-muted-color dark:border-surface-700">
        The newest {{ DEEPEST_PAGED.toLocaleString() }} of {{ total.toLocaleString() }} alerts are listed.
      </p>
      <TablePaginator v-if="paged" class="border-t border-surface-200 px-5 py-3 dark:border-surface-700"
                      :first="first" :rows="pageSize" :total-records="paged"
                      :rows-per-page-options="PAGE_SIZES" @page="onPage" />
    </DashboardSection>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink, type RouteLocationRaw } from 'vue-router'
import Button from 'primevue/button'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import { Bell } from '@lucide/vue'
import { DashboardSection, EmptyChartCharacter, errorMessage, PageHeader, showErrorToast, TablePaginator, TimePill, TINTS, usePaging } from '@kinotic-ai/frontend-common'
import { Direction, Kinotic, Order, type Page, Pageable, Sort } from '@kinotic-ai/core'
import { AlertType, type Alert } from '@kinotic-ai/management-api'

/**
 * The alerts of the organization (application id null) or of one application, apart from its
 * vulnerabilities, which have their own page and are counted here: each alert with what went wrong,
 * the project it concerns, and the fix it has.
 */
const props = withDefaults(defineProps<{
  applicationId?: string | null
}>(), {
  applicationId: null,
})

const PAGE_SIZES = [25, 50, 100]
// how deep into its results a search reads, which every page size above divides, so the last page ends on it
const DEEPEST_PAGED = 10_000
const NEWEST_FIRST = new Sort()
NEWEST_FIRST.orders = [new Order('created', Direction.DESC), new Order('id', Direction.ASC)]

const LISTED_TYPES = [AlertType.MICROSERVICE_FAILING]
const VULNERABILITIES = [AlertType.VULNERABILITY]

/** What each listed type of alert is called. */
const LABELS: Partial<Record<AlertType, string>> = {
  [AlertType.MICROSERVICE_FAILING]: 'Microservice failing',
}

// what the page lists, as it states it and as the service reads it
const scope = computed(() => {
  const service = Kinotic.alerts
  const { applicationId } = props
  let ret: {
    where: string
    vulnerabilities: RouteLocationRaw
    findPage: (pageable: Pageable) => Promise<Page<Alert>>
    countVulnerabilities: () => Promise<number>
  }
  if (applicationId !== null) {
    ret = {
      where: 'this application',
      vulnerabilities: { name: 'application-vulnerabilities', params: { applicationId } },
      findPage: pageable => service.findAllForApplication(applicationId, LISTED_TYPES, pageable),
      countVulnerabilities: () => service.countUnacknowledgedForApplication(applicationId, VULNERABILITIES),
    }
  } else {
    ret = {
      where: 'your organization',
      vulnerabilities: { name: 'vulnerabilities' },
      findPage: pageable => service.findAll(LISTED_TYPES, pageable),
      countVulnerabilities: () => service.countUnacknowledged(VULNERABILITIES),
    }
  }
  return ret
})

const toast = useToast()
const confirm = useConfirm()
const alerts = ref<Alert[]>([])
const total = ref<number | null>(null)
const vulnerabilities = ref<number | null>(null)
const loading = ref(true)
const acting = ref<string | null>(null)
const error = ref<string | null>(null)
// the alerts the paginator offers pages for
const paged = computed(() => Math.min(total.value ?? 0, DEEPEST_PAGED))
const { first, pageSize, page: pageShown, onPage } = usePaging(25, () => void load())

// only the response to the latest request is shown
let latestLoad = 0

async function load(): Promise<void> {
  const current = ++latestLoad
  loading.value = true
  // the count is a banner beside the list, so its failure leaves the list standing
  void scope.value.countVulnerabilities().then(count => {
    if (current === latestLoad) {
      vulnerabilities.value = count
    }
  }).catch(() => {
    if (current === latestLoad) {
      vulnerabilities.value = null
    }
  })
  try {
    const page = await scope.value.findPage(Pageable.create(pageShown.value, pageSize.value, NEWEST_FIRST))
    if (current === latestLoad) {
      alerts.value = page.content ?? []
      total.value = page.totalElements ?? alerts.value.length
      error.value = null
      if (paged.value > 0 && first.value >= paged.value) {
        // the alerts of the page shown cleared, so the last page that still has any is read
        first.value = Math.floor((paged.value - 1) / pageSize.value) * pageSize.value
        void load()
      }
    }
  } catch (err) {
    if (current === latestLoad) {
      error.value = errorMessage(err, 'The alerts could not be loaded')
    }
  } finally {
    if (current === latestLoad) {
      loading.value = false
    }
  }
}

async function acknowledge(alert: Alert): Promise<void> {
  acting.value = alert.id
  try {
    await Kinotic.alerts.acknowledge(alert.id)
    await load()
  } catch (err) {
    showErrorToast(toast, 'The alert could not be acknowledged', err)
  } finally {
    acting.value = null
  }
}

function confirmRestart(alert: Alert): void {
  confirm.require({
    header: 'Restart microservice',
    message: 'Restart the microservice? Its VM is stopped and a fresh one started. The alert clears once the microservice is deployed.',
    icon: 'pi pi-exclamation-triangle',
    acceptProps: { label: 'Restart', severity: 'danger' },
    rejectProps: { label: 'Cancel', severity: 'secondary', outlined: true },
    accept: () => void restart(alert)
  })
}

async function restart(alert: Alert): Promise<void> {
  acting.value = alert.id
  try {
    await Kinotic.microserviceDeployments.restart(alert.subjectId ?? '')
    toast.add({ severity: 'success', summary: 'Restart requested', life: 3000 })
    await load()
  } catch (err) {
    showErrorToast(toast, 'The microservice could not be restarted', err)
  } finally {
    acting.value = null
  }
}

// another application opened in the same route shows none of the previous one's alerts while its own load
watch(() => props.applicationId, () => {
  alerts.value = []
  total.value = null
  vulnerabilities.value = null
  error.value = null
  first.value = 0
  void load()
}, { immediate: true })
</script>
