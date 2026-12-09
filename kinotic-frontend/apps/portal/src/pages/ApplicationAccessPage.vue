<template>
  <div class="flex flex-col">
    <PageHeader title="Organization members' access" description="Which members and groups of your organization may work with this application and what is inside it. What the application's own users may do is set under Application users: Users, Groups and Roles." />
    <AccessPanel :resource="resource" :tint="TINTS.blue" :application-id="applicationId" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { PageHeader, TINTS } from '@kinotic-ai/frontend-common'
import AccessPanel from '@/components/access/AccessPanel.vue'

/** The access of the organization's members to one application: grants on it reach every project and entity definition inside it. */
const props = defineProps<{
  applicationId: string
}>()

const resource = computed(() => ({ type: 'application', id: props.applicationId }))
</script>
