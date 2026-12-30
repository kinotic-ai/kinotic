<template>
  <div class="flex flex-col">
    <PageHeader title="Access" description="Who runs the system: the grants made on it reach every organization and worker node." />

    <NoAccessState v-if="refused" description="No grant you hold reaches the system's access. An administrator of the system can grant you access from this page." />
    <div v-else class="flex flex-col gap-4">
      <Message v-if="error" severity="error" :closable="false">{{ error }}</Message>

      <GrantsTable ref="grantsTable" :load="loadGrants" :roles="roles" :tint="TINTS.ink" :label-of="labelOf" :detail-of="subject => optionOf(subject)?.staff"
                   :add-label="canManageAccess ? 'Grant access' : undefined" :empty-text="subjectFilter ? 'No grants for them yet' : 'No grants yet'"
                   :grant="canManageAccess ? grant : undefined" :revoke="canManageAccess ? revoke : undefined"
                   revoke-consequence="They lose every permission the role gave them on the system." @add="grantDrawerVisible = true">
        <template v-if="subjectFilter" #toolbar>
          <Button label="Show everyone" icon="pi pi-filter-slash" size="small" severity="secondary" outlined
                  v-tooltip.bottom="`Showing the grants of ${labelOf(subjectFilter)}`" @click="clearSubject" />
        </template>
      </GrantsTable>

      <AccessCheckPanel :tint="TINTS.ink"
                        description="Ask whether a system user or a machine holds one of the system's permissions, and which grants give it."
                        :subject-groups="[{ label: 'System users', options: systemUsers, loading: subjectsLoading, search: searchSystemUsers }, { label: 'Machines', options: machines, loading: subjectsLoading }]"
                        subject-placeholder="System user or machine" :permission-options="permissionOptions" :roles="roles"
                        :label-of="labelOf" :initial-subject="subjectFilter ?? undefined"
                        held-without-grant="Held, but no grant on the system accounts for it." no-grant="No grant on the system gives the permission."
                        :explain="explain">
        <template #grant-resource>
          <span class="text-muted-color">on the system</span>
        </template>
      </AccessCheckPanel>

      <GrantAccessDrawer v-model:visible="grantDrawerVisible"
                         description="Give a system user or a machine a role on the system, which reaches every organization and worker node on it."
                         :tint="TINTS.ink" :tabs="grantTabs" :roles="roles" role-hint="The role's permissions reach the system and everything on it."
                         :grant="grant" @granted="grantsTable?.refresh()" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, useTemplateRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import { Kinotic } from '@kinotic-ai/core'
import { type Grant, type RoleDefinition, type Subject, SubjectType } from '@kinotic-ai/management-api'
import { NoAccessState, PageHeader, TINTS, errorMessage, isAuthorizationError, latestOnly, permissionLabel, permissionsOf,
         splitPermission } from '@kinotic-ai/frontend-common'
import { AccessCheckPanel, type CheckedAccess, GrantAccessDrawer, GrantsTable, type SubjectPickerTab } from '@kinotic-ai/frontend-common/management'
import { useSubjects } from '@/components/access/useSubjects'
import { SYSTEM_USER_STATE } from '@/states/SystemUserState'

/**
 * The system's Access page: the grants made on the system, a grant of a role to a system user or a machine,
 * and a check that explains anyone's access. Opened for one subject from the Users or Machines page, it shows
 * that subject's grants alone.
 */
const route = useRoute()
const router = useRouter()
const { systemUsers, machines, loading: subjectsLoading, load: loadSubjects, searchSystemUsers, optionOf, labelOf } = useSubjects()

const roles = ref<RoleDefinition[]>([])
const canManageAccess = ref(false)
const refused = ref(false)
const error = ref<string | null>(null)
const grantDrawerVisible = ref(false)
const grantsTable = useTemplateRef<InstanceType<typeof GrantsTable>>('grantsTable')

/** The subject the page was opened for, from its query, or null for everyone's grants. */
const subjectFilter = computed<Subject | null>(() => {
  const id = route.query.subject
  return typeof id === 'string' && id.length > 0 ? { type: SubjectType.USER, id } : null
})

/** The system's own permissions: what explain answers for, read from the roles that bundle them. */
const permissionOptions = computed(() => permissionsOf(roles.value, 'system')
    .map(name => ({ name, label: permissionLabel(splitPermission(name).permission) })))

const grantTabs = computed<SubjectPickerTab[]>(() => [
  { label: 'System user', options: systemUsers.value, loading: subjectsLoading.value, search: searchSystemUsers, placeholder: 'Name or email of a system user', emptyMessage: 'No system user matches' },
  { label: 'Machine', options: machines.value, loading: subjectsLoading.value, placeholder: 'Choose a machine', emptyMessage: 'No machines yet' }
])

// the page is kept while another is shown, so a load may start while an earlier one is in flight; only the
// latest load's answer, or failure, reaches the page
const startLoad = latestOnly()

watch(() => route.name, name => {
  if (name === 'system-access') {
    grantsTable.value?.refresh()
    load()
  }
}, { immediate: true })
watch(subjectFilter, () => grantsTable.value?.restart())

// what the check and the grant drawer offer, and whether the signed-in system user manages access
async function load(): Promise<void> {
  const isLatest = startLoad()
  error.value = null
  try {
    const [defined, managing] = await Promise.all([
      Kinotic.systemAccess.findRoles(),
      canManageSelf(),
      loadSubjects()
    ])
    if (isLatest()) {
      roles.value = defined
      canManageAccess.value = managing
      refused.value = false
    }
  } catch (err) {
    if (isLatest()) {
      refused.value = isAuthorizationError(err)
      error.value = refused.value ? null : errorMessage(err, 'Failed to load the system\'s access')
    }
  }
}

// the grants made on the system, or those of the subject the page was opened for
async function loadGrants(): Promise<Grant[]> {
  const found = await Kinotic.systemAccess.findGrants()
  return subjectFilter.value ? found.filter(grant => grant.subject.id === subjectFilter.value?.id) : found
}

// whether the signed-in system user may grant and revoke, asked of the system's access service about themself
async function canManageSelf(): Promise<boolean> {
  const systemUserId = SYSTEM_USER_STATE.connectedInfo?.participant?.id
  let ret = false
  if (systemUserId) {
    ret = (await Kinotic.systemAccess.explain({ type: SubjectType.USER, id: systemUserId }, 'can_manage_access')).allowed
  }
  return ret
}

function clearSubject(): void {
  router.replace({ name: 'system-access' })
}

async function explain(subject: Subject, permission: string): Promise<CheckedAccess> {
  const split = splitPermission(permission)
  const explanation = await Kinotic.systemAccess.explain(subject, split.permission)
  return { explanation, asked: `${permissionLabel(split.permission).toLowerCase()} on the system` }
}

function grant(subject: Subject, roleId: string): Promise<Grant> {
  return Kinotic.systemAccess.grant(subject, roleId)
}

function revoke(grant: Grant): Promise<void> {
  return Kinotic.systemAccess.revoke(grant.id)
}
</script>
