<template>
  <div ref="headerRef" class="sticky top-0 left-0 z-50 flex h-16 items-center justify-between gap-2 border-b border-surface-200 bg-surface-0 px-4 md:pl-[18px] md:pr-6 dark:border-surface-800 dark:bg-surface-900">
    <div class="relative flex min-w-0 items-center gap-2 md:gap-3 text-surface-950 dark:text-surface-0">
      <button
        type="button"
        class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-surface-600 transition-colors hover:text-surface-950 md:hidden dark:text-surface-300 dark:hover:text-surface-0"
        aria-label="Open navigation"
        @click="emit('toggle-nav')"
      >
        <span class="pi pi-bars"></span>
      </button>

      <!-- Wide enough that, after the 18px header padding and the 12px gap, the first "/" lands on
           the collapsed sidebar's right edge (73px); it stays there when the sidebar expands -->
      <div class="flex shrink-0 items-center md:w-[43px]">
        <!-- The green mark is drawn for a dark ground, so it sits on its own dark tile on the white header -->
        <RouterLink to="/applications" class="flex h-9 w-9 shrink-0 items-center justify-center rounded-[10px] bg-surface-950 dark:ring-1 dark:ring-surface-700">
          <img src="@/assets/header-logo.svg" class="h-[18px] w-5" alt="Kinotic" />
        </RouterLink>
      </div>

      <!-- On small screens only the deepest segment stays; the sidebar's back row names the rest.
           On wider screens the separator takes no width so the "/" centres on the sidebar edge. -->
      <span :class="['text-lg text-surface-300 md:flex md:w-0 md:justify-center dark:text-surface-600', crumbApplicationId ? 'hidden' : '']">/</span>
      <div :class="['min-w-0 items-center gap-1', crumbApplicationId ? 'hidden md:flex' : 'flex']">
        <RouterLink to="/applications"
          class="flex min-w-0 items-center gap-2 text-sm font-medium text-surface-950 transition-opacity hover:opacity-70 dark:text-surface-100">
          <span class="truncate">{{ organizationName }}</span>
          <ScopePill kind="organization" />
        </RouterLink>
        <!-- Inside an application its own segment carries the switcher -->
        <BreadcrumbSwitcher
          v-if="!crumbApplicationId"
          :items="applicationItems"
          label="Switch application"
          search-placeholder="Find application…"
          all-label="All applications"
          all-to="/applications"
          create-label="New application"
          create-to="/applications?add=true"
          @select="selectApp"
        />
      </div>

      <!-- A segment the route no longer names is one the trail remembers from further down, shown
           muted so the way back stays one click away -->
      <template v-if="crumbApplicationId">
        <span :class="['text-lg text-surface-300 dark:text-surface-600', crumbProjectId ? 'hidden md:inline' : '']">/</span>
        <div :class="['min-w-0 items-center gap-1', crumbProjectId ? 'hidden md:flex' : 'flex']">
          <RouterLink :to="applicationPath"
            class="flex min-w-0 items-center gap-2 text-sm font-medium text-surface-950 transition-opacity hover:opacity-70 dark:text-surface-100"
            :class="{ '!text-surface-400 dark:!text-surface-500': !applicationId }">
            <span class="truncate">{{ crumbApplicationId }}</span>
            <ScopePill kind="application" />
          </RouterLink>
          <BreadcrumbSwitcher
            :items="applicationItems"
            :current-id="crumbApplicationId"
            label="Switch application"
            search-placeholder="Find application…"
            all-label="All applications"
            all-to="/applications"
            create-label="New application"
            create-to="/applications?add=true"
            @select="selectApp"
          />
        </div>
      </template>

      <!-- Inside an application with projects but none open: a way to pick one from here, on wider screens -->
      <template v-if="crumbApplicationId && !crumbProjectId && projectItems.length > 0">
        <span class="text-lg text-surface-300 max-md:hidden dark:text-surface-600">/</span>
        <BreadcrumbSwitcher
          class="max-md:hidden"
          :items="projectItems"
          label="Select project"
          placeholder="Select project"
          search-placeholder="Find project…"
          all-label="All projects"
          :all-to="`${applicationPath}/projects`"
          create-label="New project"
          :create-to="`${applicationPath}/projects?openNewProject=1`"
          @select="selectProject"
        />
      </template>

      <template v-if="crumbApplicationId && crumbProjectId">
        <span class="text-lg text-surface-300 dark:text-surface-600">/</span>
        <div class="flex min-w-0 items-center gap-1">
          <RouterLink :to="`${applicationPath}/project/${encodeURIComponent(crumbProjectId)}`"
            class="flex min-w-0 items-center gap-2 text-sm font-medium text-surface-950 transition-opacity hover:opacity-70 dark:text-surface-100"
            :class="{ '!text-surface-400 dark:!text-surface-500': !projectId }">
            <span class="truncate">{{ currentProjectName }}</span>
            <ScopePill kind="project" />
          </RouterLink>
          <BreadcrumbSwitcher
            :items="projectItems"
            :current-id="crumbProjectId"
            label="Switch project"
            search-placeholder="Find project…"
            all-label="All projects"
            :all-to="`${applicationPath}/projects`"
            create-label="New project"
            :create-to="`${applicationPath}/projects?openNewProject=1`"
            @select="selectProject"
          />
        </div>
      </template>
    </div>

    <div class="flex shrink-0 items-center gap-2">
      <kinotic-use v-if="kinOffered" .service="Kinotic.organizationUse" @expand="openBuilder"></kinotic-use>
      <HeaderSearchButton @open="searchOpen = true" />

      <HeaderIconButton label="Send feedback about Kinotic" tooltip="Send feedback" aria-haspopup="true"
                        aria-controls="feedback_menu" @click="feedbackMenu?.toggle($event)">
        <MessageSquarePlus :size="18" :stroke-width="1.75" aria-hidden="true" />
      </HeaderIconButton>
      <Menu id="feedback_menu" ref="feedbackMenu" :model="feedbackItems" :popup="true" />

      <HeaderIconButton class="max-sm:hidden" :href="DOCUMENTATION_URL" label="Help (opens the documentation in a new tab)" tooltip="Help">
        <CircleHelp :size="18" :stroke-width="1.75" aria-hidden="true" />
      </HeaderIconButton>
      <ThemeToggleButton />
    </div>

    <CommandPalette v-model:visible="searchOpen" :groups="searchGroups" label="Search applications, pages and actions"
                    @show="onSearchShow" />
  </div>
</template>

<script setup lang="ts">
import type { UseConversation } from '@kinotic-ai/app-api';
import '@kinotic-ai/app-api/use';
import type { KinoticUseElement } from '@kinotic-ai/app-api/use';
import { computed, markRaw, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { APPLICATION_STATE } from '@/states/IApplicationState';
import { USER_STATE } from '@/states/IUserState';
import { Kinotic, Pageable } from '@kinotic-ai/core';
import type { Project } from '@kinotic-ai/management-api';
import { BreadcrumbSwitcher, CommandPalette, type CommandPaletteGroup, createDebug, HeaderIconButton, HeaderSearchButton, ScopePill,
         sidebarPageEntries, ThemeToggleButton } from '@kinotic-ai/frontend-common'
import { BookOpenText, CircleHelp, MessageSquarePlus, Plus } from '@lucide/vue';
import Menu from 'primevue/menu';
import type { MenuItem } from 'primevue/menuitem';
import { DOCUMENTATION_URL, newIssueUrl } from '@/util/externalLinks';

const debug = createDebug('header');

const emit = defineEmits<{
  (e: 'toggle-nav'): void
}>()

/**
 * The breadcrumb across the top: organization / application / project, as deep as the
 * current route goes. The application and project segments are switchers; switching keeps
 * the page within the new scope where it exists there.
 */
const route = useRoute();
const router = useRouter();

const searchOpen = ref(false);
const feedbackMenu = ref<InstanceType<typeof Menu> | null>(null);

// the issue is public, so it carries the route pattern rather than the path with its ids
const pagePattern = computed(() => route.matched.at(-1)?.path ?? '/');

const feedbackItems = computed<MenuItem[]>(() => [
  { label: 'Report a bug', url: newIssueUrl('bug_report.yml', pagePattern.value), target: '_blank' },
  { label: 'Request a feature', url: newIssueUrl('feature_request.yml', pagePattern.value), target: '_blank' }
]);

const projectsForCurrentApp = ref<Project[]>([]);

const searchGroups = computed<CommandPaletteGroup[]>(() => [
  {
    label: 'Applications',
    entries: APPLICATION_STATE.allApplications.map((app, position) => ({
      key: `app:${app.id}`,
      label: app.name || app.id,
      hint: app.id,
      tileIndex: position,
      run: () => router.push(`/application/${encodeURIComponent(app.id)}`)
    }))
  },
  {
    label: 'Pages',
    entries: sidebarPageEntries(router, { organization: 'Organization', account: 'Account' }, path => router.push(path))
  },
  {
    label: 'Actions',
    entries: [
      { key: 'action:new-application', label: 'New application', icon: markRaw(Plus), run: () => router.push('/applications?add=true') },
      { key: 'action:docs', label: 'Open documentation', icon: markRaw(BookOpenText), external: true,
        run: () => window.open(DOCUMENTATION_URL, '_blank', 'noopener') }
    ]
  }
]);

function onSearchShow() {
  if (APPLICATION_STATE.allApplications.length === 0) {
    void APPLICATION_STATE.loadAllApplications();
  }
}

const organizationName = computed(() => USER_STATE.getOrganizationName());
const applicationId = computed(() => route.params.applicationId as string | undefined);
const projectId = computed(() => route.params.projectId as string | undefined);

/** The deepest scopes visited, kept while the route moves back up within them. */
const trail = ref<{ applicationId?: string, projectId?: string }>({});

// Going down records the scope; switching to another application starts a new trail
watch([applicationId, projectId], ([appId, projId]) => {
  const next = { ...trail.value };
  if (appId && appId !== next.applicationId) {
    next.applicationId = appId;
    next.projectId = undefined;
  }
  if (projId) {
    next.projectId = projId;
  }
  trail.value = next;
}, { immediate: true });

const crumbApplicationId = computed(() => applicationId.value ?? trail.value.applicationId);
const crumbProjectId = computed(() => projectId.value
    ?? (crumbApplicationId.value === trail.value.applicationId ? trail.value.projectId : undefined));

/** Whether the install offers Kin, so its button shows. */
const kinOffered = ref(false);

// A conversation about an application expands into that application's builder, in place of the chat's own whole window
function openBuilder(event: Event): void {
  const conversation = (event as CustomEvent<UseConversation | null>).detail;
  if (conversation?.applicationId) {
    event.preventDefault();
    (event.currentTarget as KinoticUseElement).close();
    void router.push(`/application/${encodeURIComponent(conversation.applicationId)}/build`);
  }
}

onMounted(() => {
  if (APPLICATION_STATE.allApplications.length === 0) {
    APPLICATION_STATE.loadAllApplications();
  }
  Kinotic.organizationUse.isOffered()
      .then(offered => { kinOffered.value = offered; })
      .catch(error => debug('Failed to read whether Kin is offered: %O', error));
});

const applicationPath = computed(() => `/application/${encodeURIComponent(crumbApplicationId.value ?? '')}`);

const applicationItems = computed(() =>
    APPLICATION_STATE.allApplications.map(app => ({ id: app.id, label: app.name || app.id })));

const projectItems = computed(() =>
    projectsForCurrentApp.value.map(proj => ({ id: proj.id ?? '', label: proj.name })));

const currentProjectName = computed(() => {
  const project = projectsForCurrentApp.value.find(p => p.id === crumbProjectId.value);
  return project?.name ?? crumbProjectId.value ?? '';
});

watch(crumbApplicationId, onApplicationChanged, { immediate: true });
async function onApplicationChanged(id: string | undefined) {
  projectsForCurrentApp.value = [];
  if (id === undefined) {
    return;
  }
  if (applicationId.value === id && APPLICATION_STATE.currentApplication?.id !== id) {
    await syncCurrentApplication(id);
  }
  await loadProjectsForCurrentApp(id);
}

/** Points the shared application state at the route's application. */
async function syncCurrentApplication(id: string): Promise<void> {
  try {
    if (APPLICATION_STATE.allApplications.length === 0) {
      await APPLICATION_STATE.loadAllApplications();
    }
    const listed = APPLICATION_STATE.allApplications.find(app => app.id === id);
    APPLICATION_STATE.currentApplication = listed ?? await Kinotic.applications.findById(id);
  } catch (error) {
    debug('Failed to load application %s: %O', id, error);
  }
}

async function loadProjectsForCurrentApp(id: string): Promise<void> {
  try {
    const result = await Kinotic.projects.findAllForApplication(id, Pageable.create(0, 100));
    // the route may have moved to another application while this request was in flight
    if (crumbApplicationId.value === id) {
      projectsForCurrentApp.value = result.content ?? [];
    }
  } catch (error) {
    debug('Failed to load projects for %s: %O', id, error);
  }
}

/** The part of the current path below the given scope path, or '' when not inside it. */
function pathBelow(scopePath: string): string {
  return route.path.startsWith(scopePath) ? route.path.slice(scopePath.length) : '';
}

function selectApp(id: string) {
  // only the section carries over: a project or an entity belongs to this application alone
  const section = projectId.value
      ? ''
      : pathBelow(`/application/${encodeURIComponent(applicationId.value ?? '')}`).split('/')[1];
  const below = section ? `/${section}` : '';
  router.push(`/application/${encodeURIComponent(id)}${below}`);
}

function selectProject(id: string) {
  const scopePath = `/application/${encodeURIComponent(applicationId.value ?? '')}/project/${encodeURIComponent(projectId.value ?? '')}`;
  // only the first segment carries over: an entity or job run belongs to this project alone
  const section = pathBelow(scopePath).split('/')[1];
  const below = section ? `/${section}` : '';
  router.push(`/application/${encodeURIComponent(crumbApplicationId.value ?? '')}/project/${encodeURIComponent(id)}${below}`);
}
</script>
