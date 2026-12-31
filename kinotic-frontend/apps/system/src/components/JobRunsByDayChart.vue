<template>
  <DashboardSection :icon="ChartColumn" :tint="tint" :title="`Job runs, last ${days} days`"
                    description="Per day, and how many failed." :link-to="viewAllTo">
    <div v-if="runs.length === 0" class="flex h-44 items-center justify-center text-sm text-muted-color">
      No runs in the last {{ days }} days
    </div>
    <!-- vue-echarts sizes from inline style, so the fixed height lives on a wrapper -->
    <div v-else class="h-48 w-full px-3 pt-3">
      <VChart style="height: 100%; width: 100%;" :option="option" autoresize />
    </div>
  </DashboardSection>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { RouteLocationRaw } from 'vue-router'
import { ChartColumn } from '@lucide/vue'
import VChart from 'vue-echarts'
import '@/util/echarts'

import { ExecutionStatus, type JobRun } from '@kinotic-ai/management-api'
import { DashboardSection, DatetimeUtil, accentColor, chartGridColor, chartLegend, chartTextColor, chartTooltip, isDark } from '@kinotic-ai/frontend-common'

const DAY_MS = 24 * 60 * 60 * 1000

/**
 * How many runs started on each of the last {@code days} days, stacked by outcome: the ones
 * that completed, the ones that finished with a warning, and the ones that failed. Runs still
 * going or cancelled are not drawn.
 */
const props = withDefaults(defineProps<{
  /** The icon tint of the page it sits on, one of TINTS. */
  tint: string
  runs: JobRun[]
  days?: number
  viewAllTo?: RouteLocationRaw
}>(), { days: 7 })

const buckets = computed(() => {
  const start = new Date()
  start.setHours(0, 0, 0, 0)
  const firstDay = start.getTime() - (props.days - 1) * DAY_MS
  const ret = Array.from({ length: props.days }, (_, i) => {
    const day = new Date(firstDay + i * DAY_MS)
    return { label: day.toLocaleDateString(undefined, { weekday: 'short', day: 'numeric' }), completed: 0, warning: 0, failed: 0 }
  })
  for (const run of props.runs) {
    const started = DatetimeUtil.toEpochMillis(run.started)
    if (started === null) continue
    const index = Math.floor((started - firstDay) / DAY_MS)
    const bucket = ret[index]
    if (!bucket) continue
    if (run.status === ExecutionStatus.COMPLETED) {
      bucket.completed += 1
    } else if (run.status === ExecutionStatus.WARNING) {
      bucket.warning += 1
    } else if (run.status === ExecutionStatus.FAILED) {
      bucket.failed += 1
    }
  }
  return ret
})

const option = computed(() => {
  const dark = isDark.value
  const surface = dark ? '#171717' : '#ffffff'
  // Zero-count days carry null data: nothing draws, but the day keeps its slot on the axis
  const series = (name: string, key: 'completed' | 'warning' | 'failed', color: string) => ({
    name,
    type: 'bar',
    stack: 'runs',
    barMaxWidth: 28,
    data: buckets.value.map(bucket => bucket[key] > 0 ? bucket[key] : null),
    itemStyle: { color, borderColor: surface, borderWidth: 1, borderRadius: 2 }
  })
  return {
    animationDuration: 300,
    // containLabel keeps the axis labels inside the grid's box; the bottom margin is the legend's row
    grid: { left: 8, right: 16, top: 12, bottom: 36, containLabel: true },
    tooltip: chartTooltip(dark, { pointer: 'shadow', totalLabel: 'Total runs' }),
    legend: chartLegend(dark),
    xAxis: {
      type: 'category',
      data: buckets.value.map(bucket => bucket.label),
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
      series('Completed', 'completed', accentColor('green', dark)),
      series('Warning', 'warning', accentColor('amber', dark)),
      series('Failed', 'failed', accentColor('red', dark))
    ]
  }
})
</script>
