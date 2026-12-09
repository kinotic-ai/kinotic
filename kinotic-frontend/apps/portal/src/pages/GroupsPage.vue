<template>
  <div class="flex flex-col">
    <PageHeader title="Groups"
                :description="applicationId
                    ? 'Put the application\'s users in groups and give each group its roles. A user holds the roles of every group they are in.'
                    : 'Put your organization\'s members in groups and give each group its roles. A member holds the roles of every group they are in.'" />
    <GroupsList :application-id="applicationId ?? undefined" :tint="applicationId ? TINTS.blue : TINTS.green"
               :resource-label="applicationId ? applicationResourceLabel : undefined" />
  </div>
</template>

<script setup lang="ts">
import type { Resource } from '@kinotic-ai/management-api'
import { PageHeader, TINTS } from '@kinotic-ai/frontend-common'
import GroupsList from '@/components/access/GroupsList.vue'
import { resourceLabel } from '@/components/access/applicationResources'
import { useApplicationResources } from '@/components/access/useApplicationResources'

/** The groups of the organization (applicationId null), or of one application's users. */
const props = withDefaults(defineProps<{
  applicationId?: string | null
}>(), {
  applicationId: null
})

const { definitions } = useApplicationResources(() => props.applicationId ?? undefined)

function applicationResourceLabel(resource: Resource): string {
  return resourceLabel(resource, definitions.value)
}
</script>
