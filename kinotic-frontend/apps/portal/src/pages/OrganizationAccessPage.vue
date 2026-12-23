<template>
  <div class="flex flex-col">
    <PageHeader title="Access" description="Which members and groups of your organization hold a role on the whole organization, and a check of what a member or a group may do in it. A role on one application or project alone is given in that application's or project's Settings, on the Organization access tab." />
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
