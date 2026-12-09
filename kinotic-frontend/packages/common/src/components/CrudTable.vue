<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount } from "vue";
import { useRoute } from "vue-router";
import "../styles/datatable-loading.css";

import DataTable from "primevue/datatable";
import Column from "primevue/column";
import Button from "primevue/button";
import IconField from "primevue/iconfield";
import InputIcon from "primevue/inputicon";
import InputText from "primevue/inputtext";
import ConfirmDialog from "primevue/confirmdialog";
import Card from "primevue/card";
import Menu from "primevue/menu";
import type { MenuItem } from "primevue/menuitem";
import type { DataTableSortMeta } from "primevue/datatable";
import type { PageState } from "primevue/paginator";
import TablePaginator from "./TablePaginator.vue";
import SelectButton from "primevue/selectbutton";
import Skeleton from "primevue/skeleton";

import {
  type IDataSource,
  type Identifiable,
  Order,
  type Page,
  Pageable,
  Direction,
} from "@kinotic-ai/core";

import type { CrudHeader } from "../types/CrudHeader";
import type { DescriptiveIdentifiable } from "../types/DescriptiveIdentifiable";
import { createDebug } from "../util/debug";
import { isDark as darkMode } from '../composables/useTheme'
import EmptyChartCharacter from './EmptyChartCharacter.vue'
import NoAccessState from './NoAccessState.vue'
import { isAuthorizationError } from '../util/access'
import { latestOnly } from '../util/latestOnly'

const debug = createDebug('crud-table');

/** Wide enough for the ellipsis button plus the body cell padding. */
const ROW_MENU_COLUMN_WIDTH = '3.5rem';

const props = withDefaults(defineProps<{
  // any: parents bind entity-specific IDataSource implementations (EntityDefinition,
  // Project, ...) and IDataSource's type parameter is invariant.
  dataSource: IDataSource<any>
  headers: CrudHeader[]
  multiSort?: boolean
  mustSort?: boolean
  singleExpand?: boolean
  disableModifications?: boolean
  isShowAddNew?: boolean
  initialSearch?: string
  createNewButtonText?: string
  enableViewSwitcher?: boolean
  emptyStateText?: string
  search?: string
  showPagination?: boolean
  enableRowHover?: boolean
  defaultPageSize?: number
  transparentDarkCards?: boolean
  // The sort the table opens with, applied by the data source. The user replaces it by
  // clicking a column header.
  defaultSort?: Order[]
  // Fills the first load with placeholder rows. Worth it only where the fetch is slow
  // enough to be worth previewing — against a fast one the placeholder is a flash.
  showLoadingSkeleton?: boolean
  // When set, each row gets an ellipsis button opening a popup menu with these
  // items. Rows for which the function returns an empty array get no button.
  rowActions?: (item: any) => MenuItem[]
  // Appends a Delete item to the row menu that emits deleteItem. The parent confirms
  // with the user and performs the deletion.
  isShowDelete?: boolean
  // The id of the row a drawer beside the table is showing; that row stays highlighted.
  selectedId?: string | null
}>(), {
  multiSort: false,
  mustSort: true,
  singleExpand: false,
  disableModifications: false,
  isShowAddNew: true,
  isShowDelete: false,
  initialSearch: '',
  createNewButtonText: 'Add new',
  enableViewSwitcher: false,
  emptyStateText: 'No items yet',
  search: '',
  showPagination: true,
  enableRowHover: true,
  defaultPageSize: 10,
  transparentDarkCards: false,
  showLoadingSkeleton: false,
});

const emit = defineEmits<{
  (e: "update:search", value: string): void;
  (e: "addItem"): void;
  // any: listeners type these payloads as their concrete entity (EntityDefinition,
  // Project, ...), which is narrower than the Identifiable<string> rows the table holds.
  (e: "deleteItem", item: any): void;
  (e: "onRowClick", data: any): void;
  // The row the pointer moved onto, for a parent that releases a kept selection on hover.
  (e: "rowHover", data: any): void;
  (e: "items-count", count: number): void;
}>();

const route = useRoute()

let hoveredRowId: string | null | undefined = null;

// Reports each row once as the pointer enters it, found by its place among the body's rows
function onTableMouseover(event: MouseEvent) {
  const row = (event.target as Element | null)?.closest?.("tbody > tr");
  const index = row?.parentElement ? Array.from(row.parentElement.children).indexOf(row) : -1;
  const item = index >= 0 ? displayRows.value[index] : undefined;
  if (item && item.id !== hoveredRowId) {
    hoveredRowId = item.id;
    emit("rowHover", item);
  }
}

function getRowClass(row: DescriptiveIdentifiable) {
  return {
    "dynamic-hover": props.enableRowHover && !showSkeleton.value,
    "crud-table__row--selected": !!props.selectedId && row.id === props.selectedId,
    "transition-all": true,
  };
}

const items = ref<DescriptiveIdentifiable[]>([]);
const totalItems = ref(0);
const loading = ref(false);
const initialSearchCompleted = ref(false);
// A load the gateway refused: the signed-in user holds no grant that reaches the list
const refused = ref(false);
const searchDebounceTimer = ref<ReturnType<typeof setTimeout> | null>(null);
const activeView = ref<"burger" | "column">("burger");
const searchText = ref<string | null>("");
// A search that finds nothing says so, rather than reading as a list with no items at all
const emptyTitle = computed(() => searchText.value ? `Nothing matches “${searchText.value}”` : props.emptyStateText);
const emptyHint = computed(() => searchText.value ? "Try a different search." : undefined);
const options = ref({
  page: 0,
  rows: 10,
  first: 0,
});

// The DataTable is lazy, so it does not reorder the rows it was given. This is the order it
// displays and the order find() asks the data source for, seeded from defaultSort.
const sortMeta = ref<DataTableSortMeta[]>(
  (props.defaultSort ?? []).map((order) => ({
    field: order.property,
    order: order.direction === Direction.DESC ? -1 : 1,
  }))
);

const viewOptions = [
  { icon: "pi pi-bars", value: "burger" },
  { icon: "pi pi-th-large", value: "column" },
];

const rowMenus = ref<Record<string, any>>({});

function toggleRowMenu(event: Event, itemId: string): void {
  rowMenus.value[itemId]?.toggle(event);
}

const hasRowMenu = computed<boolean>(() => {
  return !!props.rowActions || props.isShowDelete;
});

/** True while a fetch is in flight and there are no rows to keep on screen. */
const isInitialLoad = computed<boolean>(() => {
  return loading.value && items.value.length === 0;
});

const showSkeleton = computed<boolean>(() => {
  return props.showLoadingSkeleton && isInitialLoad.value;
});

// One placeholder per row the page holds, so the loading state occupies the same height a
// full page of rows will.
const skeletonRows = computed<DescriptiveIdentifiable[]>(() => {
  return Array.from({ length: options.value.rows }, (_, index) => ({ id: `skeleton-${index}` }));
});

/** What the table and the card grid iterate: the loaded rows, or placeholders while they load. */
const displayRows = computed<DescriptiveIdentifiable[]>(() => {
  return showSkeleton.value ? skeletonRows.value : items.value;
});

function rowMenuItems(item: DescriptiveIdentifiable): MenuItem[] {
  const menuItems = props.rowActions ? [...props.rowActions(item)] : [];
  if (props.isShowDelete) {
    menuItems.push({
      label: "Delete",
      icon: "pi pi-trash",
      command: () => emit("deleteItem", item),
    });
  }
  return menuItems;
}

const computedHeaders = computed<CrudHeader[]>(() => {
  // Under table-fixed, width the percentages leave unclaimed goes to the row menu column, so
  // percentages that sum short of 100% (a conditional column left out) are scaled up to fill it
  const percents = props.headers.map(header => /^\d+(\.\d+)?%$/.test(header.width ?? '') ? parseFloat(header.width!) : NaN);
  const total = percents.reduce((sum, percent) => sum + percent, 0);
  let ret: CrudHeader[];
  if (Number.isNaN(total) || total <= 0) {
    ret = props.headers;
  } else {
    ret = props.headers.map((header, i) => ({ ...header, width: `${(percents[i] * 100) / total}%` }));
  }
  return ret;
});

const isBurgerView = computed<boolean>(() => {
  return props.enableViewSwitcher ? activeView.value === "burger" : true;
});

const isColumnView = computed<boolean>(() => {
  return props.enableViewSwitcher && activeView.value === "column";
});

const paginationOptions = computed<number[]>(() => {
  const options = [5, 10, 20, 50];
  if (!options.includes(props.defaultPageSize)) {
    options.push(props.defaultPageSize);
    options.sort((a, b) => a - b);
  }
  return options;
});

const isDark = darkMode;


const dataTablePt = computed(() => {
  return {
    root: {
      class: 'bg-transparent'
    },
    tableContainer: {
      class: 'bg-transparent'
    },
    // table-fixed keeps the columns sized from the header widths alone. Under the default
    // auto layout the browser measures the loaded rows, so every column jumps once the
    // first page arrives — the headers visibly reflow.
    table: {
      class: 'bg-transparent border-separate border-spacing-0 table-fixed'
    },
    header: {
      class: 'hidden'
    },
    bodyRow: {
      class: [
        'bg-transparent',
        isDark.value ? 'border-surface-800 text-surface-200' : 'border-surface-100 text-surface-800'
      ]
    },
    // The empty state renders outside the DataTable (in the flex filler below it),
    // so suppress the built-in empty-message row.
    emptyMessage: {
      class: 'hidden'
    }
  };
});

// a search, a page change and a parent's find() can each start a load before the last one answered, so only the
// latest load's answer, or refusal, is shown
const startFind = latestOnly();

onMounted(() => {
  const urlSearch = (route.query.search as string) || ''
  loading.value = true
  initialSearchCompleted.value = false

  options.value.rows = props.defaultPageSize;

  if (urlSearch) {
    searchText.value = urlSearch;
  }
  reloadFirstPage();
});

watch(
  () => props.search,
  (newVal) => {
    // Parents that two-way bind echo every update:search emit back into this prop;
    // without this guard each keystroke triggers an immediate find() on top of the
    // debounced one from the searchText watch.
    if (newVal === searchText.value) {
      return;
    }
    searchText.value = newVal;
    reloadFirstPage();
  },
  { immediate: true }
);

function emitSearchUpdate(val: string) {
  emit("update:search", val);
}

function addItem() {
  emit("addItem");
}

function onRowClick(event: {
  data: Identifiable<string>;
  index: number;
}) {
  if (showSkeleton.value) {
    return;
  }
  emit("onRowClick", { ...event.data });
}

watch(searchText, (newVal) => {
  emitSearchUpdate(newVal as string);

  if (searchDebounceTimer.value) clearTimeout(searchDebounceTimer.value);
  searchDebounceTimer.value = setTimeout(reloadFirstPage, 400);
});

/** Refetches from the first page, which every change to what the query selects starts over at. */
function reloadFirstPage() {
  options.value.page = 0;
  options.value.first = 0;
  find();
}

function onPaginatorPage(event: PageState) {
  options.value.page = event.page;
  options.value.rows = event.rows;
  options.value.first = event.first;
  find();
}

onBeforeUnmount(() => {
  if (searchDebounceTimer.value) clearTimeout(searchDebounceTimer.value);
});

function onSearchChange() {
  if (searchDebounceTimer.value) clearTimeout(searchDebounceTimer.value);
  searchDebounceTimer.value = setTimeout(reloadFirstPage, 400);
}

function handleCardClick(item: Identifiable<string>, index: number) {
  onRowClick({ data: item, index });
}

function find() {
  const isLatest = startFind();
  if (!loading.value && props.dataSource) {
    loading.value = true;
  }

  const orders: Order[] = sortMeta.value.map(
    (meta) => new Order(String(meta.field), meta.order === -1 ? Direction.DESC : Direction.ASC)
  );

  const pageable = Pageable.create(options.value.page, options.value.rows, {
    orders,
  });
  const queryPromise: Promise<Page<Identifiable<string>>> = searchText.value
    ? props.dataSource.search(searchText.value, pageable)
    : props.dataSource.findAll(pageable);

  queryPromise
    .then((page: Page<Identifiable<string>>) => {
      if (!isLatest()) {
        return;
      }
      const content = page.content ?? [];
      // a page past the first that holds no row is one the list no longer reaches, as after its last row was
      // removed, so the first page is read in its place
      if (content.length === 0 && options.value.page > 0) {
        reloadFirstPage();
        return;
      }
      loading.value = false;
      // A row deleted a moment ago can still come back while the search index catches up; it stays
      // hidden until a load no longer returns it
      const stale = content.filter((row) => row.id != null && removedIds.has(row.id));
      for (const id of [...removedIds]) {
        if (!stale.some((row) => row.id === id)) {
          removedIds.delete(id);
        }
      }
      totalItems.value = Math.max(0, (page.totalElements ?? 0) - stale.length);
      items.value = content.filter((row) => !stale.includes(row));
      initialSearchCompleted.value = true;
      refused.value = false;

      emit("items-count", items.value.length);
    })

    .catch((error: unknown) => {
      debug('Error loading data: %O', error);
      if (!isLatest()) {
        return;
      }
      refused.value = isAuthorizationError(error);
      if (refused.value) {
        // the refusal is shown in place of the rows, so the rows of an earlier load leave with it
        items.value = [];
        totalItems.value = 0;
        emit("items-count", 0);
      }
      loading.value = false;
      initialSearchCompleted.value = true;
    });
}

const removedIds = new Set<string>();

// Takes a deleted row out of view at once, without waiting for the server's next page to agree
function removeRow(id: string) {
  removedIds.add(id);
  const before = items.value.length;
  items.value = items.value.filter((row) => row.id !== id);
  totalItems.value = Math.max(0, totalItems.value - (before - items.value.length));
}

// Shows another list in place of the one shown, as when the page looks at another application: the rows shown
// leave at once, so a failed load shows none of the list before, and the first page is read
function restart() {
  items.value = [];
  totalItems.value = 0;
  reloadFirstPage();
}

// items: the rows the table currently shows, in their order, for a parent that steps through them;
// removeRow(id): takes a row a parent just deleted out of view, and keeps it out of reloads
defineExpose({ find, restart, items, removeRow });
</script>

<template>
  <!-- flex-1 lets the table fill the remaining height when a page provides a flex column
       chain down to here; in a plain block parent the flex classes are inert. min-h-0 runs
       down that chain so the rows scroll inside the shell instead of stretching it past the
       viewport, which would carry the paginator off screen. -->
  <div class="crud-table flex min-h-0 flex-1 flex-col" :class="isDark ? 'crud-table--dark' : 'crud-table--light'">
    <div class="crud-table__toolbar flex items-center justify-between mb-4 gap-2">
      <IconField class="crud-table__search min-w-0 flex-1">
        <InputIcon class="pi pi-search" />
        <InputText
          v-model="searchText"
          class="w-full"
          placeholder="Search"
          size="small"
          name="search"
          autocomplete="off"
          @input="onSearchChange"
          @keyup.enter="find"
        />
      </IconField>

      <div class="crud-table__actions flex items-center gap-2 h-[36px]">
        <!-- the page's own controls for the list, such as filters, beside the search -->
        <slot name="toolbar" />
        <SelectButton
          class="crud-table__view-switcher"
          size="small"
          v-if="enableViewSwitcher"
          v-model="activeView"
          :options="viewOptions"
          optionLabel="value"
          optionValue="value"
          dataKey="value"
        >
          <template #option="slotProps">
            <i :class="slotProps.option.icon"></i>
          </template>
        </SelectButton>
        <Button
          size="small"
          v-if="!disableModifications && isShowAddNew"
          @click="addItem"
          :label="createNewButtonText"
          icon="pi pi-plus"
        />
      </div>
    </div>

    <div class="mb-6 flex min-h-0 flex-1 flex-col">
      <div v-if="isColumnView" class="flex min-h-0 flex-1 flex-col">
        <div
          v-if="displayRows.length > 0"
          class="grid min-h-0 flex-1 auto-rows-min grid-cols-1 gap-4 overflow-y-auto sm:grid-cols-2 lg:grid-cols-3"
        >
          <Card
            v-for="(item, index) in displayRows"
            :key="item.id || index"
            :class="[
              'flex flex-col justify-between border transition-shadow',
              $slots['card.icon'] ? 'h-[184px]' : 'h-[120px]',
              showSkeleton ? '' : 'cursor-pointer',
              isDark
                ? [
                    transparentDarkCards ? 'border-surface-700 bg-transparent text-surface-0 shadow-none' : 'border-surface-700 bg-surface-900 text-surface-0 shadow-none',
                    'hover:shadow-[0_8px_28px_rgba(0,0,0,0.35)]'
                  ]
                : 'border-surface-200 bg-surface-0 text-surface-950 hover:shadow-md'
            ]"
            @click="handleCardClick(item, index)"
          >
            <template #title>
              <Skeleton v-if="showSkeleton" height="1.25rem" width="55%" />
              <template v-else>
                <!-- An optional mark above the card's title, e.g. an application's initials tile -->
                <div v-if="$slots['card.icon']" class="mb-4">
                  <slot name="card.icon" :item="item" :index="index" />
                </div>
                <h3 :class="isDark ? 'text-surface-0 font-semibold' : ''">{{ item?.id }}</h3>
              </template>
            </template>

            <template #content>
              <Skeleton v-if="showSkeleton" height="0.875rem" width="85%" />
              <p v-else :class="['max-h-[46px] overflow-hidden text-sm [display:-webkit-box] [-webkit-box-orient:vertical] [-webkit-line-clamp:2]', isDark ? 'text-surface-400' : 'text-surface-500']">
                {{ item?.description }}
              </p>
            </template>

          </Card>
        </div>
        <div
          v-else-if="!loading"
          :class="['flex flex-1 flex-col items-center justify-center py-20', isDark ? 'text-surface-400' : 'text-surface-500']"
        >
          <NoAccessState v-if="refused" class="w-full max-w-[640px]" />
          <EmptyChartCharacter v-else :title="emptyTitle" :hint="emptyHint" />
        </div>

        <TablePaginator
          v-if="showPagination"
          :first="options.first"
          :rows="options.rows"
          :totalRecords="totalItems"
          :rowsPerPageOptions="paginationOptions"
          @page="onPaginatorPage"
          class="mt-auto pt-4"
        />
      </div>

      <div v-if="isBurgerView" class="flex min-h-0 flex-1 flex-col">
        <div
          :class="[
            'crud-table__table-shell flex min-h-0 flex-col overflow-hidden rounded-lg border transition-colors',
            isDark ? 'border-surface-700 bg-transparent text-surface-0' : 'border-surface-300 bg-transparent text-surface-950'
          ]"
        >
          <DataTable
            :class="[
              'crud-table__datatable',
              { 'datatable-loading': loading },
              displayRows.length > 0 ? 'min-h-0 flex-1' : ''
            ]"
            :pt="dataTablePt"
            :value="displayRows"
            dataKey="id"
            scrollable
            scrollHeight="flex"
            @row-click="onRowClick"
            @mouseover="onTableMouseover"
            lazy
            sortMode="multiple"
            v-model:multiSortMeta="sortMeta"
            @sort="reloadFirstPage"
            :rowClass="getRowClass"
          >
            <Column
              v-for="col in computedHeaders"
              :key="col.field"
              :field="col.field"
              :header="col.header"
              :sortable="col.sortable !== false"
              :style="{ width: col.width }"
              :headerStyle="col.centered ? { textAlign: 'center' } : {}"
              :headerClass="col.optional ? 'hidden md:table-cell' : undefined"
              :bodyClass="col.optional ? 'hidden md:table-cell' : undefined"
            >
              <template #body="slotProps">
                <div :class="['flex min-h-6 items-center', col.centered ? 'w-full justify-center' : '']">
                  <Skeleton v-if="showSkeleton" height="0.875rem" width="60%" />
                  <!-- min-w-0 lets this shrink below its min-content width. A plain value is cut
                       off with an ellipsis inside its column and its title shows it whole; a
                       slotted cell (a tag, a link, a button) keeps its natural width instead of
                       being clipped. -->
                  <div v-else :class="['min-w-0 font-mono text-[0.8125rem] leading-5', $slots[`item.${col.field}`] ? '' : 'truncate']">
                    <slot :name="`item.${col.field}`" :item="slotProps.data" :index="slotProps.index">
                      <span v-tooltip.top="String(slotProps.data[col.field] ?? '')">{{ slotProps.data[col.field] }}</span>
                    </slot>
                  </div>
                </div>
              </template>
            </Column>

            <Column v-if="hasRowMenu" header="" :style="{ width: ROW_MENU_COLUMN_WIDTH }">
              <template #body="slotProps">
                <!-- The button's own inset is pulled into the cell's padding, so its dots sit the
                     table's 1.25rem in from the edge, as the first column's text does -->
                <div class="flex min-h-6 w-full items-center justify-end">
                  <Skeleton v-if="showSkeleton" shape="circle" size="1.25rem" />
                  <template v-else-if="rowMenuItems(slotProps.data).length > 0">
                    <Button
                      icon="pi pi-ellipsis-v"
                      size="small"
                      class="!-mr-[0.72rem] !h-6 !w-6"
                      @click.stop="(event) => toggleRowMenu(event, slotProps.data.id)"
                      aria-haspopup="true"
                      :aria-controls="'action_menu_' + slotProps.data.id"
                      type="button"
                      severity="secondary"
                      variant="text"
                    />
                    <Menu
                      :ref="(el) => (rowMenus[slotProps.data.id] = el)"
                      :model="rowMenuItems(slotProps.data)"
                      :popup="true"
                      :id="'action_menu_' + slotProps.data.id"
                    />
                  </template>
                </div>
              </template>
            </Column>
          </DataTable>

          <!-- Centered in the space under the header row, which the table leaves free only
               when it has no rows to scroll. -->
          <div
            v-if="!loading && items.length === 0"
            :class="['flex flex-1 items-center justify-center', isDark ? 'text-surface-400' : 'text-surface-500']"
          >
            <NoAccessState v-if="refused" class="my-16 w-full max-w-[640px]" />
            <EmptyChartCharacter v-else class="py-16" :title="emptyTitle" :hint="emptyHint" />
          </div>
        </div>

        <TablePaginator
          v-if="showPagination"
          :first="options.first"
          :rows="options.rows"
          :totalRecords="totalItems"
          :rowsPerPageOptions="paginationOptions"
          @page="onPaginatorPage"
          class="pb-[0.875rem] pt-3"
        />
      </div>
    </div>

    <ConfirmDialog />
  </div>
</template>

<style>
/* With no controls beside it, the search runs the full width of the table below */
.crud-table__actions:empty {
  display: none;
}

/* Status tags read as part of the row's monospace data */
.crud-table__datatable .p-tag {
  font-family: var(--font-mono);
}

/* The shell's border closes the table, so the last row draws no line of its own */
.crud-table__table-shell .p-datatable-tbody > tr:last-child > td {
  border-bottom-width: 0;
}

.p-datatable-paginator-bottom {
  border: none !important;
  box-shadow: none !important;
}

.crud-table--light .crud-table__view-switcher.p-selectbutton {
  border-radius: var(--p-form-field-border-radius);
  border: 1px solid var(--p-form-field-border-color);
  background: var(--p-surface-50);
}

.crud-table--light .crud-table__view-switcher .p-togglebutton {
  border: none;
  background: transparent;
  color: var(--p-surface-500);
}

.crud-table--light .crud-table__view-switcher .p-togglebutton.p-togglebutton-checked {
  background: var(--p-surface-0);
  color: var(--p-surface-950);
}

html.dark .p-selectbutton {
  border-radius: var(--p-form-field-border-radius);
  border: 1px solid var(--p-form-field-border-color);
  background: var(--p-surface-900);
}

html.dark .p-selectbutton .p-togglebutton {
  border: none;
  background: transparent;
  color: var(--p-surface-400);
}

html.dark .p-selectbutton .p-togglebutton.p-togglebutton-checked {
  background: var(--p-surface-800);
  color: var(--p-surface-0);
}

html.dark .p-paginator .p-paginator-page,
html.dark .p-paginator .p-paginator-next,
html.dark .p-paginator .p-paginator-prev,
html.dark .p-paginator .p-paginator-first,
html.dark .p-paginator .p-paginator-last {
  color: var(--p-surface-300) !important;
}

.dynamic-hover:hover {
  cursor: pointer;
  background-color: var(--p-surface-100) !important;
  transition: background-color 0.3s ease !important;
}

html.dark .dynamic-hover:hover {
  background-color: var(--p-surface-800) !important;
}

/* The row a drawer is showing keeps the selected-row grey as the drawer steps through the list */
.crud-table__row--selected,
.crud-table__row--selected:hover {
  background-color: var(--p-datatable-row-selected-background) !important;
}
</style>
