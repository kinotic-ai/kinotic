<template>
  <DashboardSection :icon="Activity" :tint="TINTS.green" :title="`Active organizations, last ${days} days`"
                    description="Per day of the rollup: the organizations active in the 7 days before it, and the rest.">
    <div v-if="points.length === 0" class="flex h-44 items-center justify-center text-sm text-muted-color">
      No rollups recorded in the last {{ days }} days
    </div>
    <!-- vue-echarts sizes from inline style, so the fixed height lives on a wrapper -->
    <div v-else class="h-48 w-full px-3 pt-3">
      <VChart style="height: 100%; width: 100%;" :option="option" autoresize />
    </div>
  </DashboardSection>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Activity } from '@lucide/vue'
import VChart from 'vue-echarts'
import '@/util/echarts'

import type { OrganizationActivityTrendPoint } from '@kinotic-ai/system-api'
import { DashboardSection, DatetimeUtil, TINTS, accentColor, chartGridColor, chartLegend, chartTextColor, chartTooltip, isDark } from '@kinotic-ai/frontend-common'

/**
 * How many organizations the first rollup of each of the last {@code days} days found active, stacked on the ones
 * it found idle.
 */
const props = defineProps<{
  points: OrganizationActivityTrendPoint[]
  days: number
}>()

const option = computed(() => {
  const dark = isDark.value
  const surface = dark ? '#171717' : '#ffffff'
  // a point's day starts at UTC midnight, so its label is that UTC date read as a local date
  const labels = props.points.map(point => {
    const day = new Date(point.day)
    return DatetimeUtil.formatDayLabel(new Date(day.getUTCFullYear(), day.getUTCMonth(), day.getUTCDate()))
  })
  const series = (name: string, data: number[], color: string) => ({
    name,
    type: 'bar',
    stack: 'organizations',
    barMaxWidth: 28,
    data: data.map(count => count > 0 ? count : null),
    itemStyle: { color, borderColor: surface, borderWidth: 1, borderRadius: 2 }
  })
  return {
    animationDuration: 300,
    grid: { left: 8, right: 16, top: 12, bottom: 36, containLabel: true },
    tooltip: chartTooltip(dark, { pointer: 'shadow', totalLabel: 'Organizations' }),
    legend: chartLegend(dark),
    xAxis: {
      type: 'category',
      data: labels,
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
      series('Active', props.points.map(point => point.activeCount), accentColor('green', dark)),
      series('Idle', props.points.map(point => point.organizationCount - point.activeCount), dark ? '#52525B' : '#D4D4D8')
    ]
  }
})
</script>
