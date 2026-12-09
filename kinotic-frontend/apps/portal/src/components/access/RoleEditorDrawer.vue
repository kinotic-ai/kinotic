<template>
  <FormDrawer :visible="visible" :title="role?.id ? 'Edit role' : 'New role'"
              :description="applicationId
                  ? 'A role says what its holders may do with each entity and each service. It is granted on a tenant or on the whole application.'
                  : 'A role bundles permissions; a grant of it on a resource gives them there and on everything inside it.'"
              expandable @close="emit('update:visible', false)">
    <form id="role-editor-form" class="@container flex flex-col gap-4" @submit.prevent="submit">
      <DashboardSection :icon="Info" :tint="tint" title="About"
                        :description="applicationId ? 'What the role is called and who may grant it.' : 'What the role is called and the level it is granted at.'">
        <div class="flex flex-col gap-5 p-5">
          <div>
            <label for="role-name" class="mb-2 block text-sm font-medium">Name</label>
            <InputText id="role-name" v-model="name" placeholder="Role name" autocomplete="off" autofocus class="w-full" />
          </div>
          <div>
            <label for="role-description" class="mb-2 flex items-center justify-between text-sm font-medium">
              Description
              <span class="text-xs font-normal text-muted-color">Optional</span>
            </label>
            <Textarea id="role-description" v-model="description" rows="2" auto-resize placeholder="What the role is for" class="w-full" />
          </div>
          <div v-if="applicationId">
            <label class="flex items-center gap-2 text-sm font-medium">
              <Checkbox v-model="tenantAssignable" binary input-id="role-tenant-assignable" />
              Tenant administrators can grant this role
            </label>
            <p class="mt-1.5 text-[0.8125rem] text-muted-color">A customer's administrator grants it to the users of their own tenant, from your application's UI. Leave it off for a role only your organization grants.</p>
          </div>
          <div v-else>
            <label for="role-level" class="mb-2 block text-sm font-medium">Level</label>
            <Select id="role-level" v-model="home" :options="homes" option-label="label" option-value="type" :disabled="!!role?.id" class="w-full" />
            <p class="mt-1.5 text-[0.8125rem] text-muted-color">The role bundles permissions of this level and below, and is granted here or above. It cannot be changed once created.</p>
          </div>
        </div>
      </DashboardSection>

      <DashboardSection v-if="rowOptions.length > 0" :icon="Table" :tint="tint" title="Entities"
                        description="Reading, editing and deleting an entity's rows are each granted on their own. An entity no role names is reached by your microservices alone.">
        <PermissionBrowser v-model="named" :items="entityItems" :everywhere="selected" noun="entity" plural="entities">
          <fieldset class="px-5 py-3">
            <legend class="float-left mb-2 w-full text-xs font-semibold uppercase tracking-wider text-surface-500 dark:text-surface-400">Every entity</legend>
            <div class="clear-both flex flex-wrap gap-x-6 gap-y-2">
              <label v-for="option in rowOptions" :key="option.name" class="flex min-w-32 cursor-pointer items-center gap-2 text-sm text-surface-800 dark:text-surface-100">
                <Checkbox v-model="selected" :value="option.name" />
                {{ option.label }}
              </label>
            </div>
          </fieldset>
        </PermissionBrowser>
      </DashboardSection>

      <DashboardSection v-if="serviceItems.length > 0" :icon="Blocks" :tint="tint" title="Services"
                        description="A service the role does not name is closed to its holders.">
        <PermissionBrowser v-model="services" :items="serviceItems" noun="service" plural="services" />
      </DashboardSection>

      <DashboardSection v-if="groups.length > 0" :icon="applicationId ? UsersRound : ShieldCheck" :tint="tint"
                        :title="applicationId ? 'Tenant administration' : 'Permissions'"
                        :description="applicationId
                            ? 'This role may also manage its holder\'s own tenant. Tick these for a role a customer\'s administrator holds, and leave them off for everyone else. The built-in Tenant Admin role has all of them.'
                            : `${selected.length} selected. Deleting implies editing and editing implies reading.`">
        <fieldset v-for="group in groups" :key="group.type" class="border-t border-surface-100 px-5 py-4 first:border-t-0 dark:border-surface-800">
          <!-- an application's role has the tenant's group alone, which the card's title names -->
          <legend v-if="!applicationId" class="float-left mb-2 w-full text-xs font-semibold uppercase tracking-wider text-surface-500 dark:text-surface-400">{{ group.label }}</legend>
          <div :class="['clear-both grid gap-2 sm:grid-cols-2', applicationId ? '' : '@3xl:grid-cols-3 @5xl:grid-cols-4']">
            <label v-for="option in group.options" :key="option.name" class="flex cursor-pointer items-center gap-2 text-sm text-surface-800 dark:text-surface-100">
              <Checkbox v-model="selected" :value="option.name" />
              {{ applicationId ? tenantLabel(option) : option.label }}
            </label>
          </div>
        </fieldset>
      </DashboardSection>
    </form>

    <template #footer>
      <Button type="button" label="Cancel" severity="secondary" outlined @click="emit('update:visible', false)" />
      <Button type="submit" form="role-editor-form" :label="role?.id ? 'Save role' : 'Create role'" icon="pi pi-check" :loading="saving"
              :disabled="name.trim() === '' || bundlesNothing" />
    </template>
  </FormDrawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import Button from 'primevue/button'
import Checkbox from 'primevue/checkbox'
import Select from 'primevue/select'
import InputText from 'primevue/inputtext'
import Textarea from 'primevue/textarea'
import { useToast } from 'primevue/usetoast'
import type { RoleDefinition } from '@kinotic-ai/management-api'
import { Blocks, Info, ShieldCheck, Table, UsersRound } from '@lucide/vue'
import { DashboardSection, FormDrawer, TINTS, permissionLabel, showErrorToast, splitPermission, typeLabel } from '@kinotic-ai/frontend-common'
import { homeTypes, typesWithin } from '@/util/access'
import { type DefinitionOption, ENTITY_DEFINITION, TENANT, definitionName } from './applicationResources'
import PermissionBrowser, { type PermissionItem } from './PermissionBrowser.vue'
import { roleSourceOf } from './roleSource'

/**
 * Defines a custom role from the catalog, or reshapes one: its name, description and the permissions it
 * bundles, grouped by the resource type each is about. A role of an application says what its holders may do with
 * every entity's rows, with the rows of the entities it names, and with the services it names.
 */
const props = defineProps<{
  visible: boolean
  /** The role to edit, or null for a new one. */
  role: RoleDefinition | null
  /** The catalog: the model names of every permission, by type. */
  catalog: Record<string, string[]>
  /** The roles listed beside it, whose built-in ones give the levels a role may be homed at. */
  roles: RoleDefinition[]
  /** The application the role is of; left out for a role of the organization. */
  applicationId?: string
  /** The application's entity definitions, each of which the role may name. */
  definitions?: DefinitionOption[]
}>()

// a role of an application is homed at the tenant, and the rows' permissions are those of the definition's type
const APPLICATION_ROLE_HOME = TENANT
const ROWS_TYPE = ENTITY_DEFINITION
// what each of a tenant's own permissions lets a customer's administrator do in their tenant
const TENANT_PERMISSION_LABELS: Record<string, string> = {
  can_read_members: 'See the tenant\'s users',
  can_manage_members: 'Invite, disable and remove users',
  can_read_access: 'See users\' roles and the sign-in providers',
  can_manage_access: 'Give and take roles, set up sign-in providers'
}

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
  (e: 'saved', role: RoleDefinition): void
}>()

const toast = useToast()
const name = ref('')
const description = ref('')
const tenantAssignable = ref(false)
const home = ref<string | null>(null)
const selected = ref<string[]>([])
// the permissions held on single definitions, by the definition's id
const named = ref<Record<string, string[]>>({})
// the permissions held on the application's services, by the service's type
const services = ref<Record<string, string[]>>({})
const saving = ref(false)

const tint = computed(() => props.applicationId ? TINTS.blue : TINTS.green)

const homes = computed(() => homeTypes(props.roles).map(type => ({ type, label: typeLabel(type) })))

// the permissions of an entity's rows, which a role of an application holds on every entity or on the ones it names
const rowOptions = computed(() => (props.applicationId ? props.catalog[ROWS_TYPE] ?? [] : [])
    .map(permission => ({ name: permission, label: permissionLabel(splitPermission(permission).permission) })))

// the application's definitions, then any the role names that are not among them, by its id; each offers the rows' permissions
const entityItems = computed<PermissionItem[]>(() => {
  const listed = props.definitions ?? []
  const others = Object.keys(props.role?.definitionPermissions ?? {})
      .filter(id => !listed.some(definition => definition.id === id))
      .map(id => ({ id, name: definitionName(id, listed) }))
  return [...listed, ...others].map(definition => ({ ...definition, options: rowOptions.value }))
})

// the types an application's services declare, each with the permissions of its functions
const serviceItems = computed<PermissionItem[]>(() => (props.applicationId ? Object.keys(props.catalog) : [])
    .filter(isServiceType).sort().map(type => ({ id: type, name: typeLabel(type), options: optionsOf(type) })))

// the permissions of the level and of the types below it, outermost first; for an application's role those of the tenant
const groups = computed(() => {
  let types: string[]
  if (props.applicationId) {
    types = APPLICATION_ROLE_HOME in props.catalog ? [APPLICATION_ROLE_HOME] : []
  } else {
    types = home.value ? typesWithin(home.value, props.roles).filter(type => type in props.catalog) : []
  }
  return types.map(type => ({ type, label: typeLabel(type), options: optionsOf(type) }))
})

// A tenant's permission said as what it lets a customer's administrator do; one a service declared on the tenant keeps its own label
function tenantLabel(option: { name: string, label: string }): string {
  const permission = splitPermission(option.name).permission
  return Object.hasOwn(TENANT_PERMISSION_LABELS, permission) ? TENANT_PERMISSION_LABELS[permission]! : option.label
}

function optionsOf(type: string): { name: string, label: string }[] {
  return (props.catalog[type] ?? []).map(permission => ({ name: permission, label: permissionLabel(splitPermission(permission).permission) }))
}

// in an application's catalog every type but the rows' and the tenant's is one of its services
function isServiceType(type: string): boolean {
  return type !== ROWS_TYPE && type !== APPLICATION_ROLE_HOME
}

// counts the times the drawer opened, so a save that completes after the drawer was closed and opened again
// leaves the editor it did not start open
let opening = 0

watch(() => props.visible, visible => {
  if (visible) {
    opening++
    name.value = props.role?.name ?? ''
    description.value = props.role?.description ?? ''
    tenantAssignable.value = props.role?.tenantAssignable ?? false
    home.value = props.applicationId ? APPLICATION_ROLE_HOME : props.role?.resourceType ?? homes.value[0]?.type ?? null
    // a permission is of the service whose catalog entry lists it; its name alone does not say, since a service
    // may declare a permission that is not a `can_` verb
    const serviceOf = new Map(serviceItems.value.flatMap(item => item.options.map(option => [option.name, item.id] as const)))
    const offered = new Set(Object.values(props.catalog).flat())
    const byService = new Map<string, string[]>()
    const others: string[] = []
    for (const permission of props.role?.permissions ?? []) {
      const service = serviceOf.get(permission)
      if (service !== undefined) {
        byService.set(service, [...byService.get(service) ?? [], permission])
      } else if (!props.applicationId || offered.has(permission)) {
        // an application's role is refused with a permission its catalog no longer offers, as one of a service
        // that removed it, so such a permission is left out and the role can be saved
        others.push(permission)
      }
    }
    selected.value = others
    services.value = Object.fromEntries(byService)
    named.value = Object.fromEntries(Object.entries(props.role?.definitionPermissions ?? {}).map(([id, held]) => [id, [...held]]))
  }
})

// what the role holds on the definitions it names, without what it holds on every entity
const definitionPermissions = computed(() => {
  const ret: Record<string, string[]> = {}
  for (const [id, held] of Object.entries(named.value)) {
    const alone = held.filter(permission => !selected.value.includes(permission))
    if (alone.length > 0) {
      ret[id] = alone
    }
  }
  return ret
})

// everything the role holds but what it holds on single definitions
const permissions = computed(() => [...selected.value, ...Object.values(services.value).flat()])

const bundlesNothing = computed(() => permissions.value.length === 0 && Object.keys(definitionPermissions.value).length === 0)

// a permission from outside the level cannot be saved, so changing the level drops it
watch(home, () => {
  const offered = new Set([...groups.value.flatMap(group => group.options), ...rowOptions.value].map(option => option.name))
  selected.value = selected.value.filter(permission => offered.has(permission))
})

async function submit(): Promise<void> {
  if (name.value.trim() === '' || bundlesNothing.value || home.value === null) {
    return
  }
  const thisOpening = opening
  saving.value = true
  try {
    const saved = await roleSourceOf(props.applicationId).saveRole({
      id: props.role?.id ?? null,
      name: name.value.trim(),
      description: description.value.trim() || null,
      builtIn: false,
      resourceType: home.value,
      grantableOn: [],
      permissions: permissions.value,
      definitionPermissions: definitionPermissions.value,
      tenantAssignable: tenantAssignable.value
    })
    toast.add({ severity: 'success', summary: props.role?.id ? 'Role saved' : 'Role created', life: 4000 })
    emit('saved', saved)
    if (thisOpening === opening) {
      emit('update:visible', false)
    }
  } catch (err) {
    showErrorToast(toast, 'Failed to save role', err, { life: 8000 })
  } finally {
    saving.value = false
  }
}
</script>
