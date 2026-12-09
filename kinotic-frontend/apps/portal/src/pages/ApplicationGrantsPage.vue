<template>
  <div class="flex flex-col">
    <PageHeader title="All grants"
                description="Every role given in this application and where it applies: to a user, a machine, a group or everyone in a tenant, on the whole application, one tenant or one definition's rows. A user's and a group's roles are easier to set on the Members and Groups pages; a role for a whole tenant or a machine is given here.">
      <template #eyebrow>
        <RouterLink :to="{ name: 'application-members', params: { applicationId } }" class="hover:text-surface-950 dark:hover:text-surface-0">Members</RouterLink>
      </template>
    </PageHeader>

    <NoAccessState v-if="refused" description="No grant you hold reaches this application's access. A member who manages the application's access can grant you access from the Organization access tab of its Settings." />
    <div v-else class="flex flex-col gap-4">
      <Message v-if="error" severity="error" :closable="false">{{ error }}</Message>

      <DashboardSection :icon="KeyRound" :tint="TINTS.blue" :title="whereTitle" :count="loading ? undefined : grants.length" :description="whereDescription">
        <template #actions>
          <Select v-model="where" :options="whereOptions" option-label="label" option-value="id" editable size="small"
                  placeholder="Whole application or a tenant id" class="w-64" />
          <Select v-model="definition" :options="definitionOptions" option-label="label" option-value="id" size="small"
                  placeholder="Every definition or one" class="w-56" />
          <Button v-if="canManageAccess" label="Grant access" icon="pi pi-plus" size="small" @click="grantDrawerVisible = true" />
        </template>
        <div v-if="loading" class="flex flex-col gap-2 p-5">
          <Skeleton v-for="n in 2" :key="n" height="2.5rem" />
        </div>
        <EmptyChartCharacter v-else-if="grants.length === 0" class="py-6" title="No grants here yet"
                             :hint="canManageAccess ? 'Grant a user, a machine, a group or everyone in a tenant a role to let them read or write the application\'s data here.' : 'Access to the application\'s data comes from grants made here.'" />
        <GrantsTable v-else :grants="grants" :roles="roles" :label-of="labelOf" :detail-of="detailOf" where-header="Where"
                     :revoke="canManageAccess ? revoke : undefined" :revoke-where="grant => `on ${resourceLabel(grant.resource, definitions)}`"
                     revoke-consequence="They keep whatever other grants reach them." @revoked="onRevoked">
          <template #where="{ grant }">
            <TableChip :icon="MapPin">{{ resourceLabel(grant.resource, definitions) }}</TableChip>
          </template>
        </GrantsTable>
      </DashboardSection>

      <EndUserGrantDrawer v-model:visible="grantDrawerVisible" :application-id="applicationId" :roles="roles" :users="members" :search-users="searchMembers" :machines="machines"
                          :groups="groups" :tenants="tenants" :definitions="definitions" :initial-resource="resource" @granted="onGranted" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Select from 'primevue/select'
import Skeleton from 'primevue/skeleton'
import { KeyRound, MapPin } from '@lucide/vue'
import { Kinotic } from '@kinotic-ai/core'
import { type Grant, type Resource, type RoleDefinition, type Subject, SubjectType } from '@kinotic-ai/management-api'
import { DashboardSection, EmptyChartCharacter, NoAccessState, PageHeader, TINTS, TableChip,
         errorMessage, isAuthorizationError, latestOnly } from '@kinotic-ai/frontend-common'
import { GrantsTable } from '@kinotic-ai/frontend-common/management'
import EndUserGrantDrawer from '@/components/access/EndUserGrantDrawer.vue'
import { EVERY_DEFINITION, WHOLE_APPLICATION, definitionChoices, grantsDescription, isWholeApplication,
         resourceLabel, resourceOf, reaches, tenantOf, tenantOption, whereChoices } from '@/components/access/applicationResources'
import { useApplicationResources } from '@/components/access/useApplicationResources'
import { useSubjects } from '@/components/access/useSubjects'
import { useManagesAccess } from '@/composables/useAccess'

/**
 * Every grant of one application's own store: the grants that reach the whole application, one tenant, one
 * definition's rows in every tenant or those rows in one tenant, and a grant of a role to one of the
 * application's users, machines or groups or to every user of a tenant, on any of them.
 */
const props = defineProps<{
  applicationId: string
}>()

const { members, machines, groups, load: loadSubjects, searchMembers, labelOf: identityLabelOf } = useSubjects(() => props.applicationId)
const { definitions, tenants: tenantRecords, failure: resourcesFailure } = useApplicationResources(() => props.applicationId)
const canManageAccess = useManagesAccess(() => props.applicationId)

/** The name of a grant's subject: a user, a machine or a group as the pickers name it, a tenant as everyone in it. */
const labelOf = computed(() => (subject: Subject) =>
    subject.type === SubjectType.TENANT ? tenantOption(subject.id).label : identityLabelOf.value(subject))

const grants = ref<Grant[]>([])
const roles = ref<RoleDefinition[]>([])
const loading = ref(true)
// Each load keeps its own failure, so a load of the grants alone neither clears nor hides what the load of the
// roles and the subjects reported: the page is refused when any was, and otherwise shows the first failure
const contextFailure = ref<unknown>(null)
const grantsFailure = ref<unknown>(null)
const grantDrawerVisible = ref(false)
const where = ref<string>(WHOLE_APPLICATION)
const definition = ref<string>(EVERY_DEFINITION)

const failures = computed(() => [contextFailure.value, resourcesFailure.value, grantsFailure.value].filter(failure => failure !== null))
const refused = computed(() => failures.value.some(isAuthorizationError))
const error = computed(() => {
  const other = failures.value.find(failure => !isAuthorizationError(failure))
  return other === undefined ? null : errorMessage(other, 'Failed to load the application\'s grants')
})

/** The resource the page is looking at: the whole application, the tenant typed or picked, the definition picked, or both. */
const resource = computed<Resource>(() => resourceOf(props.applicationId, where.value.trim(), definition.value))

const whereTitle = computed(() => isWholeApplication(resource.value)
    ? 'Grants on the whole application'
    : `Grants reaching ${resourceLabel(resource.value, definitions.value)}`)
const whereDescription = computed(() => grantsDescription(resource.value))

/** The tenants known so far: those the application's administrators created and those a grant was made on. */
const tenants = computed(() => {
  const ids = new Set<string>(tenantRecords.value)
  for (const grant of grants.value) {
    const tenant = tenantOf(grant.resource)
    if (tenant) {
      ids.add(tenant)
    }
  }
  return [...ids].sort()
})

const whereOptions = computed(() => whereChoices(tenants.value))
const definitionOptions = computed(() => definitionChoices(definitions.value))

// The page is kept when the header switches the application in place, and the tenant picker is editable, so a
// keystroke starts a load of the grants while an earlier one is in flight; only the latest load's answer, or
// failure, reaches the page. The roles and the subjects are read apart from the grants, so a keystroke reads the
// grants alone
const startContextLoad = latestOnly()
const startGrantsLoad = latestOnly()

// the pickers name a tenant and a definition of the application the page showed, which the next one does not have;
// declared first, so the grants load once, for the reset resource
watch(() => props.applicationId, () => {
  where.value = WHOLE_APPLICATION
  definition.value = EVERY_DEFINITION
})
watch(() => props.applicationId, loadContext, { immediate: true })
watch(() => [props.applicationId, resource.value.type, resource.value.id], loadGrants, { immediate: true })

async function loadContext(): Promise<void> {
  const isLatest = startContextLoad()
  contextFailure.value = null
  try {
    const [defined] = await Promise.all([Kinotic.applicationAccess.findRoles(props.applicationId), loadSubjects()])
    if (isLatest()) {
      roles.value = defined
    }
  } catch (err) {
    if (isLatest()) {
      contextFailure.value = err
    }
  }
}

async function loadGrants(): Promise<void> {
  const isLatest = startGrantsLoad()
  loading.value = true
  grantsFailure.value = null
  try {
    const found = await Kinotic.applicationAccess.findGrants(props.applicationId, resource.value)
    if (!isLatest()) {
      return
    }
    grants.value = found
  } catch (err) {
    if (!isLatest()) {
      return
    }
    grantsFailure.value = err
  } finally {
    if (isLatest()) {
      loading.value = false
    }
  }
}

// what a grant row says its subject is; a machine is a user subject to the store, so the row says which of the two it is
function detailOf(subject: Subject): string {
  let ret: string
  if (subject.type === SubjectType.TENANT) {
    ret = tenantOption(subject.id).detail ?? ''
  } else if (subject.type === SubjectType.GROUP) {
    ret = 'Group'
  } else {
    ret = machines.value.some(option => option.subject.id === subject.id) ? 'Machine' : 'User'
  }
  return ret
}

function onGranted(grant: Grant): void {
  if (reaches(grant.resource, resource.value)) {
    grants.value = [...grants.value, grant]
  }
}

function revoke(grant: Grant): Promise<void> {
  return Kinotic.applicationAccess.revoke(props.applicationId, grant.resource, grant.id)
}

function onRevoked(grant: Grant): void {
  grants.value = grants.value.filter(other => other.id !== grant.id)
}
</script>
