<template>
  <DashboardSection :icon="UserPlus" :tint="TINTS.blue" title="Sign-ups per day"
                    description="The organizations created on each day of the period, in your time zone, from the hourly rollup.">
    <div v-if="total === 0" class="flex h-44 items-center justify-center text-sm text-muted-color">
      No sign-ups in the period
    </div>
    <!-- vue-echarts sizes from inline style, so the fixed height lives on a wrapper -->
    <div v-else class="h-48 w-full px-3 pt-3">
      <VChart style="height: 100%; width: 100%;" :option="option" autoresize />
    </div>
  </DashboardSection>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { UserPlus } from '@lucide/vue'
import VChart from 'vue-echarts'
import '@/util/echarts'

import type { SignUpTrendPoint } from '@kinotic-ai/system-api'
import { DashboardSection, DatetimeUtil, TINTS, accentColor, chartGridColor, chartTextColor, chartTooltip, isDark } from '@kinotic-ai/frontend-common'

/**
 * How many organizations signed up on each day of the summary's period.
 */
const props = defineProps<{
  points: SignUpTrendPoint[]
}>()

const total = computed(() => props.points.reduce((sum, point) => sum + point.signUpCount, 0))

const option = computed(() => {
  const dark = isDark.value
  return {
    animationDuration: 300,
    grid: { left: 8, right: 16, top: 12, bottom: 8, containLabel: true },
    tooltip: chartTooltip(dark, { pointer: 'shadow' }),
    xAxis: {
      type: 'category',
      data: props.points.map(point => DatetimeUtil.formatDayLabel(point.day)),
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
    series: [{
      name: 'Sign-ups',
      type: 'bar',
      barMaxWidth: 28,
      data: props.points.map(point => point.signUpCount),
      itemStyle: { color: accentColor('blue', dark), borderRadius: 2 }
    }]
  }
})
</script>
