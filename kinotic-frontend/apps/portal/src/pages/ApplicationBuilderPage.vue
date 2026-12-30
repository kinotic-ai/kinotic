<template>
  <div class="flex h-screen flex-col overflow-hidden bg-surface-0 text-surface-950 dark:bg-surface-900 dark:text-surface-0">
    <header class="flex h-16 shrink-0 items-center justify-between gap-3 border-b border-surface-200 px-4 md:pl-[18px] md:pr-6 dark:border-surface-800">
      <div class="flex min-w-0 items-center gap-3">
        <RouterLink to="/applications" class="flex h-9 w-9 shrink-0 items-center justify-center rounded-[10px] bg-surface-950 dark:ring-1 dark:ring-surface-700">
          <img src="@/assets/header-logo.svg" class="h-[18px] w-5" alt="Kinotic" />
        </RouterLink>
        <span class="text-lg text-surface-300 dark:text-surface-600">/</span>
        <span class="truncate text-sm font-medium">{{ application?.name ?? applicationId }}</span>
      </div>
      <RouterLink :to="`/application/${encodeURIComponent(applicationId)}`"
                  class="inline-flex min-h-11 items-center rounded-lg border border-surface-200 bg-surface-0 px-3.5 text-[13px] font-medium text-surface-700 transition-colors hover:border-surface-400 dark:border-surface-700 dark:bg-surface-900 dark:text-surface-200">
        Open dashboard
      </RouterLink>
    </header>
    <p v-if="error" class="p-6 text-sm text-red-600">{{ error }}</p>
    <kinotic-use v-else ref="chat" layout="builder" class="min-h-0 flex-1" .service="Kinotic.organizationUse"></kinotic-use>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import '@kinotic-ai/app-api/use'
import type { KinoticUseElement } from '@kinotic-ai/app-api/use'
import { Kinotic } from '@kinotic-ai/core'
import type { Application } from '@kinotic-ai/management-api'
import { createDebug } from '@kinotic-ai/frontend-common'

/**
 * The builder of an application, full screen: the member's conversation with Kin about the application on the left,
 * and the application as it is deployed on the right. A message handed over in the navigation's state, as the
 * onboarding does with what the person asked to build, is sent as the conversation's next message.
 */

const props = defineProps<{ applicationId: string }>()

const debug = createDebug('builder')

const chat = ref<KinoticUseElement | null>(null)
const application = ref<Application | null>(null)
const error = ref<string | null>(null)

onMounted(async () => {
  try {
    const [found, conversation] = await Promise.all([
      Kinotic.applications.findById(props.applicationId),
      Kinotic.organizationUse.createApplicationConversationIfNotExist(props.applicationId)
    ])
    application.value = found
    const state = window.history.state as { message?: string } | null
    const message = state?.message
    if (message) {
      // taken out of the history entry, so a reload does not send it again
      window.history.replaceState({ ...state, message: undefined }, '')
    }
    if (chat.value) {
      chat.value.previewUrl = found?.primaryUiUrl ?? null
      chat.value.openConversation(conversation, message)
    }
  } catch (err) {
    debug('Failed to open the builder of %s: %O', props.applicationId, err)
    error.value = err instanceof Error ? err.message : String(err)
  }
})
</script>
