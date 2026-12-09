<template>
  <div class="flex flex-col">
    <PageHeader title="Check access" description="Ask whether one of the application's users or machines may do something, and see which roles give it." />
    <NoAccessState v-if="refused" description="No grant you hold reaches this application's access. A member who manages the application's access can grant you access from its Access page, under Organization members." />
    <Message v-else-if="error" severity="error" :closable="false">{{ error }}</Message>
    <EndUserAccessCheckPanel v-else-if="ready" :tint="TINTS.blue" :application-id="applicationId" :users="members" :search-users="searchMembers"
                             :machines="machines" :roles="roles" :catalog="catalog" :tenants="tenants" :definitions="definitions" :label-of="labelOf"
                             :initial-resource="{ type: 'application', id: applicationId }" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Message from 'primevue/message'
import { Kinotic } from '@kinotic-ai/core'
import type { RoleDefinition } from '@kinotic-ai/management-api'
import { NoAccessState, PageHeader, TINTS, errorMessage, isAuthorizationError, latestOnly, permissionsOf } from '@kinotic-ai/frontend-common'
import EndUserAccessCheckPanel from '@/components/access/EndUserAccessCheckPanel.vue'
import { useApplicationResources } from '@/components/access/useApplicationResources'
import { useSubjects } from '@/components/access/useSubjects'

/** The check of one application: whether a user or a machine of it holds a permission, and through which grants. */
const props = defineProps<{
  applicationId: string
}>()

const { members, machines, load: loadSubjects, searchMembers, labelOf } = useSubjects(() => props.applicationId)
const { definitions, tenants, loaded: resourcesLoaded, failure: resourcesFailure } = useApplicationResources(() => props.applicationId)

const roles = ref<RoleDefinition[]>([])
const rolesLoaded = ref(false)
const rolesFailure = ref<unknown>(null)

/** The permissions the application's store defines, read from the roles that bundle them. */
const catalog = computed(() => permissionsOf(roles.value))
const ready = computed(() => rolesLoaded.value && resourcesLoaded.value)
const failure = computed(() => rolesFailure.value ?? resourcesFailure.value)
const refused = computed(() => isAuthorizationError(failure.value))
const error = computed(() => failure.value === null ? null : errorMessage(failure.value, 'Failed to load the application\'s access'))

// the page is kept when the header switches the application in place
const startLoad = latestOnly()

watch(() => props.applicationId, async applicationId => {
  const isLatest = startLoad()
  rolesLoaded.value = false
  rolesFailure.value = null
  try {
    const [defined] = await Promise.all([Kinotic.applicationAccess.findRoles(applicationId), loadSubjects()])
    if (isLatest()) {
      roles.value = defined
      rolesLoaded.value = true
    }
  } catch (err) {
    if (isLatest()) {
      rolesFailure.value = err
    }
  }
}, { immediate: true })
</script>
