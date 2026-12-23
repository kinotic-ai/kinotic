import type { ConsentChoice } from '~/utils/consent'

// The tracking code for HubSpot account 248135517, which also receives the contact form's submissions.
const TRACKING_SCRIPT_URL = 'https://js-na2.hs-scripts.com/248135517.js'

declare global {
  interface Window {
    _hsp?: unknown[]
    disableHubSpotCookieBanner?: boolean
  }
}

let loaded = false

function pushPrivacyCommand(command: unknown[]): void {
  window._hsp = window._hsp || []
  window._hsp.push(command)
}

/**
 * Loads the HubSpot tracking code the first time the visitor allows Analytics, and passes each later choice
 * to it: Analytics as HubSpot's analytics consent and Marketing as its advertisement consent. Turning Analytics
 * off after it has loaded deletes HubSpot's tracking cookies, since the script cannot be unloaded.
 */
export function setHubSpotConsent(choice: ConsentChoice): void {
  if (typeof window === 'undefined') return
  if (!loaded && !choice.analytics) return

  pushPrivacyCommand(['setHubSpotConsent', {
    analytics: choice.analytics,
    advertisement: choice.marketing,
    functionality: true,
  }])

  if (!loaded) {
    loaded = true
    // The site's own banner collects consent, so HubSpot's banner stays off. HubSpot reads this flag when its
    // script loads, and replays the queued consent from window._hsp.
    window.disableHubSpotCookieBanner = true
    const script = document.createElement('script')
    script.id = 'hs-script-loader'
    script.async = true
    script.src = TRACKING_SCRIPT_URL
    document.head.appendChild(script)
  } else if (!choice.analytics) {
    pushPrivacyCommand(['revokeCookieConsent'])
  }
}
