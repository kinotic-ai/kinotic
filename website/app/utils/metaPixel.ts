import type { ConsentChoice } from '~/utils/consent'

const PIXEL_ID = '1189322826767602'

type Fbq = ((...args: unknown[]) => void) & {
  callMethod?: (...args: unknown[]) => void
  queue: unknown[]
  push: Fbq
  loaded: boolean
  version: string
}

declare global {
  interface Window {
    fbq?: Fbq
    _fbq?: Fbq
  }
  interface Navigator {
    /** Set to true when the browser sends the Global Privacy Control signal. */
    globalPrivacyControl?: boolean
  }
}

/**
 * Where the visitor is, from /api/geo. 'optIn' is an opt-in-only state (see OPT_IN_REGIONS). 'us' is the United
 * States outside those states. 'unknown' is a failed lookup or a location Cloudflare could not place to a state.
 */
type Region = 'optIn' | 'us' | 'elsewhere' | 'unknown'

/** What the pixel does for a visitor's choice and region: whether it may send events, and in Limited Data Use mode or not. */
interface Plan {
  send: boolean
  limitedDataUse: boolean
}

// Ads run only in the United States, and these states get the pixel only after the visitor allows Marketing,
// so the pixel runs without Marketing only for a visitor positively placed in the US outside them.
// Add a state's ISO 3166-2 code here to give it the same treatment as California and Pennsylvania.
const OPT_IN_REGIONS = ['CA', 'PA']
const GEO_URL = '/api/geo'
const GEO_TIMEOUT_MS = 5000

let fbq: Fbq | null = null
// Whether the pixel is held back with fbq('consent', 'revoke'). A paused pixel sends nothing.
let paused = false
// The data processing options last sent, so an unchanged mode is not sent again.
let limitedDataUse: boolean | null = null

let choice: ConsentChoice | null = null
// null until the lookup finishes.
let region: Region | null = null
let regionLookupStarted = false

/** Asks the site's Worker for the visitor's country and state. Any failure is 'unknown'. */
async function lookUpRegion(): Promise<Region> {
  try {
    const response = await fetch(GEO_URL, { cache: 'no-store', credentials: 'omit', signal: AbortSignal.timeout(GEO_TIMEOUT_MS) })
    if (!response.ok) return 'unknown'
    const { country, region: state } = await response.json() as { country?: string | null, region?: string | null }
    if (!country) return 'unknown'
    if (country !== 'US') return 'elsewhere'
    if (!state) return 'unknown'
    return OPT_IN_REGIONS.includes(state) ? 'optIn' : 'us'
  } catch {
    return 'unknown'
  }
}

/**
 * Decides what the pixel may do. With Marketing on, it sends for everyone except visitors in an opt-in-only
 * state whose browser sends a Global Privacy Control signal, which those states treat as an opt-out; anywhere
 * else that signal only turns Limited Data Use on. With Marketing off, it sends only for a visitor in the
 * US outside those states, in Limited Data Use mode. An unknown region never sends without Marketing.
 */
function plan(current: ConsentChoice, where: Region | null): Plan {
  const privacySignal = navigator.globalPrivacyControl === true
  if (current.marketing && !privacySignal) return { send: true, limitedDataUse: false }
  // Marketing is off or the browser opts out, so the visitor's location decides.
  if (where === 'us' || (where === 'elsewhere' && current.marketing)) return { send: true, limitedDataUse: true }
  return { send: false, limitedDataUse: true }
}

// Country 0 and state 0 let Meta decide the visitor's location from their IP address.
function setDataProcessingOptions(limited: boolean): void {
  if (!fbq || limited === limitedDataUse) return
  limitedDataUse = limited
  if (limited) fbq('dataProcessingOptions', ['LDU'], 0, 0)
  else fbq('dataProcessingOptions', [])
}

// Meta's base code: a queueing fbq stub that fbevents.js replays and replaces once it loads.
// It records a PageView for the first page; fbevents.js then sends one for each in-site navigation.
function loadMetaPixel(limited: boolean): void {
  const stub = function () {
    // eslint-disable-next-line prefer-rest-params
    if (stub.callMethod) stub.callMethod.apply(stub, arguments as unknown as unknown[])
    // eslint-disable-next-line prefer-rest-params
    else stub.queue.push(arguments)
  } as Fbq
  stub.push = stub
  stub.loaded = true
  stub.version = '2.0'
  stub.queue = []
  window.fbq = stub
  window._fbq = stub
  fbq = stub

  // Turns off automatic configuration, including the automatic advanced matching that reads form fields.
  stub('set', 'autoConfig', false, PIXEL_ID)
  setDataProcessingOptions(limited)
  // No user data is passed to init, so the pixel does no advanced matching.
  stub('init', PIXEL_ID)
  stub('track', 'PageView')

  const script = document.createElement('script')
  script.async = true
  script.src = 'https://connect.facebook.net/en_US/fbevents.js'
  document.head.appendChild(script)
}

// Brings the pixel in line with the latest choice and region.
function update(): void {
  if (!choice) return
  const { send, limitedDataUse: limited } = plan(choice, region)
  if (send) {
    if (!fbq) loadMetaPixel(limited)
    else {
      setDataProcessingOptions(limited)
      if (paused) fbq('consent', 'grant')
      paused = false
    }
  } else if (fbq && !paused) {
    // A pixel that is already running cannot be unloaded, so it is held back for the rest of the visit,
    // and the next page load does not load it.
    fbq('consent', 'revoke')
    paused = true
  }
}

/**
 * Loads the Meta Pixel when the visitor's choice and region allow it, and keeps it in step as the choice
 * changes. A visitor who has not allowed Marketing gets the pixel only once the site knows they are in the
 * US outside the opt-in-only states, so a failed or unfinished lookup keeps it off.
 */
export function setMetaPixelConsent(next: ConsentChoice): void {
  if (typeof window === 'undefined') return
  choice = next
  update()
  if (regionLookupStarted) return
  regionLookupStarted = true
  void lookUpRegion().then((found) => {
    region = found
    update()
  })
}

/**
 * Records a custom event, such as the StartFreeBeta click on a sign-up link, with fbq('trackCustom'). Sends nothing
 * when the pixel is not loaded or is held back, so it follows the same choice and location rules as PageView.
 */
export function trackMetaPixelCustomEvent(name: string, params: Record<string, string>): void {
  if (!fbq || paused) return
  fbq('trackCustom', name, params)
}
