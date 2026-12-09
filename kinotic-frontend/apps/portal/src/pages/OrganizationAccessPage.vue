<template>
  <div class="flex flex-col">
    <PageHeader title="Access" description="Who holds a role on your whole organization, and a check of what anyone may do in it. Access to one application or project is on that application's or project's own Access page." />
    <AccessPanel :resource="{ type: 'organization', id: organizationId }" :tint="TINTS.green" />
  </div>
</template>

<script setup lang="ts">
import { PageHeader, TINTS } from '@kinotic-ai/frontend-common'
import AccessPanel from '@/components/access/AccessPanel.vue'
import { KinoticStates } from '@/states'

/** The Access page of the organization: grants on it reach every application and everything inside them. */
const organizationId = KinoticStates.getUserState().getOrganizationId()
</script>
