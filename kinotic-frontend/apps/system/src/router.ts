import type { Component } from 'vue'
import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import {
    Activity, Box, BrainCircuit, Building2, ChartLine, CloudUpload, Cpu, Database, Gauge, KeyRound, LaptopMinimalCheck, LayoutDashboard, LayoutGrid, Link, LockKeyhole, LogIn, MessagesSquare, Network, ScrollText, Server, User, Users, Waypoints
} from '@lucide/vue'
import { ProjectsIcon, type SidebarItemMeta } from '@kinotic-ai/frontend-common'
import { ConnectedAppsPage, OAuthConsentPage } from '@kinotic-ai/frontend-common/management'

import { SYSTEM_USER_STATE } from './states/SystemUserState'

/**
 * The console has five scopes, each with its own sidebar group: the system, one organization,
 * one of its applications, one of its projects, and the signed-in system user's own settings. A page
 * opened from a list (a node, a workload, a job run, a trace) nests under the list's path and
 * declares the group alone, so the sidebar keeps the list highlighted and the page header can
 * point back to it.
 */

function consoleItem(label: string, icon: Component, order: number, section?: string): SidebarItemMeta {
    return { group: 'console', section, label, icon, order }
}

function organizationItem(label: string, icon: Component, order: number, section?: string): SidebarItemMeta {
    return { group: 'organization', section, label, icon, order }
}

function applicationItem(label: string, icon: Component, order: number, section?: string): SidebarItemMeta {
    return { group: 'application', section, label, icon, order }
}

function projectItem(label: string, icon: Component, order: number, section?: string): SidebarItemMeta {
    return { group: 'project', section, label, icon, order }
}

function accountItem(label: string, icon: Component, order: number): SidebarItemMeta {
    return { group: 'account', section: 'Account', label, icon, order }
}

const ORGANIZATION = 'organizations/:organizationId'
const APPLICATION = `${ORGANIZATION}/applications/:applicationId`
const PROJECT = `${APPLICATION}/project/:projectId`

/**
 * The pages every scope has, under the scope's path: the workloads and job runs it owns with
 * their detail pages, and, where given, its observability with the traces opened from it.
 */
function runtimeRoutes(prefix: string, name: string, item: (label: string, icon: Component, order: number, section?: string) => SidebarItemMeta,
                       group: string, order: number, observability: boolean): RouteRecordRaw[] {
    const at = (path: string) => prefix ? `${prefix}/${path}` : path
    const ret: RouteRecordRaw[] = [
        {
            name: `${name}workloads`,
            path: at('workloads'),
            component: () => import('./pages/WorkloadsPage.vue'),
            props: true,
            meta: { sidebar: item('Workloads', Box, order, 'Runtime') }
        },
        {
            name: `${name}workload`,
            path: at('workloads/:workloadId'),
            component: () => import('./pages/WorkloadPage.vue'),
            props: true,
            meta: { sidebarGroup: group }
        },
        {
            name: `${name}jobs`,
            path: at('jobs'),
            component: () => import('./pages/JobsPage.vue'),
            props: true,
            meta: { sidebar: item('Jobs', LaptopMinimalCheck, order + 10, 'Runtime') }
        },
        {
            name: `${name}job-run`,
            path: at('jobs/:jobRunId'),
            component: () => import('./pages/JobRunPage.vue'),
            props: true,
            meta: { sidebarGroup: group }
        }
    ]
    if (observability) {
        ret.push(
            {
                name: `${name}observability`,
                path: at('observability'),
                component: () => import('./pages/ObservabilityPage.vue'),
                props: true,
                meta: { sidebar: item('Observability', ChartLine, order + 20, 'Runtime') }
            },
            {
                name: `${name}trace`,
                path: at('observability/traces/:traceId'),
                component: () => import('./pages/TracePage.vue'),
                props: true,
                meta: { sidebarGroup: group }
            })
    }
    return ret
}

const routes: RouteRecordRaw[] = [
    {
        path: '/login',
        meta: {
            authenticationRequired: false
        },
        component: () => import('./pages/Login.vue')
    },
    {
        path: '/oauth/consent',
        meta: {
            authenticationRequired: true
        },
        component: OAuthConsentPage,
        props: { session: SYSTEM_USER_STATE }
    },
    {
        path: '/',
        component: () => import('./layouts/ConsoleLayout.vue'),
        redirect: '/dashboard',
        children: [
            {
                name: 'dashboard',
                path: 'dashboard',
                component: () => import('./pages/Dashboard.vue'),
                meta: { sidebar: consoleItem('Dashboard', Gauge, 10) }
            },
            {
                name: 'cluster',
                path: 'cluster',
                component: () => import('./pages/ClusterPage.vue'),
                meta: { sidebar: consoleItem('Cluster', Network, 15, 'Operations') }
            },
            // The system's runtime sits in the Operations section rather than a Runtime section of its own
            ...runtimeRoutes('', '', (label, icon, order) => consoleItem(label, icon, order, 'Operations'), 'console', 20, true),
            {
                name: 'worker-nodes',
                path: 'worker-nodes',
                component: () => import('./pages/NodesPage.vue'),
                meta: { sidebar: consoleItem('Worker nodes', Server, 45, 'Operations') }
            },
            {
                name: 'worker-node',
                path: 'worker-nodes/:nodeId',
                component: () => import('./pages/NodePage.vue'),
                props: true,
                meta: { sidebarGroup: 'console' }
            },
            {
                name: 'service-directory',
                path: 'service-directory',
                component: () => import('./pages/ServiceDirectoryPage.vue'),
                meta: { sidebar: consoleItem('Service directory', Waypoints, 55, 'Operations') }
            },
            {
                name: 'change-log',
                path: 'change-log',
                component: () => import('./pages/ChangeLogPage.vue'),
                meta: { sidebar: consoleItem('Change log', ScrollText, 58, 'Operations') }
            },
            {
                name: 'organizations',
                path: 'organizations',
                component: () => import('./pages/OrganizationsPage.vue'),
                meta: { sidebar: consoleItem('Organizations', Building2, 60, 'Tenants') }
            },
            {
                name: 'customer-insights',
                path: 'customer-insights',
                component: () => import('./pages/CustomerInsightsPage.vue'),
                meta: { sidebar: consoleItem('Customer insights', Activity, 65, 'Tenants') }
            },
            {
                name: 'builder-reviews',
                path: 'builder-reviews',
                component: () => import('./pages/BuilderReviewsPage.vue'),
                meta: { sidebar: consoleItem('Builder conversations', MessagesSquare, 70, 'Tenants') }
            },
            {
                name: 'builder-review',
                path: 'builder-reviews/:organizationId/:conversationId',
                component: () => import('./pages/BuilderReviewPage.vue'),
                props: true,
                meta: { sidebarGroup: 'console' }
            },
            // The system's own members: MembersPage with no scope lists the system users
            {
                name: 'system-users',
                path: 'members/users',
                component: () => import('./pages/MembersPage.vue'),
                meta: { sidebar: consoleItem('Users', Users, 80, 'Security') }
            },
            {
                name: 'system-machines',
                path: 'members/machines',
                component: () => import('./pages/MachinesPage.vue'),
                meta: { sidebar: consoleItem('Machines', Cpu, 85, 'Security') }
            },
            {
                name: 'sign-in-providers',
                path: 'sign-in-providers',
                component: () => import('./pages/SignInProvidersPage.vue'),
                meta: { sidebar: consoleItem('Sign-in providers', LogIn, 90, 'Security') }
            },
            {
                name: 'advisories',
                path: 'advisories',
                component: () => import('./pages/AdvisoriesPage.vue'),
                meta: { sidebar: consoleItem('Advisory database', Database, 95, 'Security') }
            },
            {
                name: 'llm-configurations',
                path: 'llm-configurations',
                component: () => import('./pages/LlmConfigurationsPage.vue'),
                meta: { sidebar: consoleItem('LLM configurations', BrainCircuit, 100, 'Settings') }
            },
            {
                name: 'license',
                path: 'license',
                component: () => import('./pages/LicensePage.vue'),
                meta: { sidebar: consoleItem('License', KeyRound, 110, 'Settings') }
            },
            // The system's grants: who runs it, and what each system user and machine may do
            {
                name: 'system-access',
                path: 'members/access',
                component: () => import('./pages/AccessPage.vue'),
                meta: { sidebar: consoleItem('Access', LockKeyhole, 95, 'Members') }
            },

            {
                name: 'org-overview',
                path: ORGANIZATION,
                component: () => import('./pages/OrgOverview.vue'),
                props: true,
                meta: { sidebar: organizationItem('Overview', LayoutDashboard, 10) }
            },
            {
                name: 'org-applications',
                path: `${ORGANIZATION}/applications`,
                component: () => import('./pages/OrgApplicationsPage.vue'),
                props: true,
                meta: { sidebar: organizationItem('Applications', LayoutGrid, 20) }
            },
            {
                name: 'org-projects',
                path: `${ORGANIZATION}/projects`,
                component: () => import('./pages/ProjectsPage.vue'),
                props: true,
                meta: { sidebar: organizationItem('Projects', ProjectsIcon, 30) }
            },
            {
                name: 'org-members',
                path: `${ORGANIZATION}/members`,
                component: () => import('./pages/MembersPage.vue'),
                props: true,
                meta: { sidebar: organizationItem('Members', Users, 40) }
            },
            ...runtimeRoutes(ORGANIZATION, 'org-', organizationItem, 'organization', 50, true),

            {
                name: 'app-overview',
                path: APPLICATION,
                component: () => import('./pages/AppOverview.vue'),
                props: true,
                meta: { sidebar: applicationItem('Overview', LayoutDashboard, 10) }
            },
            {
                name: 'app-projects',
                path: `${APPLICATION}/projects`,
                component: () => import('./pages/ProjectsPage.vue'),
                props: true,
                meta: { sidebar: applicationItem('Projects', ProjectsIcon, 20) }
            },
            {
                name: 'app-users',
                path: `${APPLICATION}/users`,
                component: () => import('./pages/MembersPage.vue'),
                props: true,
                meta: { sidebar: applicationItem('Users', Users, 30, 'Access') }
            },
            ...runtimeRoutes(APPLICATION, 'app-', applicationItem, 'application', 40, true),

            {
                name: 'project-overview',
                path: PROJECT,
                component: () => import('./pages/ProjectOverview.vue'),
                props: true,
                meta: { sidebar: projectItem('Overview', LayoutDashboard, 10) }
            },
            {
                name: 'project-deployment',
                path: `${PROJECT}/deployment`,
                component: () => import('./pages/ProjectDeploymentPage.vue'),
                props: true,
                meta: { sidebar: projectItem('Deployment', CloudUpload, 20) }
            },
            ...runtimeRoutes(PROJECT, 'project-', projectItem, 'project', 30, false),

            {
                name: 'account-profile',
                path: 'account/profile',
                component: () => import('./pages/ProfilePage.vue'),
                meta: { sidebar: accountItem('Profile', User, 5) }
            },
            {
                name: 'account-connected-apps',
                path: 'account/connected-apps',
                component: ConnectedAppsPage,
                meta: { sidebar: accountItem('Connected apps', Link, 10) }
            }
        ]
    },
    {
        path: '/:catchAll(.*)',
        redirect: '/dashboard'
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes,
})

export default router
