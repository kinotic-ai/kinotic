<script setup lang="ts">
import { computed, markRaw, onMounted, ref, watch, type Component } from 'vue'
import { Building2, LayoutGrid, Link, LogOut, User } from '@lucide/vue'
import { useRoute, useRouter } from 'vue-router'
import type { MenuItem } from 'primevue/menuitem'
import { createDebug, ProjectsIcon, SideBar, SidebarScope, SidebarUserMenu } from '@kinotic-ai/frontend-common'
import { Kinotic } from '@kinotic-ai/core'
import { RepoHostType } from '@kinotic-ai/management-api'
import Header from './Header.vue'
import { isDark as darkMode } from '@kinotic-ai/frontend-common'
import { PROFILE_STATE } from '@/states/IProfileState'
import { USER_STATE } from '@/states/IUserState'

/** What the sidebar's scope block shows for the current route's sidebar group. */
interface SidebarScopeProps {
    name: string
    kind: string
    icon?: Component
    initials?: string
    backTo?: string
    backLabel?: string
}

const debug = createDebug('layout')

const sidebarRef = ref<InstanceType<typeof SideBar> | null>(null)
const route = useRoute()
const router = useRouter()

const displayName = computed(() =>
    PROFILE_STATE.profile?.displayName || PROFILE_STATE.profile?.email || 'Account')

// lucideIcon is rendered by SidebarUserMenu's item slot
const accountMenuItems: MenuItem[] = [
    { label: 'Profile', lucideIcon: markRaw(User), command: () => router.push('/account/profile') },
    { label: 'Connected apps', lucideIcon: markRaw(Link), command: () => router.push('/account/connected-apps') },
    { separator: true },
    { label: 'Log out', lucideIcon: markRaw(LogOut), command: logout }
]

onMounted(() => {
    PROFILE_STATE.load().catch(error => debug('Failed to load profile: %O', error))
})

async function logout() {
    try {
        await USER_STATE.logout()
    } catch (error) {
        debug('Logout failed: %O', error)
    }
    await router.push('/login')
}

// Small screens keep the sidebar in a drawer the header's menu button opens
const navOpen = ref(false)

const isSidebarCollapsed = computed(() => {
    return sidebarRef.value?.collapsed ?? false
})

const isDark = computed(() => darkMode.value)

const isFullWidth = computed(() => route.meta.fullWidth === true)

// The Code page reads only the repositories Kinotic hosts, so a project on another host has no Code item
const projectHostedByKinotic = ref(false)
const hiddenRoutes = computed(() => projectHostedByKinotic.value ? [] : ['project-code'])

watch(() => route.params.projectId as string | undefined, async (projectId) => {
    projectHostedByKinotic.value = false
    if (projectId) {
        try {
            const project = await Kinotic.projects.findById(projectId)
            if (projectId === route.params.projectId) {
                projectHostedByKinotic.value = project?.repoHost === RepoHostType.GITEA
            }
        } catch (error) {
            debug('Failed to load project %s: %O', projectId, error)
        }
    }
}, { immediate: true })

/**
 * Every scope's sidebar has the same shape: the row above the name leads to the parent
 * scope's landing page and is labelled with the parent's name, so the way up reads the
 * same whether the user is in an application, a project, or their account.
 */
function scopeFor(group: string | null): SidebarScopeProps {
    const organizationName = USER_STATE.getOrganizationName()
    const applicationId = route.params.applicationId as string | undefined
    const projectId = route.params.projectId as string | undefined
    let ret: SidebarScopeProps
    if (group === 'application' && applicationId) {
        ret = {
            name: applicationId,
            kind: 'Application',
            icon: LayoutGrid,
            backTo: '/applications',
            backLabel: organizationName
        }
    } else if (group === 'project' && applicationId && projectId) {
        ret = {
            name: projectId,
            kind: 'Project',
            icon: ProjectsIcon,
            backTo: `/application/${encodeURIComponent(applicationId)}`,
            backLabel: applicationId
        }
    } else if (group === 'account') {
        ret = {
            name: PROFILE_STATE.profile?.displayName ?? PROFILE_STATE.profile?.email ?? 'Account',
            kind: 'Account',
            initials: PROFILE_STATE.initials || undefined,
            icon: User,
            backTo: '/applications',
            backLabel: organizationName
        }
    } else {
        ret = { name: organizationName, kind: 'Organization', icon: Building2 }
    }
    return ret
}
</script>

<template>
    <div :class="['h-screen w-screen transition-colors', isDark ? 'bg-surface-900' : 'bg-surface-0']">
        <div class="fixed top-0 left-0 right-0 z-50 h-[64px]">
            <Header @toggle-nav="navOpen = !navOpen" />
        </div>
        <SideBar ref="sidebarRef" :mobile-open="navOpen" :hidden-routes="hiddenRoutes" @close="navOpen = false">
            <template #scope="{ collapsed, group, toggle }">
                <SidebarScope v-bind="scopeFor(group)" :collapsed="collapsed" @toggle="toggle" />
            </template>
            <template #footer="{ collapsed }">
                <SidebarUserMenu :collapsed="collapsed" :name="displayName" :detail="USER_STATE.getOrganizationName()"
                                 :initials="PROFILE_STATE.initials" :items="accountMenuItems" />
            </template>
        </SideBar>
        <div
            :class="[
                'pt-[64px] h-full transition-all duration-300',
                isSidebarCollapsed ? 'md:pl-[73px]' : 'md:pl-[256px]'
            ]"
        >
            <div :class="['h-[calc(100vh-64px)] overflow-y-auto px-4 pt-4 transition-colors md:px-8 md:pt-6', isDark ? 'bg-surface-900 text-surface-0' : 'bg-surface-0 text-surface-950']">
                <router-view v-if="isFullWidth" />
                <!-- h-full (not min-h-full) gives the page a definite height to divide up, so a
                     page that scrolls a region internally — a table keeping its paginator in
                     place — can size that region. min-h-0 lets the page shrink to it; taller
                     pages overflow and scroll in the wrapper above. The bottom padding sits on
                     the page for that reason: a scroll container pads after its child's box,
                     and a tall page's content ends past that box. -->
                <div v-else class="flex h-full w-full flex-col">
                    <router-view class="min-h-0 flex-1 pb-4 md:pb-6" />
                </div>
            </div>
        </div>
    </div>
</template>
