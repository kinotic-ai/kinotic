<template>
  <div class="flex flex-col">
    <PageHeader title="Settings" description="Which members and groups of your organization may work with this project and its entity definitions." />

    <Tabs value="organization-access">
      <TabList>
        <Tab value="organization-access">
          <span class="flex items-center gap-2"><LockKeyhole :size="18" :stroke-width="1.75" aria-hidden="true" />Organization access</span>
        </Tab>
      </TabList>
      <TabPanels>
        <TabPanel value="organization-access">
          <AccessPanel class="pt-4" :resource="resource" :tint="TINTS.purple" :application-id="applicationId" :project-id="projectId" />
        </TabPanel>
      </TabPanels>
    </Tabs>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import Tab from 'primevue/tab'
import TabList from 'primevue/tablist'
import TabPanel from 'primevue/tabpanel'
import TabPanels from 'primevue/tabpanels'
import Tabs from 'primevue/tabs'
import { LockKeyhole } from '@lucide/vue'
import { PageHeader, TINTS } from '@kinotic-ai/frontend-common'
import AccessPanel from '@/components/access/AccessPanel.vue'

/** The settings of one project: the organization's access to it, whose grants reach every entity definition inside it. */
const props = defineProps<{
  applicationId: string
  projectId: string
}>()

const resource = computed(() => ({ type: 'project', id: props.projectId }))
</script>
