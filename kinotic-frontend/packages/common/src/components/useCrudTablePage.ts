import { computed, ref, useTemplateRef } from 'vue'
import { useToast } from 'primevue/usetoast'
import {
  FunctionalIterablePage,
  type IDataSource,
  type IterablePage,
  type Page,
  type Pageable
} from '@kinotic-ai/core'
import CrudTable from './CrudTable.vue'
import type { DescriptiveIdentifiable } from '../types/DescriptiveIdentifiable'
import { showErrorToast } from '../util/helpers'

/** The load signature a CrudTable page supplies: one page of rows, optionally filtered. */
export type PageLoader = (pageable: Pageable, searchText: string | null) => Promise<IterablePage<DescriptiveIdentifiable>>

/**
 * The state and behavior every CrudTable management page shares: {@link refreshTable}, which reads
 * the page shown again, {@link restartTable}, which shows another list from its first page, the
 * search model, a dataSource delegating to the page's load function, {@link run} — a
 * mutation wrapped in success/failure toasts, refreshing on success — shownRows, the rows
 * the table currently shows in their order, and {@link removeRow}, which takes a row the page
 * just deleted out of view before the server's next page reflects it.
 *
 * The page's CrudTable must carry `ref="crudTable"` for refreshes to reach it.
 */
export function useCrudTablePage(load: PageLoader) {
  const toast = useToast()
  const crudTable = useTemplateRef<InstanceType<typeof CrudTable>>('crudTable')
  const tableSearch = ref('')

  const dataSource = computed<IDataSource<DescriptiveIdentifiable>>(() => ({
    findAll: (pageable: Pageable) => load(pageable, null),
    search: (searchText: string, pageable: Pageable) => load(pageable, searchText)
  }))

  const shownRows = computed<DescriptiveIdentifiable[]>(() => crudTable.value?.items ?? [])

  function refreshTable() {
    crudTable.value?.find()
  }

  function restartTable() {
    crudTable.value?.restart()
  }

  function removeRow(id: string) {
    crudTable.value?.removeRow(id)
  }

  async function run(action: () => Promise<void>, successMessage: string, failureMessage: string) {
    try {
      await action()
      toast.add({ severity: 'success', summary: successMessage, life: 4000 })
      refreshTable()
    } catch (err) {
      showErrorToast(toast, failureMessage, err, { life: 8000 })
    }
  }

  return { tableSearch, dataSource, refreshTable, restartTable, run, shownRows, removeRow }
}

/**
 * Builds a {@link PageLoader} for services without server-side search: fetches a page of
 * DTOs, maps them to rows, filters client-side over the given row fields, and re-wraps the
 * page so paging keeps the active search. Suits small collections, where filtering the
 * fetched page suffices.
 */
export function filteredPageLoader<D, Row extends DescriptiveIdentifiable>(
  fetchPage: (pageable: Pageable) => Promise<Page<D>>,
  toRow: (dto: D) => Row,
  searchFields: (row: Row) => (string | null)[]
): PageLoader {
  async function load(pageable: Pageable, searchText: string | null): Promise<IterablePage<DescriptiveIdentifiable>> {
    const dtoPage = await fetchPage(pageable)
    let rows = (dtoPage.content ?? []).map(toRow)
    if (searchText) {
      const needle = searchText.trim().toLowerCase()
      rows = rows.filter(row => searchFields(row).some(field => (field ?? '').toLowerCase().includes(needle)))
    }
    const page: Page<DescriptiveIdentifiable> = {
      content: rows,
      totalElements: searchText ? rows.length : dtoPage.totalElements ?? rows.length,
      cursor: undefined
    }
    return new FunctionalIterablePage(pageable, page, (next: Pageable) => load(next, searchText))
  }
  return load
}

/**
 * Builds a {@link PageLoader} for a list its service answers whole: reads every row, keeps the ones matching the
 * search over the given row fields, and answers the page asked for.
 */
export function listPageLoader<Row extends DescriptiveIdentifiable>(
  fetchRows: () => Promise<Row[]>,
  searchFields: (row: Row) => (string | null | undefined)[]
): PageLoader {
  async function load(pageable: Pageable, searchText: string | null): Promise<IterablePage<DescriptiveIdentifiable>> {
    let rows = await fetchRows()
    if (searchText) {
      const needle = searchText.trim().toLowerCase()
      rows = rows.filter(row => searchFields(row).some(field => (field ?? '').toLowerCase().includes(needle)))
    }
    const start = pageNumberOf(pageable) * pageable.pageSize
    const page: Page<DescriptiveIdentifiable> = {
      content: rows.slice(start, start + pageable.pageSize),
      totalElements: rows.length,
      cursor: undefined
    }
    return new FunctionalIterablePage(pageable, page, (next: Pageable) => load(next, searchText))
  }
  return load
}

/** The zero-based page an offset pageable asks for; the first page for a cursor pageable. */
export function pageNumberOf(pageable: Pageable): number {
  return (pageable as Pageable & { pageNumber?: number }).pageNumber ?? 0
}

/** Severity of an identity status badge: Active is in good standing, Pending not yet signed in, the rest cut off. */
export function statusSeverity(status: string): string {
  let ret: string
  if (status === 'Active') {
    ret = 'success'
  } else if (status === 'Pending') {
    ret = 'info'
  } else {
    ret = 'danger'
  }
  return ret
}
