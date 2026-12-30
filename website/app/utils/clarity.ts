import Clarity from '@microsoft/clarity'
import type { ConsentChoice } from '~/utils/consent'

let projectId = ''
let clarityInitialized = false
let analyticsConsentGranted = false

/** Remembers the Clarity project id. Clarity loads only once the visitor allows Analytics; see setClarityConsent. */
export function initClarity(id: string): void {
  projectId = id
}

/**
 * Loads Clarity the first time the visitor allows Analytics, then grants or revokes its analytics storage and
 * its link to Microsoft Advertising to match the choice. Until then Clarity's script is not loaded and records
 * nothing. A Clarity that has loaded cannot be unloaded, so turning Analytics off afterwards holds it with
 * its consent API.
 */
export function setClarityConsent(choice: ConsentChoice): void {
  analyticsConsentGranted = choice.analytics
  if (!clarityInitialized) {
    if (!choice.analytics || !projectId || typeof window === 'undefined') return
    clarityInitialized = true
    Clarity.init(projectId)
  }
  Clarity.consentV2({
    ad_Storage: choice.marketing ? 'granted' : 'denied',
    analytics_Storage: choice.analytics ? 'granted' : 'denied',
  })
}

/** Records a website interaction, tagging the session with any given tags, when the visitor has allowed Analytics. */
export function trackClarityEvent(name: string, tags?: Record<string, string>): void {
  if (!clarityInitialized || !analyticsConsentGranted) return
  try {
    for (const [key, value] of Object.entries(tags ?? {})) Clarity.setTag(key, value)
    Clarity.event(name)
  } catch {
    // Analytics must not interrupt the visitor's action when the provider is unavailable.
  }
}
