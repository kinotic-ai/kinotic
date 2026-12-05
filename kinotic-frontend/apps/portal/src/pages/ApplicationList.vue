<script setup lang="ts">
import { CrudTable, SteppingDrawer, useSteppingDrawer } from "@kinotic-ai/frontend-common";
import ApplicationOverview from "@/pages/ApplicationOverview.vue";
import ApplicationSidebar from "@/components/ApplicationSidebar.vue";
import ApplicationProjectsLink from "@/components/ApplicationProjectsLink.vue";
import DeleteApplicationDialog from "@/components/DeleteApplicationDialog.vue";
import { InitialsTile, PageHeader, TimePill } from "@kinotic-ai/frontend-common";
import { Kinotic } from "@kinotic-ai/core";
import {
  type IApplicationService,
  type Application,
} from "@kinotic-ai/management-api";
import { APPLICATION_STATE } from "@/states/IApplicationState";
import type { CrudHeader } from "@kinotic-ai/frontend-common";
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { createDebug } from "@kinotic-ai/frontend-common";
import { isDark as darkMode } from '@kinotic-ai/frontend-common'

const debug = createDebug('application-list');

const route = useRoute();
const router = useRouter();

const headers: CrudHeader[] = [
  { field: "name", header: "Name", sortable: false, width: "22%" },
  { field: "id", header: "Id", sortable: false, width: "20%", optional: true },
  { field: "description", header: "Description", sortable: false, width: "32%", optional: true },
  { field: "projects", header: "Projects", sortable: false, width: "12%" },
  { field: "updated", header: "Updated", sortable: false, width: "14%" },
];

const dataSource: IApplicationService = Kinotic.applications;
const showSidebar = ref(false);
const searchText = ref<string>((route.query.search as string) || "");
const crudTable = ref<InstanceType<typeof CrudTable>>();

onMounted(async () => {
  try {
    refreshTable();

    if (route.query.add === "true") {
      showSidebar.value = true;
      router.replace({ query: {} });
    }

    if (route.query.created === "true") {
      router.replace({ query: {} });
    }
  } catch (error) {
    const message = error instanceof Error ? error.message : "Unknown error";
    debug('Initialization error: %s', message);
  }
});

watch(() => route.query.search, (newVal) => {
  searchText.value = (newVal as string) || "";
});

function refreshTable(): void {
  crudTable.value?.find();
}
function updateRouteQuery(search: string) {
  const query = { ...route.query };

  if (search) {
    query.search = search;
  } else {
    delete query.search;
  }

  router.replace({ query });
}
const isDark = darkMode;

function onAddItem(): void {
  showSidebar.value = true;
}

const shownApplications = computed(() => (crudTable.value?.items ?? []) as Application[]);
const { selected: selectedApplication, visible: drawerVisible, position, open: openApplication, step: stepApplication,
        highlighted: highlightedApplication, hover: hoverApplication } =
    useSteppingDrawer(shownApplications, app => app.id);

function onSidebarClose(): void {
  showSidebar.value = false;
}

function onApplicationSubmit(created: Application): void {
  if (created && created.id) {
    const exists = APPLICATION_STATE.allApplications.some(
      (a) => a.id === created.id
    );
    if (!exists) {
      APPLICATION_STATE.allApplications = [
        created,
        ...APPLICATION_STATE.allApplications,
      ];
    }
  }
  showSidebar.value = false;
  // An application is only useful once it has a project, so carry straight on to creating one
  router.push(`/application/${encodeURIComponent(created.id)}/projects?openNewProject=1`);
}

const applicationToDelete = ref<Application | null>(null);

// A failed delete may have removed some of the application's projects and leaves it marked as being deleted,
// so the counts refresh, and so does the shared state the overview and the header read the application from
async function onDeleteDialogClose(): Promise<void> {
  const closed = applicationToDelete.value;
  applicationToDelete.value = null;
  refreshTable();
  await APPLICATION_STATE.loadAllApplications();
  if (closed && APPLICATION_STATE.currentApplication?.id === closed.id) {
    APPLICATION_STATE.currentApplication = APPLICATION_STATE.allApplications.find((a) => a.id === closed.id) ?? null;
  }
}

function onApplicationDeleted(deleted: Application): void {
  applicationToDelete.value = null;
  crudTable.value?.removeRow(deleted.id);
  APPLICATION_STATE.allApplications = APPLICATION_STATE.allApplications.filter(
    (a) => a.id !== deleted.id
  );
  refreshTable();
}
</script>

<template>
  <div :class="['application-list flex flex-col transition-colors', isDark ? 'application-list--dark text-surface-0' : 'text-surface-950']">
    <PageHeader title="Applications"
                description="The applications your organization builds and operates on Kinotic." />
    <CrudTable
      ref="crudTable"
      createNewButtonText="New application"
      transparent-dark-cards
      :data-source="dataSource"
      :headers="headers"
      :singleExpand="false"
      :enableViewSwitcher="true"
      emptyStateText="No applications yet"
      :isShowDelete="true"
      :search="searchText"
      @update:search="updateRouteQuery"
      @add-item="onAddItem"
      @delete-item="applicationToDelete = $event"
      :selected-id="highlightedApplication?.id"
      @row-hover="row => hoverApplication(row as Application)"
      @onRowClick="row => openApplication(row as Application)"
      class="application-list__table !text-sm"
    >
    <template #item.name="{ item, index }">
      <span class="flex min-w-0 items-center gap-2.5">
        <InitialsTile :name="item.name || item.id" :index="index" />
        <span class="truncate" v-tooltip.top="item.name">{{ item.name }}</span>
        <Tag v-if="item.deleting" value="Deleting" severity="warn" class="shrink-0"
             v-tooltip.top="'Being deleted: it takes no changes. If the delete failed, its run under Jobs shows why; delete it again to finish.'" />
      </span>
    </template>
    <template #card.icon="{ item, index }">
      <InitialsTile :name="item.name || item.id || ''" :index="index" size="lg" />
    </template>
    <template #item.id="{ item }">
      <span>{{ item.id }}</span>
    </template>
    <template #item.description="{ item }">
      <!-- the right padding keeps the same gap before Projects as the Id column leaves before it -->
      <span class="block max-w-full truncate pr-10" v-tooltip.top="item.description || null">
        {{ item.description }}
      </span>
    </template>
    <template #item.projects="{ item }">
      <ApplicationProjectsLink :application-id="item.id" />
    </template>
    <template #item.updated="{ item }">
      <TimePill :date="item.updated" />
    </template>
    </CrudTable>

    <!-- The picked application opens beside the list; the arrows step through the rows the table shows -->
    <SteppingDrawer v-model:visible="drawerVisible" :position="position" :total="shownApplications.length"
                    :expand-to="selectedApplication ? `/application/${encodeURIComponent(selectedApplication.id)}` : undefined"
                    expand-label="Open the application" @step="stepApplication">
      <template #title>
        <span v-if="selectedApplication" class="truncate text-sm font-medium text-surface-950 dark:text-surface-0">{{ selectedApplication.name || selectedApplication.id }}</span>
      </template>
      <ApplicationOverview v-if="selectedApplication" :key="selectedApplication.id" :application-id="selectedApplication.id" />
    </SteppingDrawer>

    <DeleteApplicationDialog
      :application="applicationToDelete"
      @deleted="onApplicationDeleted"
      @close="onDeleteDialogClose"
    />

    <ApplicationSidebar
      :visible="showSidebar"
      @close="onSidebarClose"
      @submit="onApplicationSubmit"
    />
  </div>
</template>
