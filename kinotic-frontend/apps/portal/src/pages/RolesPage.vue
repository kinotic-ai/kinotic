<template>
  <div class="flex flex-col">
    <PageHeader title="Roles"
                :description="applicationId
                    ? 'A role says what its holders may do with each entity and each service of the application. Give a role to a group on the Groups page, or to one user from the Members page.'
                    : 'A role bundles what its holders may do in your organization. Give a role to a group on the Groups page, or to one member from the Members page.'" />
    <Message v-if="failure !== null" severity="error" :closable="false">{{ errorMessage(failure, 'Failed to load the application\'s entities') }}</Message>
    <RolesList v-else-if="!applicationId || loaded" :application-id="applicationId ?? undefined" :definitions="definitions"
               :tint="applicationId ? TINTS.blue : TINTS.green" />
  </div>
</template>

<script setup lang="ts">
import Message from 'primevue/message'
import { PageHeader, TINTS, errorMessage } from '@kinotic-ai/frontend-common'
import RolesList from '@/components/access/RolesList.vue'
import { useApplicationResources } from '@/components/access/useApplicationResources'

/** The roles of the organization (applicationId null), or of one application's users. */
const props = withDefaults(defineProps<{
  applicationId?: string | null
}>(), {
  applicationId: null
})

// a role of an application names its entity definitions, so the list waits for them, and a role is not edited
// without them
const { definitions, loaded, failure } = useApplicationResources(() => props.applicationId ?? undefined)
</script>
