<template>
  <div class="flex flex-col">
    <PageHeader title="Members" :description="membersDescription">
      <template v-if="props.applicationId !== null" #actions>
        <Button label="All grants" icon="pi pi-list" size="small" severity="secondary" text
                v-tooltip.bottom="'Every grant in the application, including a role for a whole tenant or a machine'"
                @click="router.push({ name: 'application-grants', params: { applicationId: props.applicationId } })" />
      </template>
    </PageHeader>

    <Tabs lazy :value="activeTab" @update:value="selectTab">
      <!-- the organization's members are its only tab, so the page shows them with no tab bar -->
      <TabList v-if="props.applicationId !== null">
        <Tab value="users">
          <span class="flex items-center gap-2"><Users :size="18" :stroke-width="1.75" aria-hidden="true" />Users</span>
        </Tab>
        <Tab value="machines">
          <span class="flex items-center gap-2"><Server :size="18" :stroke-width="1.75" aria-hidden="true" />Machines</span>
        </Tab>
      </TabList>
      <TabPanels>
        <TabPanel value="users">
          <CrudTable
            ref="crudTable"
            :headers="headers"
            :data-source="dataSource"
            :search="tableSearch"
            :create-new-button-text="addLabel"
            empty-state-text="No members yet"
            :row-actions="rowActions"
            :selected-id="highlightedMember?.id"
            @update:search="tableSearch = $event"
            @row-hover="row => hoverMember(row as MemberRow)"
            @on-row-click="row => openMember(row as MemberRow)"
            @add-item="openMemberForm"
          >
            <template #item.displayName="{ item }">
              {{ item.displayName || '—' }}
            </template>

            <template #item.status="{ item }">
              <Tag :value="item.status" :severity="statusSeverity(item.status)" />
            </template>

            <template #item.created="{ item }">
              <TimePill :date="item.created" />
            </template>

          </CrudTable>
        </TabPanel>
        <TabPanel v-if="props.applicationId !== null" value="machines">
          <MachinesTable :machines="machines" :tint="TINTS.blue">
            <template #create-hint>
              A machine connects to this application's API with the Kinotic client, using the
              client id and secret shown after creation.
            </template>
          </MachinesTable>
        </TabPanel>
      </TabPanels>
    </Tabs>

    <!-- The picked person opens beside the list; the arrows step through the rows the table shows -->
    <SteppingDrawer v-model:visible="drawerVisible" :position="position" :total="shownMembers.length" @step="stepMember">
      <template #title>
        <span v-if="selectedMember" class="truncate text-sm font-medium text-surface-950 dark:text-surface-0">{{ selectedMember.displayName || selectedMember.email }}</span>
      </template>
      <template v-if="selectedMember">
        <MemberDetail :member="selectedMember" :tint="memberTint" :index="position - 1">
          <template v-if="managesAccess" #actions>
            <Button label="Edit access" icon="pi pi-pencil" severity="secondary" outlined class="shrink-0" @click="editingAccess = selectedMember" />
          </template>
        </MemberDetail>
        <!-- the key reads the access again once its editor closes -->
        <PersonAccessPanel :key="accessVersion" class="mt-4" form-id="member-access" :user-id="selectedMember.id" :application-id="props.applicationId ?? undefined"
                           :tint="memberTint" :resource-label="accessResourceLabel" disabled />
      </template>
    </SteppingDrawer>

    <FormDrawer :visible="editingAccess !== null" title="Edit access"
                :description="`The groups ${editingAccess?.displayName || editingAccess?.email} is in and the roles given to them directly.`"
                @close="closeAccessEditor">
      <PersonAccessPanel v-if="editingAccess" ref="accessForm" form-id="member-access-form" :user-id="editingAccess.id"
                         :application-id="props.applicationId ?? undefined" :tint="memberTint" :resource-label="accessResourceLabel"
                         @saved="closeAccessEditor" />
      <template #footer>
        <Button type="button" label="Cancel" severity="secondary" outlined @click="closeAccessEditor" />
        <Button type="submit" form="member-access-form" label="Save access" icon="pi pi-check" :loading="accessForm?.saving" :disabled="!accessForm?.canSave" />
      </template>
    </FormDrawer>

    <FormDrawer :visible="memberFormVisible" :title="addLabel" :description="addDescription" @close="memberFormVisible = false">
      <form id="member-form" @submit.prevent="submitMember">
        <div class="flex flex-col gap-5">
          <div>
            <label for="member-email" class="mb-2 block text-sm font-medium">Email</label>
            <IconField>
              <InputIcon><Mail :size="16" :stroke-width="1.75" aria-hidden="true" /></InputIcon>
              <InputText id="member-email" v-model="memberEmail" type="email" placeholder="person@example.com" autocomplete="off" autofocus class="w-full" />
            </IconField>
            <p class="mt-1.5 text-[0.8125rem] text-muted-color">Use the address they'll sign in with.</p>
          </div>
          <div>
            <label for="member-name" class="mb-2 flex items-center justify-between text-sm font-medium">
              Display name
              <span class="text-xs font-normal text-muted-color">Optional</span>
            </label>
            <IconField>
              <InputIcon><UserRound :size="16" :stroke-width="1.75" aria-hidden="true" /></InputIcon>
              <InputText id="member-name" v-model="memberDisplayName" placeholder="Their name" autocomplete="off" class="w-full" />
            </IconField>
          </div>
          <!-- the system gives each user of an application a tenant of its own, so a tenant is chosen only where its administrators manage them -->
          <div v-if="tenantsRequired">
            <label for="member-tenant" class="mb-2 block text-sm font-medium">Tenant</label>
            <AutoComplete input-id="member-tenant" v-model="memberTenant" :suggestions="tenantSuggestions" option-label="label"
                          placeholder="Search the application's tenants" dropdown force-selection fluid
                          empty-search-message="No tenant matches" @complete="searchTenants($event.query)" />
            <p class="mt-1.5 text-[0.8125rem] text-muted-color">The tenant they join.</p>
          </div>
          <p v-if="!tenancyKnown" class="text-[0.8125rem] text-red-600 dark:text-red-400">
            The application could not be loaded, so its tenants are unknown. Close this form and open it again to retry.
          </p>
          <!-- The person is added outright; the email only decides how they first sign in -->
          <div class="flex items-start gap-3 rounded-xl border border-surface-200 bg-surface-0 px-4 py-3.5 dark:border-surface-700 dark:bg-surface-900">
            <ToggleSwitch inputId="member-send-invitation" v-model="sendInvitation" class="mt-0.5 shrink-0" />
            <div class="flex flex-col gap-1">
              <label for="member-send-invitation" class="text-sm font-medium text-surface-950 dark:text-surface-0">Send an invitation email</label>
              <p class="text-[0.8125rem] text-muted-color">{{ invitationHelp }}</p>
            </div>
          </div>
          <div v-if="sendInvitation || applicationId === null"
               class="rounded-xl border border-surface-200 bg-surface-0 px-4 pt-3.5 pb-1 dark:border-surface-700 dark:bg-surface-900">
            <p class="mb-2.5 text-sm font-semibold text-surface-950 dark:text-surface-0">{{ sendInvitation ? 'They can accept by' : 'They can sign in by' }}</p>
            <ul v-if="signInMethods.length > 0">
              <li v-for="method in signInMethods" :key="method.name"
                  class="flex items-center gap-3 border-t border-surface-100 py-2.5 dark:border-surface-800">
                <img v-if="method.logo" :src="method.logo" alt="" class="h-5 w-5 shrink-0" />
                <component :is="method.icon" v-else :size="20" :stroke-width="1.75" class="shrink-0 text-surface-600 dark:text-surface-300" aria-hidden="true" />
                <span class="flex-1 text-sm text-surface-800 dark:text-surface-100">{{ method.name }}</span>
                <Check :size="16" :stroke-width="2" class="shrink-0 text-emerald-500" aria-hidden="true" />
              </li>
            </ul>
            <p v-else class="border-t border-surface-100 pt-2.5 pb-3 text-[0.8125rem] text-muted-color dark:border-surface-800">{{ noSignInMethodHelp }}</p>
          </div>
        </div>
      </form>

      <template #footer>
        <Button type="button" label="Cancel" severity="secondary" outlined @click="memberFormVisible = false" />
        <Button type="submit" form="member-form" :label="addLabel" icon="pi pi-user-plus" :loading="saving"
                :disabled="memberEmail.trim() === '' || !tenancyKnown || (tenantsRequired && memberTenant === null) || unreachable" />
      </template>
    </FormDrawer>

    <Dialog :visible="invitationLink !== null" modal header="Send this invitation link" :style="{ width: '34rem' }"
            @update:visible="visible => { if (!visible) invitationLink = null }">
      <div v-if="invitationLink" class="flex flex-col gap-4">
        <p class="text-sm text-surface-700 dark:text-surface-200">
          This demonstration server can't send email, so no invitation reached {{ invitationLink.email }}.
          Send them this link to accept the invitation, or open it yourself to try it.
        </p>
        <CopyableUrl label="Invitation link" :url="invitationLink.url" />
      </div>
      <template #footer>
        <Button type="button" label="Done" @click="invitationLink = null" />
      </template>
    </Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, onMounted, ref, useTemplateRef, type Component } from 'vue'
import { useRouter } from 'vue-router'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import IconField from 'primevue/iconfield'
import InputIcon from 'primevue/inputicon'
import AutoComplete from 'primevue/autocomplete'
import InputText from 'primevue/inputtext'
import Tab from 'primevue/tab'
import TabList from 'primevue/tablist'
import TabPanel from 'primevue/tabpanel'
import TabPanels from 'primevue/tabpanels'
import Tabs from 'primevue/tabs'
import Tag from 'primevue/tag'
import ToggleSwitch from 'primevue/toggleswitch'
import type { MenuItem } from 'primevue/menuitem'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import { Check, Globe, KeyRound, Mail, Server, ShieldCheck, UserRound, Users } from '@lucide/vue'

import {
  FunctionalIterablePage,
  Kinotic,
  Pageable,
  type IterablePage,
  type Page
} from '@kinotic-ai/core'
import { OidcProviderType, TenantManagement, type ApplicationParticipantIdentity, type OrganizationParticipantIdentity, type Resource } from '@kinotic-ai/management-api'

import { CrudTable, FormDrawer, MemberDetail, SteppingDrawer, TINTS, useSteppingDrawer,
         type MemberSummary } from '@kinotic-ai/frontend-common'
import { PageHeader, TimePill } from '@kinotic-ai/frontend-common'
import { statusSeverity, useCrudTablePage } from '@kinotic-ai/frontend-common'
import type { CrudHeader } from '@kinotic-ai/frontend-common'
import type { DescriptiveIdentifiable } from '@kinotic-ai/frontend-common'
import { CopyableUrl, MachinesTable, type MachineOperations } from '@kinotic-ai/frontend-common/management'
import PersonAccessPanel from '@/components/access/PersonAccessPanel.vue'
import { resourceLabel } from '@/components/access/applicationResources'
import { useManagesAccess } from '@/composables/useAccess'
import { useQueryTab } from '@/composables/useQueryTab'
import { KinoticStates } from '@/states'
import { findLoginProviders, type LoginProvider } from '@/pages/login/organizationLogin'
import { APPLICATION_STATE } from '@/states/IApplicationState'
import { PROVIDER_LOGOS } from '@kinotic-ai/frontend-common'
import { showErrorToast } from '@kinotic-ai/frontend-common'

/** One table row: a member, or an application's user, pending while nobody has signed in as them yet. */
interface MemberRow extends MemberSummary {
  enabled?: boolean
  pending?: boolean
}

/** How many of the application's tenants the tenant search suggests at a time. */
const TENANT_SUGGESTIONS = 20

/** One choice of the tenant an application's new user joins. */
interface TenantOption {
  label: string
  value: string
}

/**
 * Members of the organization (applicationId null) or of one application. A person is pending until they first
 * sign in, whether or not they were sent an invitation. An application's members are its users and its machines,
 * the callers that connect to its API with a client id and secret, each on a tab of their own.
 */
const props = withDefaults(defineProps<{
  applicationId?: string | null
}>(), {
  applicationId: null,
})

const headers: CrudHeader[] = [
  { field: 'email', header: 'Email', sortable: false, width: '30%' },
  { field: 'displayName', header: 'Name', sortable: false, width: '22%', optional: true },
  { field: 'status', header: 'Status', sortable: false, width: '14%' },
  { field: 'created', header: 'Joined', sortable: false, width: '18%', optional: true }
]

/** One way an invitee can accept, with the provider's logo or, for the rest, an icon. */
interface SignInMethod {
  name: string
  logo?: string
  icon?: Component
}

const memberFormVisible = ref(false)
const memberEmail = ref('')
const memberDisplayName = ref('')
const sendInvitation = ref(true)
// The link of an invitation no email delivers, shown for the inviter to send on
const invitationLink = ref<{ email: string, url: string } | null>(null)
const memberTenant = ref<TenantOption | null>(null)
const saving = ref(false)
// what the organization's login offers, every one of which accepts an invitation
const loginProviders = ref<LoginProvider[]>([])
// the ids of the organization's own configurations, the only providers whose first sign-in admits a member with no invitation
const ownConfigurationIds = ref<Set<string>>(new Set())
// whether the application's administrators manage its tenants, so each new user joins one of them; known at once
// for the organization's page, and once the application has loaded for an application's
const tenantsRequired = ref(false)
const tenancyKnown = ref(props.applicationId === null)
const tenantSuggestions = ref<TenantOption[]>([])

const router = useRouter()

// only an application has machines beside its users
const TABS = props.applicationId !== null ? ['users', 'machines'] as const : ['users'] as const
const activeTab = useQueryTab<typeof TABS[number]>(TABS)

function selectTab(value: string | number): void {
  activeTab.value = TABS.find(tab => tab === value) ?? 'users'
}

// Each call reads applicationId when it runs, so the table follows a switch to another application
const machines: MachineOperations = {
  findMachines: pageable => Kinotic.machines.findMachines(props.applicationId ?? '', pageable),
  createMachine: displayName => Kinotic.machines.createMachine(displayName, props.applicationId ?? ''),
  rotateSecret: machineId => Kinotic.machines.rotateSecret(machineId),
  setMachineEnabled: (machineId, enabled) => Kinotic.machines.setMachineEnabled(machineId, enabled),
  removeMachine: machineId => Kinotic.machines.removeMachine(machineId)
}

// a definition a role was granted on is named by the last part of its id
function applicationResourceLabel(resource: Resource): string {
  return resourceLabel(resource, [])
}
// how a person's access names a resource: an application's by its own names, the organization's by type and id
const accessResourceLabel = computed(() => props.applicationId !== null ? applicationResourceLabel : undefined)
const managesAccess = useManagesAccess(() => props.applicationId ?? undefined)
// the person whose access the editor changes, or null while the editor is closed
const editingAccess = ref<MemberRow | null>(null)
const accessForm = useTemplateRef<InstanceType<typeof PersonAccessPanel>>('accessForm')
// counts the times the access editor closed, each of which has the open person's access read again
const accessVersion = ref(0)

function closeAccessEditor(): void {
  editingAccess.value = null
  accessVersion.value++
}
const toast = useToast()
const confirm = useConfirm()
const userState = KinoticStates.getUserState()

const {tableSearch, dataSource, refreshTable, run, shownRows, removeRow } = useCrudTablePage(load)

// An organization's members sit in its green; an application's users in the application's blue
const memberTint = computed(() => props.applicationId !== null ? TINTS.blue : TINTS.green)
const shownMembers = computed(() => shownRows.value as MemberRow[])
const { selected: selectedMember, visible: drawerVisible, position, open: openMember, step: stepMember,
        highlighted: highlightedMember, hover: hoverMember } = useSteppingDrawer(shownMembers, member => member.id)


const addLabel = computed<string>(() => props.applicationId !== null ? 'Add user' : 'Add member')

const membersDescription = computed<string>(() => {
  return props.applicationId !== null
      ? 'The application\'s users, who sign in to it, including people who have not signed in yet, and the machines that connect to its API.'
      : 'Everyone in your organization, including people who have not signed in yet.'
})

const addDescription = computed<string>(() => {
  return props.applicationId !== null
      ? 'Add a person to this application. They are pending until they first sign in.'
      : 'Add a person to your organization. They are pending until they first sign in.'
})

const invitationHelp = computed<string>(() => {
  let ret: string
  if (sendInvitation.value) {
    ret = 'They accept it to sign in for the first time, with one of the sign-in methods below.'
  } else if (props.applicationId !== null) {
    ret = 'They sign in to the application through one of its sign-in providers, which admits them the first time.'
  } else {
    ret = 'They sign in through one of your organization\'s own sign-in providers, which admits them the first time.'
  }
  return ret
})

// The ways the new person can first sign in, one row each in the add form
const signInMethods = computed<SignInMethod[]>(() => {
  let ret: SignInMethod[]
  if (props.applicationId !== null) {
    ret = [{ name: 'Setting a password, where the application takes one', icon: markRaw(KeyRound) },
           { name: 'Signing in to the application with one of its providers', icon: markRaw(ShieldCheck) }]
  } else {
    ret = loginProviders.value.filter(provider => sendInvitation.value || ownConfigurationIds.value.has(provider.id))
                              .map(loginMethod)
  }
  return ret
})

// without an invitation, a member the organization's own providers cannot admit has no way in, which the server refuses
const unreachable = computed(() => props.applicationId === null && !sendInvitation.value && signInMethods.value.length === 0)

const noSignInMethodHelp = computed<string>(() => sendInvitation.value
    ? 'Your organization\'s login offers no way to sign in yet. Add a sign-in provider in Organization settings first.'
    : 'Your organization has no sign-in provider of its own, so a new member needs an invitation to sign in.')

onMounted(async () => {
  if (props.applicationId !== null) {
    await loadTenancy(props.applicationId)
  } else {
    await loadLoginProviders()
  }
})

async function loadLoginProviders() {
  try {
    const [offered, owned] = await Promise.all([
      findLoginProviders(userState.getOrganizationId()),
      Kinotic.ownedOidcConfigurations.findAll(Pageable.create(0, 1000))
    ])
    loginProviders.value = offered
    ownConfigurationIds.value = new Set((owned.content ?? []).map(configuration => configuration.id ?? ''))
  } catch (err) {
    showErrorToast(toast, 'Failed to load your organization\'s sign-in providers', err)
  }
}

// opening the add form tries again after a failure, so a passing error does not keep the form disabled
async function loadTenancy(applicationId: string) {
  try {
    const current = APPLICATION_STATE.currentApplication
    const application = current?.id === applicationId ? current : await Kinotic.applications.findById(applicationId)
    if (application) {
      tenantsRequired.value = application.tenantManagement !== TenantManagement.SYSTEM
      tenancyKnown.value = true
    } else {
      toast.add({ severity: 'error', summary: 'Error', detail: `There is no application ${applicationId}`, life: 8000 })
    }
  } catch (err) {
    showErrorToast(toast, 'Failed to load the application', err)
  }
}

// The application's tenants whose name or id starts with what was typed, a page at a time from the server
async function searchTenants(query: string) {
  const applicationId = props.applicationId
  if (applicationId === null) {
    return
  }
  try {
    const page = await Kinotic.tenants.findForApplicationByPrefix(applicationId, query.trim(), Pageable.create(0, TENANT_SUGGESTIONS))
    tenantSuggestions.value = (page.content ?? []).flatMap(tenant => tenant.id ? [{ label: tenant.name || tenant.id, value: tenant.id }] : [])
  } catch (err) {
    tenantSuggestions.value = []
    showErrorToast(toast, 'Failed to search the application\'s tenants', err)
  }
}

async function load(pageable: Pageable, searchText: string | null): Promise<IterablePage<DescriptiveIdentifiable>> {
  const page: Page<DescriptiveIdentifiable> = await loadMembers(pageable, searchText)
  return new FunctionalIterablePage(pageable, page, (next: Pageable) => load(next, searchText))
}

async function loadMembers(pageable: Pageable, searchText: string | null): Promise<Page<MemberRow>> {
  const applicationId = props.applicationId
  let ret: Page<MemberRow>
  if (applicationId === null) {
    const page = searchText
      ? await Kinotic.members.searchMembers(searchText, pageable)
      : await Kinotic.members.findMembers(pageable)
    ret = { ...page, content: (page.content ?? []).map(member => toMemberRow(member)) }
  } else {
    const page = searchText
      ? await Kinotic.members.searchApplicationUsers(searchText, applicationId, pageable)
      : await Kinotic.members.findApplicationUsers(applicationId, pageable)
    ret = { ...page, content: (page.content ?? []).map(user => toApplicationUserRow(user)) }
  }
  return ret
}

function toMemberRow(member: OrganizationParticipantIdentity): MemberRow {
  return {
    id: member.id ?? '',
    email: member.email,
    displayName: member.displayName,
    status: member.pending ? 'Pending' : member.enabled ? 'Active' : 'Disabled',
    created: member.created,
    enabled: member.enabled,
    pending: member.pending
  }
}

function toApplicationUserRow(user: ApplicationParticipantIdentity): MemberRow {
  return {
    id: user.id ?? '',
    email: user.email,
    displayName: user.displayName,
    status: user.pending ? 'Pending' : user.enabled ? 'Active' : 'Disabled',
    created: user.created,
    enabled: user.enabled,
    pending: user.pending
  }
}

/** The server rejects self-disable/remove; hiding the buttons mirrors that rule. */
function isSelf(item: MemberRow): boolean {
  return item.id === userState.connectedInfo?.participant?.id
}

function loginMethod(provider: LoginProvider): SignInMethod {
  let ret: SignInMethod
  if (provider.type === 'PASSWORD') {
    ret = { name: 'Setting a password', icon: markRaw(KeyRound) }
  } else {
    const logo = PROVIDER_LOGOS[provider.provider as OidcProviderType]
    const name = `Signing in with ${provider.name}`
    ret = logo ? { name, logo } : { name, icon: markRaw(Globe) }
  }
  return ret
}

function openMemberForm() {
  memberEmail.value = ''
  memberDisplayName.value = ''
  memberTenant.value = null
  sendInvitation.value = true
  memberFormVisible.value = true
  if (props.applicationId !== null && !tenancyKnown.value) {
    void loadTenancy(props.applicationId)
  }
}

async function submitMember() {
  const email = memberEmail.value.trim()
  if (!email || !email.includes('@')) {
    toast.add({ severity: 'error', summary: 'Error', detail: 'Please enter a valid email address', life: 5000 })
    return
  }
  saving.value = true
  try {
    const displayName = memberDisplayName.value.trim() || null
    let detail: string
    if (props.applicationId !== null) {
      await Kinotic.members.addApplicationUser({
        email,
        displayName,
        applicationId: props.applicationId,
        tenantId: memberTenant.value?.value ?? null,
        sendInvitation: sendInvitation.value
      })
      detail = sendInvitation.value
          ? `Added ${email} and emailed an invitation`
          : `Added ${email}; they sign in through one of the application's providers`
    } else {
      await Kinotic.members.addOrganizationUser(email, displayName, sendInvitation.value)
      detail = sendInvitation.value
          ? `Added ${email} and emailed an invitation`
          : `Added ${email}; they sign in through your organization's provider`
    }
    if (!sendInvitation.value || !(await showInvitationLink(email))) {
      toast.add({ severity: 'success', summary: props.applicationId !== null ? 'User added' : 'Member added', detail, life: 6000 })
    }
    memberFormVisible.value = false
    // A leftover filter would hide the new Pending row; clearing it reloads the
    // table through CrudTable's search-prop watch, so refresh only when empty.
    if (tableSearch.value) {
      tableSearch.value = ''
    } else {
      refreshTable()
    }
  } catch (err) {
    showErrorToast(toast, props.applicationId !== null ? 'Failed to add user' : 'Failed to add member', err, { life: 8000 })
  } finally {
    saving.value = false
  }
}

function sendInvitationTo(item: MemberRow) {
  run(async () => {
    await Kinotic.members.sendInvitation(item.email, props.applicationId)
    await showInvitationLink(item.email)
  }, 'Invitation sent', 'Failed to send invitation')
}

// A server that shows links in the UI in place of email returns the invitation's link; shows it and resolves true when it
// did. The invitation is made by then, so a failed lookup resolves false rather than reporting the invitation failed
async function showInvitationLink(email: string): Promise<boolean> {
  let url: string | null = null
  try {
    url = await Kinotic.members.findInvitationLink(email, props.applicationId)
  } catch {
    // the invitation stands; its link is found again by sending the invitation again
  }
  if (url) {
    invitationLink.value = { email, url }
  }
  return Boolean(url)
}

function rowActions(item: MemberRow): MenuItem[] {
  if (isSelf(item)) {
    return []
  }
  const editAccess: MenuItem[] = managesAccess.value
      ? [{ label: 'Edit access', icon: 'pi pi-pencil', command: () => { editingAccess.value = item } }]
      : []
  if (item.pending) {
    return [
      ...editAccess,
      { label: 'Send invitation', icon: 'pi pi-send', command: () => sendInvitationTo(item) },
      { label: 'Remove member', icon: 'pi pi-trash', command: () => confirmRemove(item) }
    ]
  }
  return [
    ...editAccess,
    {
      label: item.enabled ? 'Disable member' : 'Enable member',
      icon: item.enabled ? 'pi pi-ban' : 'pi pi-check-circle',
      command: () => confirmToggleEnabled(item)
    },
    { label: 'Remove member', icon: 'pi pi-trash', command: () => confirmRemove(item) }
  ]
}

function confirmToggleEnabled(item: MemberRow) {
  const disabling = item.enabled === true
  confirm.require({
    header: disabling ? 'Disable member' : 'Enable member',
    message: disabling
      ? `Disable ${item.email}? They can no longer sign in; sessions already open last until they expire.`
      : `Enable ${item.email}? They can sign in again.`,
    icon: 'pi pi-exclamation-triangle',
    acceptProps: { label: disabling ? 'Disable' : 'Enable', severity: disabling ? 'danger' : 'primary' },
    rejectProps: { label: 'Cancel', severity: 'secondary', outlined: true },
    accept: () => run(
        () => Kinotic.members.setMemberEnabled(item.id, !item.enabled),
        disabling ? 'Member disabled' : 'Member enabled',
        'Failed to update member')
  })
}

function confirmRemove(item: MemberRow) {
  let message: string
  if (item.pending) {
    message = `Remove ${item.email}? Nobody has signed in as them yet, so they are deleted entirely and any invitation they were sent stops working.`
  } else if (props.applicationId !== null) {
    message = `Permanently remove ${item.email}? Their sign-in and stored credential are deleted.`
  } else {
    message = `Remove ${item.email} from your organization? Their other organizations stay as they are.`
  }
  confirm.require({
    header: 'Remove member',
    message,
    icon: 'pi pi-exclamation-triangle',
    acceptProps: { label: 'Remove', severity: 'danger' },
    rejectProps: { label: 'Cancel', severity: 'secondary', outlined: true },
    accept: () => run(async () => {
      await Kinotic.members.removeMember(item.id)
      removeRow(item.id)
    }, 'Member removed', 'Failed to remove member')
  })
}

</script>
