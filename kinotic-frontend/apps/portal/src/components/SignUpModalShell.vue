<template>
  <div class="login-page">
    <!-- A still of the app the person is joining, shown blurred behind the sign-up's last step -->
    <div class="pointer-events-none absolute inset-0 select-none bg-surface-0 blur-[3px] dark:bg-surface-900" aria-hidden="true" inert>
      <div class="flex h-16 items-center gap-3 border-b border-surface-200 bg-surface-0 px-[18px] dark:border-surface-800 dark:bg-surface-900">
        <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-[10px] bg-surface-950 dark:ring-1 dark:ring-surface-700">
          <img src="@/assets/header-logo.svg" class="h-[18px] w-5" alt="" />
        </span>
        <span class="text-lg text-surface-300 dark:text-surface-600">/</span>
        <span class="flex min-w-0 items-center gap-2 text-sm font-medium text-surface-950 dark:text-surface-100">
          <span class="truncate">{{ shownName }}</span>
          <ScopePill kind="organization" />
        </span>
      </div>

      <div class="app-sidebar-shell absolute bottom-0 left-0 top-16 hidden w-[256px] flex-col border-r px-4 py-4 md:flex">
        <SidebarScope :collapsed="false" :name="shownName" kind="Organization" :icon="Building2" />
        <div v-for="section in SECTIONS" :key="section.label" class="w-full pt-3 first:pt-0">
          <div class="app-sidebar-section-label mb-2 px-2 text-[11px] font-semibold uppercase tracking-[0.08em]">
            {{ section.label }}
          </div>
          <div v-for="item in section.items" :key="item.label" class="flex min-h-[36px] w-full">
            <div :class="['flex min-h-[36px] w-full items-center rounded-lg px-[10px]',
                          item.active ? 'app-sidebar-item--active-expanded' : 'app-sidebar-item--inactive']">
              <component :is="item.icon" :size="20" :stroke-width="1.75"
                         :class="item.active ? 'app-sidebar-item-icon-active' : 'app-sidebar-item-icon'" />
              <span :class="['app-sidebar-item-label ml-2 text-sm', item.active ? 'app-sidebar-item-label-active-expanded' : '']">
                {{ item.label }}
              </span>
            </div>
          </div>
        </div>
      </div>

      <div class="px-4 pt-10 md:pl-[288px] md:pr-8">
        <div class="mx-auto flex max-w-[760px] flex-col gap-6 text-center">
          <span class="text-base font-semibold text-teal-700 dark:text-teal-300">Getting started</span>
          <h2 class="text-[2.25rem] font-medium leading-[2.75rem] tracking-[-0.015em] text-surface-950 dark:text-surface-0">
            Build your first app with your AI
          </h2>
          <div class="grid gap-3 sm:grid-cols-3">
            <div v-for="assistant in ASSISTANTS" :key="assistant"
                 class="rounded-xl border border-surface-300 px-4 py-3.5 text-left text-base font-semibold text-surface-950 dark:border-surface-600 dark:text-surface-0">
              {{ assistant }}
            </div>
          </div>
          <div class="h-48 rounded-xl bg-surface-950 dark:ring-1 dark:ring-surface-700" />
        </div>
      </div>
    </div>

    <div class="absolute inset-0 bg-surface-950/40" aria-hidden="true" />

    <div class="absolute inset-0 overflow-y-auto">
      <div class="flex min-h-full items-center justify-center p-4">
        <div v-focustrap="{ autoFocus: false }" role="dialog" aria-modal="true" :aria-label="label"
             class="flex w-full max-w-[28rem] flex-col items-center rounded-xl bg-surface-0 px-8 py-8 shadow-2xl dark:bg-surface-900 dark:ring-1 dark:ring-surface-700">
          <slot />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, type Component } from 'vue'
import { Bell, Building2, ChartLine, LaptopMinimalCheck, LayoutGrid, Settings, ShieldAlert, Users, Zap } from '@lucide/vue'
import FocusTrap from 'primevue/focustrap'
import { ScopePill, SidebarScope } from '@kinotic-ai/frontend-common'

/**
 * The frame of a sign-up's last step: the step's content in a modal that cannot be dismissed, over a blurred still of
 * the organization's app, so the person sees where they are about to land.
 */
const props = defineProps<{
  /** The accessible name of the modal. */
  label: string
  /** The name the still shows for the organization; a placeholder while empty. */
  organizationName?: string
}>()

const vFocustrap = FocusTrap

interface StillItem {
  label: string
  icon: Component
  active?: boolean
}

// the organization sidebar's sections, as routes.ts declares them
const SECTIONS: { label: string, items: StillItem[] }[] = [
  { label: 'Getting started', items: [{ label: 'Quickstart', icon: Zap, active: true }] },
  {
    label: 'Organization',
    items: [
      { label: 'Applications', icon: LayoutGrid },
      { label: 'Jobs', icon: LaptopMinimalCheck },
      { label: 'Alerts', icon: Bell },
      { label: 'Vulnerabilities', icon: ShieldAlert },
      { label: 'Observability', icon: ChartLine },
    ]
  },
  { label: 'People & access', items: [{ label: 'Members', icon: Users }] },
  { label: 'Settings', items: [{ label: 'Organization settings', icon: Settings }] },
]

const ASSISTANTS = ['Claude', 'ChatGPT', 'Grok']

const shownName = computed(() => props.organizationName?.trim() || 'Your organization')
</script>
