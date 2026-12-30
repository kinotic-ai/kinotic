<template>
  <JobRunProgress :key="jobRunId" :job-run-id="jobRunId"
                  :failure-of="systemRun ? undefined : ProjectDeployResultNames.failureOf"
                  :next-step="retryHint" @loaded="onLoaded" />
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { JobRun } from '@kinotic-ai/management-api'
import { JobRunProgress, ProjectDeployResultNames } from '@kinotic-ai/frontend-common/management'

/**
 * One job run's progress, step by step, with each step's detail. A failed deployment explains its
 * failure as a deployment, and a failed system run, an organization's delete included, says how to run it again. Without the
 * organization the run belongs to, it emits that organization once the run is loaded.
 */
const props = defineProps<{
  jobRunId: string
  organizationId?: string
}>()

const emit = defineEmits<{
  (e: 'organization', organizationId: string | null): void
}>()

const SYSTEM_JOB_RETRY_HINT = 'To try again, start the job again with Run system job on the Jobs page.'
const ORGANIZATION_DELETE_RETRY_HINT = 'To try again, delete the organization again on the Organizations page.'
// the name of an organization's delete run is this followed by the organization's id
const ORGANIZATION_DELETE_JOB_PREFIX = 'organization-delete-'

// true once the loaded run is one of the system's runs, which no organization owns
const systemRun = ref(false)
// true once the loaded run is an organization's delete, which the system owns but Run system job cannot start
const organizationDelete = ref(false)

const retryHint = computed(() => organizationDelete.value ? ORGANIZATION_DELETE_RETRY_HINT
  : systemRun.value ? SYSTEM_JOB_RETRY_HINT : undefined)

// another run's organization is cleared at once, so a run that fails to load never shows the last one's
watch(() => props.jobRunId, () => {
  systemRun.value = false
  organizationDelete.value = false
  if (!props.organizationId) {
    emit('organization', null)
  }
})

function onLoaded(run: JobRun): void {
  systemRun.value = !run.organizationId
  organizationDelete.value = systemRun.value && run.name.startsWith(ORGANIZATION_DELETE_JOB_PREFIX)
  if (!props.organizationId) {
    emit('organization', run.organizationId)
  }
}
</script>
