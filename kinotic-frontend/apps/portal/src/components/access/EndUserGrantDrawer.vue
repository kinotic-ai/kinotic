<template>
  <GrantAccessDrawer :visible="visible"
                     description="Give one of this application's users, machines or groups, or every user of a tenant, a role on the whole application, on one tenant, on one definition's rows, or on those rows in one tenant. A role granted to the default group is one every new user starts with."
                     :tint="TINTS.blue" :tabs="tabs" :roles="roles" :ready="resource !== null" :grant="grant"
                     @update:visible="emit('update:visible', $event)" @granted="emit('granted', $event)">
    <DashboardSection :icon="MapPin" :tint="TINTS.blue" title="Where" description="The whole application, or one of its tenants.">
      <div class="flex flex-col gap-3 p-5">
        <SelectButton v-model="scope" :options="SCOPES" :allow-empty="false" aria-label="Where the role applies" />
        <Select v-if="scope === 'One tenant'" v-model="tenantId" :options="tenants" editable placeholder="Tenant id" class="w-full"
                empty-message="No tenant known yet; type its id" />
      </div>
    </DashboardSection>
    <DashboardSection :icon="Table" :tint="TINTS.blue" title="Which rows" :description="reach">
      <div class="flex flex-col gap-3 p-5">
        <SelectButton v-model="rows" :options="ROWS" :allow-empty="false" aria-label="Which rows the role reaches" />
        <Select v-if="rows === 'One definition'" v-model="definitionId" :options="definitions" option-label="name" option-value="id" filter
                placeholder="Choose a definition" class="w-full" empty-message="No published definition yet" />
      </div>
    </DashboardSection>
  </GrantAccessDrawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Select from 'primevue/select'
import SelectButton from 'primevue/selectbutton'
import { MapPin, Table } from '@lucide/vue'
import { Kinotic } from '@kinotic-ai/core'
import type { Grant, Resource, RoleDefinition, Subject } from '@kinotic-ai/management-api'
import { DashboardSection, TINTS } from '@kinotic-ai/frontend-common'
import { GrantAccessDrawer, type SubjectPickerTab, type SubjectOption } from '@kinotic-ai/frontend-common/management'
import { type DefinitionOption, definitionOf, resourceOf, tenantOf, tenantOption } from './applicationResources'

/**
 * Grants a role in the application's own store to one of its users, machines or groups, or to every user of a
 * tenant, on the application, on one tenant, on one definition's rows in every tenant, or on those rows in one
 * tenant: the subject holds every permission the role bundles on the rows there, a group's member within the
 * member's own tenant.
 */
const props = defineProps<{
  visible: boolean
  applicationId: string
  /** The roles the application's store defines. */
  roles: RoleDefinition[]
  users: SubjectOption[]
  /** Finds the application's users matching a name or an email, for one the list does not hold. */
  searchUsers: (text: string) => Promise<SubjectOption[]>
  machines: SubjectOption[]
  /** The application's groups, the default group every user joins among them. */
  groups: SubjectOption[]
  /** Whether the users, machines and groups are still being read. */
  subjectsLoading: boolean
  /** The tenants known so far, offered in the picker; any other id can be typed. */
  tenants: string[]
  /** The application's published definitions. */
  definitions: DefinitionOption[]
  /** Where the form starts: the resource the page is looking at. */
  initialResource: Resource
}>()

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
  (e: 'granted', grant: Grant): void
}>()

const SCOPES = ['Whole application', 'One tenant']
const ROWS = ['Every definition', 'One definition']

const scope = ref<'Whole application' | 'One tenant'>('Whole application')
const rows = ref<'Every definition' | 'One definition'>('Every definition')
const tenantId = ref<string | null>(null)
const definitionId = ref<string | null>(null)

const tabs = computed<SubjectPickerTab[]>(() => [
  { label: 'User', options: props.users, loading: props.subjectsLoading, search: props.searchUsers, placeholder: 'Name or email of a user', emptyMessage: 'No user matches' },
  { label: 'Machine', options: props.machines, loading: props.subjectsLoading, placeholder: 'Choose a machine', emptyMessage: 'No machines yet' },
  { label: 'Group', options: props.groups, loading: props.subjectsLoading, placeholder: 'Choose a group', emptyMessage: 'No groups yet' },
  { label: 'Tenant', options: props.tenants.map(tenantOption), placeholder: 'Everyone in a tenant', emptyMessage: 'No tenant matches' }
])

/** Whether the form names one tenant's rows of a definition whose rows belong to no tenant, which no grant is made on. */
const outsideTenant = computed(() => scope.value === 'One tenant' && rows.value === 'One definition'
    && props.definitions.some(definition => definition.id === definitionId.value && definition.ofApplication))

/** The resource the grant is made on, or null while the tenant and the definition chosen name none. */
const resource = computed<Resource | null>(() => {
  const tenant = scope.value === 'One tenant' ? tenantId.value?.trim() ?? '' : ''
  const definition = rows.value === 'One definition' ? definitionId.value ?? '' : ''
  const named = (scope.value !== 'One tenant' || tenant.length > 0) && (rows.value !== 'One definition' || definition.length > 0)
  return named && !outsideTenant.value ? resourceOf(props.applicationId, tenant, definition) : null
})

const reach = computed(() => {
  let ret: string
  if (outsideTenant.value) {
    ret = 'These rows belong to the whole application and to no tenant. Choose Whole application above to grant a role on them.'
  } else if (scope.value === 'One tenant') {
    ret = rows.value === 'One definition'
        ? 'The role reaches those rows in that tenant alone.'
        : 'The role reaches the rows of every definition in that tenant, and none that belong to the whole application.'
  } else {
    ret = rows.value === 'One definition'
        ? 'The role reaches those rows in every tenant, including ones created later.'
        : 'The role reaches the rows of every definition in every tenant, including ones created later.'
  }
  return ret
})

watch(() => props.visible, visible => {
  if (visible) {
    const tenant = tenantOf(props.initialResource)
    const definition = definitionOf(props.initialResource)
    scope.value = tenant ? 'One tenant' : 'Whole application'
    tenantId.value = tenant
    rows.value = definition ? 'One definition' : 'Every definition'
    definitionId.value = definition
  }
})

// the drawer enables Grant only once the resource is named
function grant(subject: Subject, roleId: string): Promise<Grant> {
  return Kinotic.applicationAccess.grant(props.applicationId, subject, roleId, resource.value as Resource)
}
</script>
