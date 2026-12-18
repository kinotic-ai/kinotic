<template>
  <FormDrawer :visible="activity !== null" :title="activity?.organizationName ?? ''"
              :description="activity ? place : undefined" @close="emit('close')">
    <div v-if="activity" class="flex flex-col gap-5">
      <section>
        <h3 class="mb-1 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">Founder</h3>
        <FactList :facts="founder" />
      </section>

      <section>
        <h3 class="mb-1 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">Milestones</h3>
        <FactList :facts="milestones" />
      </section>

      <section>
        <h3 class="mb-1 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">Last 7 / 30 days</h3>
        <FactList :facts="usage" />
      </section>

      <section>
        <h3 class="mb-2 text-[0.6875rem] font-semibold uppercase tracking-wider text-muted-color">Daily, last {{ HISTORY_DAYS }} days</h3>
        <Message v-if="error" severity="error" :closable="false">{{ error }}</Message>
        <div v-else-if="history.length === 0" class="flex h-40 items-center justify-center text-sm text-muted-color">
          No daily rollups recorded yet
        </div>
        <!-- vue-echarts sizes from inline style, so the fixed height lives on a wrapper -->
        <div v-else class="h-48 w-full">
          <VChart style="height: 100%; width: 100%;" :option="option" autoresize />
        </div>
      </section>
    </div>

    <template #footer>
      <Button label="Open organization" severity="secondary" outlined @click="activity && emit('open', activity.id)" />
    </template>
  </FormDrawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Button from 'primevue/button'
import Message from 'primevue/message'
import VChart from 'vue-echarts'
import { Activity, BrainCircuit, Building2, CloudUpload, Database, LayoutGrid, Mail, Megaphone, MessagesSquare, UserCheck, UserPlus, UserRound, Users } from '@lucide/vue'
import '@/util/echarts'

import { Kinotic } from '@kinotic-ai/core'
import { DeviceType, type OrganizationActivity, type OrganizationActivitySnapshot } from '@kinotic-ai/system-api'
import { DatetimeUtil, FactList, FormDrawer, accentColor, chartGridColor, chartLegend, chartTextColor, chartTooltip,
         errorMessage, isDark } from '@kinotic-ai/frontend-common'

const HISTORY_DAYS = 30

const DAY_MS = 86_400_000

const DEVICE_LABELS: Record<DeviceType, string> = {
  [DeviceType.DESKTOP]: 'Desktop',
  [DeviceType.MOBILE]: 'Mobile',
  [DeviceType.TABLET]: 'Tablet',
  [DeviceType.UNKNOWN]: 'No user agent'
}

/**
 * One organization's customer insights in a side panel: when it reached each milestone, how much it used
 * Kinotic over the last 7 and 30 days, and its daily activity. Emits {@code open} with the organization's id
 * to go to the organization, and {@code close} when dismissed.
 */
const props = defineProps<{
  /** The organization to show, or null to keep the panel closed. */
  activity: OrganizationActivity | null
}>()

const emit = defineEmits<{
  (e: 'open', organizationId: string): void
  (e: 'close'): void
}>()

const history = ref<OrganizationActivitySnapshot[]>([])
const error = ref<string | null>(null)

const place = computed(() => {
  const activity = props.activity
  const parts = [activity?.region, activity?.country].filter(part => part)
  const where = parts.length > 0 ? `Signed up from ${parts.join(', ')}` : 'Sign-up location not recorded'
  return activity?.deviceType ? `${where} on ${DEVICE_LABELS[activity.deviceType]}` : where
})

// a milestone reads as its date and how many days after the sign-up it came
function milestone(date: string | null): string | null {
  const activity = props.activity
  if (!activity || !date) {
    return null
  }
  const days = Math.max(0, Math.round((new Date(date).getTime() - new Date(activity.created).getTime()) / DAY_MS))
  return `${DatetimeUtil.formatLocaleDate(date)} · ${days === 0 ? 'same day' : `day ${days}`}`
}

const founder = computed(() => {
  const activity = props.activity
  return activity ? [
    { label: 'Name', icon: UserRound, value: activity.founderName ?? 'Not recorded' },
    { label: 'Email', icon: Mail, value: activity.founderEmail ?? 'Not recorded' },
    { label: 'Ad', icon: Megaphone, value: adOf(activity) },
    { label: 'Meta campaign / ad', icon: Megaphone,
      value: [activity.metaAdClick?.campaignId, activity.metaAdClick?.adId].filter(id => id).join(' / ') || 'Not recorded' }
  ] : []
})

// the ad as utm_source / utm_campaign / utm_content, the tags the summary groups ads by
function adOf(activity: OrganizationActivity): string {
  const tags = activity.utmTags
  const parts = tags ? [tags.source, tags.campaign, tags.content].filter(part => part) : []
  return parts.length > 0 ? parts.join(' / ') : 'No campaign'
}

const milestones = computed(() => {
  const activity = props.activity
  return activity ? [
    { label: 'Signed up', icon: Building2, value: DatetimeUtil.formatLocaleDate(activity.created) },
    { label: 'LLM connected', icon: BrainCircuit, value: milestone(activity.llmFirstConnected) ?? 'Not yet' },
    { label: 'First app', icon: LayoutGrid, value: milestone(activity.firstApplicationCreated) ?? 'Not yet' },
    { label: 'First deploy', icon: CloudUpload, value: milestone(activity.firstDeployed) ?? 'Not yet' },
    { label: 'First app user', icon: UserPlus, value: milestone(activity.firstApplicationUserCreated) ?? 'Not yet' }
  ] : []
})

const usage = computed(() => {
  const activity = props.activity
  return activity ? [
    { label: 'Status', icon: Activity, value: activity.active ? 'Active in the last 7 days' : 'Idle for 7 days' },
    { label: 'Member calls', icon: Users,
      value: `${activity.memberCallsLast7Days} / ${activity.memberCallsLast30Days} by ${activity.memberCount} members` },
    { label: 'App user calls', icon: UserCheck,
      value: `${activity.applicationUserCallsLast7Days} / ${activity.applicationUserCallsLast30Days} by ${activity.applicationUserCount} app users` },
    { label: 'LLM tool calls', icon: BrainCircuit, value: `${activity.llmCallsLast7Days} / ${activity.llmCallsLast30Days}` },
    { label: 'Assistant turns', icon: MessagesSquare, value: `${activity.assistantTurnsLast7Days} / ${activity.assistantTurnsLast30Days}` },
    { label: 'Data model', icon: Database,
      value: `${activity.entityDefinitionCount} entities in ${activity.projectCount} ${activity.projectCount === 1 ? 'project' : 'projects'}` },
    { label: 'Last sign-in', icon: Users, value: activity.lastSignedIn ? DatetimeUtil.formatRelativeDate(activity.lastSignedIn) : 'Never' }
  ] : []
})

const option = computed(() => {
  const dark = isDark.value
  const series = (name: string, data: number[], color: string) => ({
    name,
    type: 'bar',
    barMaxWidth: 14,
    data: data.map(count => count > 0 ? count : null),
    itemStyle: { color, borderRadius: 2 }
  })
  return {
    animationDuration: 300,
    grid: { left: 8, right: 8, top: 12, bottom: 36, containLabel: true },
    tooltip: chartTooltip(dark, { pointer: 'shadow' }),
    legend: chartLegend(dark),
    xAxis: {
      type: 'category',
      data: history.value.map(snapshot => DatetimeUtil.formatDayLabel(snapshot['@timestamp'])),
      axisLine: { lineStyle: { color: chartGridColor(dark) } },
      axisTick: { show: false },
      axisLabel: { color: chartTextColor(dark), fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: chartGridColor(dark) } },
      axisLabel: { color: chartTextColor(dark), fontSize: 11 }
    },
    series: [
      series('Member calls, 7 days', history.value.map(snapshot => snapshot.memberCallsLast7Days), accentColor('sky', dark)),
      series('App user calls, 7 days', history.value.map(snapshot => snapshot.applicationUserCallsLast7Days), accentColor('teal', dark)),
      series('LLM tool calls, 7 days', history.value.map(snapshot => snapshot.llmCallsLast7Days), accentColor('violet', dark)),
      series('Assistant turns, 7 days', history.value.map(snapshot => snapshot.assistantTurnsLast7Days), accentColor('amber', dark))
    ]
  }
})

watch(() => props.activity?.id, async organizationId => {
  history.value = []
  error.value = null
  if (organizationId) {
    try {
      const since = new Date(Date.now() - HISTORY_DAYS * DAY_MS).toISOString()
      history.value = await Kinotic.organizationActivities.findHistory(organizationId, since)
    } catch (e) {
      error.value = errorMessage(e, 'Failed to load the daily activity')
    }
  }
})
</script>
