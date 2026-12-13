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
}

let fbq: Fbq | null = null

// Meta's base code: a queueing fbq stub that fbevents.js replays and replaces once it loads.
function loadMetaPixel(): Fbq {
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

  stub('init', PIXEL_ID)
  stub('track', 'PageView')

  const script = document.createElement('script')
  script.async = true
  script.src = 'https://connect.facebook.net/en_US/fbevents.js'
  document.head.appendChild(script)
  return stub
}

/** Loads the Meta Pixel the first time the visitor allows Marketing, and pauses or resumes it when that choice changes. */
export function setMetaPixelConsent(choice: ConsentChoice): void {
  if (fbq) fbq('consent', choice.marketing ? 'grant' : 'revoke')
  else if (choice.marketing) fbq = loadMetaPixel()
}
