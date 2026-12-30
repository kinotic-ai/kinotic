import { ref, watch, type Ref } from 'vue'
import { Kinotic, type Page, Pageable } from '@kinotic-ai/core'
import { isAuthorizationError, latestOnly } from '@kinotic-ai/frontend-common'
import type { DefinitionOption } from './applicationResources'

// the pickers list the first page of the application's published definitions and of its tenants, which covers an
// application of a few hundred of each; a definition beyond them is shown by its id, and a tenant's id can be typed
const PICKER_PAGE_SIZE = 500

/**
 * What an application's access pages name a grant's resource by: its published entity definitions and the
 * tenants its administrators created. A list the caller may not read is left empty, so a caller who may read
 * access but not the definitions or the tenants still sees the page, with a definition named by its id and a
 * tenant's id typed; any other failure is kept for the page to show.
 *
 * @param applicationId reads the application; read again when it changes, so a page that switches application in
 *                      place names the resources of the application it switched to
 */
export function useApplicationResources(applicationId: () => string | undefined): {
  definitions: Ref<DefinitionOption[]>
  tenants: Ref<string[]>
  /** Whether the lists of the application now shown are read. */
  loaded: Ref<boolean>
  failure: Ref<unknown>
} {
  const definitions = ref<DefinitionOption[]>([])
  const tenants = ref<string[]>([])
  const loaded = ref(false)
  const failure = ref<unknown>(null)
  const startLoad = latestOnly()

  watch(applicationId, async id => {
    const isLatest = startLoad()
    loaded.value = false
    failure.value = null
    definitions.value = []
    tenants.value = []
    if (id) {
      try {
        const [published, created] = await Promise.all([
          pickable(Kinotic.entityDefinitions.findAllPublishedForApplication(id, Pageable.create(0, PICKER_PAGE_SIZE))),
          pickable(Kinotic.tenants.findAllForApplication(id, Pageable.create(0, PICKER_PAGE_SIZE)))
        ])
        if (isLatest()) {
          definitions.value = published.flatMap(entity => entity.id ? [{ id: entity.id, name: entity.name, ofApplication: entity.multiTenancyType === 'NONE' }] : [])
          tenants.value = created.flatMap(tenant => tenant.id ? [tenant.id] : [])
        }
      } catch (err) {
        if (isLatest()) {
          failure.value = err
        }
      }
    }
    if (isLatest()) {
      loaded.value = true
    }
  }, { immediate: true })

  return { definitions, tenants, loaded, failure }
}

async function pickable<T>(page: Promise<Page<T>>): Promise<T[]> {
  let ret: T[] = []
  try {
    ret = (await page).content ?? []
  } catch (err) {
    if (!isAuthorizationError(err)) {
      throw err
    }
  }
  return ret
}
