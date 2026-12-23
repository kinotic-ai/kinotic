<template>
  <div class="login-page">
    <!-- A still of the onboarding the person is about to land on, shown blurred behind the sign-up's last step -->
    <div class="pointer-events-none absolute inset-0 select-none overflow-hidden bg-surface-0 blur-[3px] dark:bg-surface-900" aria-hidden="true" inert>
      <div class="flex h-16 items-center justify-between gap-3 border-b border-surface-200 px-4 md:pl-[18px] md:pr-6 dark:border-surface-800">
        <div class="flex min-w-0 items-center gap-3">
          <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-[10px] bg-surface-950 dark:ring-1 dark:ring-surface-700">
            <img src="@/assets/header-logo.svg" class="h-[18px] w-5" alt="" />
          </span>
          <span class="text-xl font-semibold tracking-[-0.2px] text-surface-950 dark:text-surface-0">Onboarding</span>
        </div>
        <span class="inline-flex min-h-9 items-center rounded-lg border border-surface-200 px-3 text-[13px] font-medium text-surface-700 dark:border-surface-700 dark:text-surface-200">
          Skip to dashboard
        </span>
      </div>

      <div class="mx-auto flex w-full max-w-[760px] flex-col gap-4 px-4 pt-8 sm:px-6 sm:pt-12">
        <p v-for="text in KIN_SAYS" :key="text"
           class="ml-8 max-w-[85%] self-start rounded-[22px] rounded-tl-md bg-surface-100 px-4 py-2.5 text-base leading-6 text-surface-950 dark:bg-surface-800 dark:text-surface-0">
          {{ text }}
        </p>
        <div class="ml-8 flex max-w-xs flex-col gap-2">
          <span v-for="answer in ANSWERS" :key="answer"
                class="flex min-h-[52px] items-center gap-3 rounded-xl border border-surface-300 px-4 py-2 text-base font-medium leading-5 text-surface-950 shadow-sm dark:border-surface-600 dark:text-surface-0">
            <span class="h-5 w-5 shrink-0 rounded-full border-2 border-surface-500 dark:border-surface-400" />
            {{ answer }}
          </span>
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
import FocusTrap from 'primevue/focustrap'
import { isDark, toggleDark, PRIVACY_POLICY_URL, TERMS_OF_SERVICE_URL } from '@kinotic-ai/frontend-common'

/**
 * The frame of a sign-up's last step: the step's content in a modal that cannot be dismissed, over a blurred still of
 * the onboarding, so the person sees where they are about to land.
 */
defineProps<{
  /** The accessible name of the modal. */
  label: string
}>()

const vFocustrap = FocusTrap

// how the onboarding opens, as OnboardingPage.vue shows it
const KIN_SAYS = ['Hi, I\'m Kin. Let\'s build your app.', 'Do you use one of these AIs?']
const ANSWERS = ['Claude', 'ChatGPT', 'Grok', 'Not yet']
</script>

