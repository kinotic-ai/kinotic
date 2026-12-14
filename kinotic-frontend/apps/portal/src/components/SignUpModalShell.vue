<template>
  <div class="login-page">
    <!-- A still of the app the person is joining, shown blurred behind the sign-up's last step -->
    <div class="pointer-events-none absolute inset-0 select-none overflow-hidden bg-surface-0 blur-[3px] dark:bg-surface-900" aria-hidden="true" inert>
      <div class="flex h-16 items-center justify-between gap-2 border-b border-surface-200 bg-surface-0 px-4 md:pl-[18px] md:pr-6 dark:border-surface-800 dark:bg-surface-900">
        <div class="flex min-w-0 items-center gap-2 md:gap-3">
          <div class="flex shrink-0 items-center md:w-[43px]">
            <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-[10px] bg-surface-950 dark:ring-1 dark:ring-surface-700">
              <img src="@/assets/header-logo.svg" class="h-[18px] w-5" alt="" />
            </span>
          </div>
          <span class="text-lg text-surface-300 md:flex md:w-0 md:justify-center dark:text-surface-600">/</span>
          <span class="flex min-w-0 items-center gap-2 text-sm font-medium text-surface-950 dark:text-surface-100">
            <span class="truncate">{{ shownName }}</span>
            <ScopePill kind="organization" />
          </span>
        </div>
        <div class="flex shrink-0 items-center gap-2">
          <HeaderSearchButton />
          <HeaderIconButton label="Send feedback" tooltip="">
            <MessageSquarePlus :size="18" :stroke-width="1.75" />
          </HeaderIconButton>
          <HeaderIconButton class="max-sm:hidden" label="Help" tooltip="">
            <CircleHelp :size="18" :stroke-width="1.75" />
          </HeaderIconButton>
          <HeaderIconButton label="Theme" tooltip="">
            <component :is="isDark ? Sun : Moon" :size="18" :stroke-width="1.75" />
          </HeaderIconButton>
        </div>
      </div>

      <div class="app-sidebar-shell absolute bottom-0 left-0 top-16 hidden w-[256px] flex-col justify-between border-r px-4 py-4 md:flex">
        <div class="flex w-full flex-col">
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
        <div class="flex w-full items-center gap-3 rounded-lg px-1 py-2">
          <Avatar :label="initials" shape="circle" class="shrink-0" />
          <div class="min-w-0">
            <div class="truncate text-sm font-semibold text-surface-950 dark:text-surface-0">{{ shownPerson }}</div>
            <div class="app-subtle-text truncate text-xs">{{ shownName }}</div>
          </div>
        </div>
      </div>

      <div class="px-4 pt-4 md:pl-[288px] md:pr-8 md:pt-6">
        <h1 class="mb-6 text-[1.875rem] font-medium leading-9 tracking-[-0.01em] text-surface-950 dark:text-surface-0">Quickstart</h1>
        <div class="mx-auto flex w-full max-w-[1120px] flex-col gap-6 pb-10">
          <header class="pb-2 text-center">
            <span class="text-base font-semibold text-teal-700 dark:text-teal-300">Getting started</span>
            <h2 class="mt-3 text-[2.25rem] font-medium leading-[2.75rem] tracking-[-0.015em] text-surface-950 dark:text-surface-0">
              Build your first app with your AI
            </h2>
            <p class="mx-auto mt-4 max-w-[560px] text-sm text-muted-color">
              Pick the AI you use and paste one message into it. It installs the Kinotic plugin, helps you sign in,
              and asks what you want to build.
            </p>
          </header>

          <div class="mx-auto flex w-full max-w-[760px] flex-col gap-8">
            <section class="flex flex-col gap-3.5">
              <h2 :class="STEP_HEADING_CLASS"><span :class="STEP_NUMBER_CLASS">1</span>Choose your AI</h2>
              <div class="grid gap-3 sm:grid-cols-3">
                <div v-for="(assistant, index) in ASSISTANTS" :key="assistant.name"
                     :class="['flex items-center gap-3 rounded-xl border px-4 py-3.5',
                              index === 0
                                ? 'border-surface-950 bg-surface-50 ring-1 ring-surface-950 dark:border-surface-0 dark:bg-surface-800 dark:ring-surface-0'
                                : 'border-surface-300 bg-surface-0 dark:border-surface-600 dark:bg-surface-900']">
                  <span class="min-w-0 flex-1">
                    <span class="block text-base font-semibold text-surface-950 dark:text-surface-0">{{ assistant.name }}</span>
                    <span class="block text-xs text-muted-color">{{ assistant.agent }}</span>
                  </span>
                  <span :class="['flex h-5 w-5 shrink-0 items-center justify-center rounded-full',
                                 index === 0
                                   ? 'bg-surface-950 text-surface-0 dark:bg-surface-0 dark:text-surface-950'
                                   : 'ring-1 ring-inset ring-surface-400 dark:ring-surface-500']">
                    <Check v-if="index === 0" :size="12" :stroke-width="3.5" />
                  </span>
                </div>
              </div>
            </section>

            <section class="flex flex-col gap-3.5">
              <h2 :class="STEP_HEADING_CLASS"><span :class="STEP_NUMBER_CLASS">2</span>Copy this and paste it into Claude Code</h2>
              <div class="overflow-hidden rounded-xl bg-surface-950 dark:ring-1 dark:ring-surface-700">
                <pre class="whitespace-pre-wrap break-words px-5 pb-4 pt-5 font-mono text-[13px] leading-6 text-surface-100">{{ MESSAGE }}</pre>
                <div class="flex flex-wrap items-center justify-between gap-3 border-t border-surface-800 py-3 pl-5 pr-3">
                  <span class="text-xs text-surface-400">Paste it into a new Claude Code session.</span>
                  <span class="inline-flex items-center gap-2 rounded-md bg-surface-0 px-4 py-2 text-sm font-semibold text-surface-950">
                    <Copy :size="15" :stroke-width="2" />
                    Copy message
                  </span>
                </div>
              </div>
              <span class="py-1 text-sm font-medium text-surface-700 dark:text-surface-200">Prefer to set it up yourself?</span>
            </section>
          </div>
        </div>
      </div>
    </div>

    <div class="absolute inset-0 bg-surface-950/40" aria-hidden="true" />

    <div class="absolute inset-0 overflow-y-auto">
      <div class="flex min-h-full items-center justify-center p-4">
        <div v-focustrap="{ autoFocus: false }" role="dialog" aria-modal="true" :aria-label="label"
             class="relative flex w-full max-w-[28rem] flex-col items-center rounded-xl bg-surface-0 px-8 py-8 shadow-2xl dark:bg-surface-900 dark:ring-1 dark:ring-surface-700">
          <button type="button" class="login-theme-toggle" :aria-label="isDark ? 'Switch to light mode' : 'Switch to dark mode'"
                  @click="toggleDark()">
            <span :class="isDark ? 'pi pi-sun' : 'pi pi-moon'"></span>
          </button>
          <slot />
          <footer class="login-footer mt-6">
            <a :href="TERMS_OF_SERVICE_URL" target="_blank" rel="noopener" class="login-footer__link">Terms of Service</a>
            <span class="login-footer__divider">|</span>
            <a :href="PRIVACY_POLICY_URL" target="_blank" rel="noopener" class="login-footer__link">Privacy Policy</a>
          </footer>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, type Component } from 'vue'
import { Bell, Building2, ChartLine, Check, CircleHelp, Copy, LaptopMinimalCheck, LayoutGrid, MessageSquarePlus, Moon, Settings,
         ShieldAlert, Sun, Users, Zap } from '@lucide/vue'
import Avatar from 'primevue/avatar'
import FocusTrap from 'primevue/focustrap'
import { HeaderIconButton, HeaderSearchButton, isDark, ScopePill, SidebarScope, toggleDark,
         PRIVACY_POLICY_URL, TERMS_OF_SERVICE_URL } from '@kinotic-ai/frontend-common'

/**
 * The frame of a sign-up's last step: the step's content in a modal that cannot be dismissed, over a blurred still of
 * the organization's app, so the person sees where they are about to land.
 */
const props = defineProps<{
  /** The accessible name of the modal. */
  label: string
  /** The name the still shows for the organization; a placeholder while empty. */
  organizationName?: string
  /** The name the still shows for the person signing up; a placeholder while empty. */
  personName?: string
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

// the Quickstart page's choices and message, as QuickstartPage.vue shows them for Claude
const ASSISTANTS = [
  { name: 'Claude', agent: 'Claude Code' },
  { name: 'ChatGPT', agent: 'Codex' },
  { name: 'Grok', agent: 'Grok Build' },
]

const MESSAGE = `I want to build and deploy an app on Kinotic. Set yourself up first:

1. Install the Kinotic plugin by running:
   claude plugin marketplace add kinotic-ai/agent-plugin
   claude plugin install kinotic@kinotic
2. Tell me what I need to do to sign in to Kinotic.
3. Then ask me what I want to build.`

const STEP_HEADING_CLASS = 'flex items-center gap-3 text-lg font-semibold text-surface-950 dark:text-surface-0'
const STEP_NUMBER_CLASS = 'flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-surface-950 text-xs font-semibold text-surface-0 dark:bg-surface-0 dark:text-surface-950'

const shownName = computed(() => props.organizationName?.trim() || 'Your organization')

const shownPerson = computed(() => props.personName?.trim() || 'You')

const initials = computed(() => shownPerson.value.split(/\s+/).slice(0, 2).map(word => word[0]?.toUpperCase() ?? '').join(''))
</script>
