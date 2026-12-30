import { setClarityConsent } from '~/utils/clarity'
import { setGoogleAnalyticsConsent } from '~/utils/googleAnalytics'
import { setHubSpotConsent } from '~/utils/hubspot'
import { setLandingTagsConsent } from '~/utils/landingTags'
import { setMetaPixelConsent } from '~/utils/metaPixel'

/**
 * The cookie holding the visitor's choice. It is set on the site's own domain and its subdomains, so the
 * Kinotic Cloud portal at portal.kinotic.ai applies the same choice; the portal reads it by this name.
 */
export const CONSENT_COOKIE = 'kinotic-consent'

// The banner asks again once a year.
const CONSENT_MAX_AGE_SECONDS = 365 * 24 * 60 * 60

/** A visitor's choice for each optional cookie category. Necessary storage is always on. */
export interface ConsentChoice {
  analytics: boolean
  marketing: boolean
  /**
   * True while the visitor has opted out of sharing through the footer's "Do Not Sell or Share My Personal
   * Information" link and has not allowed Marketing since. Written only when true, so a cookie saved before the
   * flag existed, or without an opt-out, keeps its old shape.
   */
  sharingOptOut?: boolean
}

/** The choice in effect before a visitor decides: every optional category off. */
export const NO_CONSENT: ConsentChoice = { analytics: false, marketing: false }

/**
 * The choice a dialog or banner button saves, with a recorded sharing opt-out kept while Marketing stays off.
 * Allowing Marketing opts the visitor back in to sharing, which clears the opt-out.
 */
export function withSharingOptOut(choice: ConsentChoice, previous: ConsentChoice | null): ConsentChoice {
  const ret: ConsentChoice = { analytics: choice.analytics, marketing: choice.marketing }
  if (!choice.marketing && (choice.sharingOptOut === true || previous?.sharingOptOut === true)) {
    ret.sharingOptOut = true
  }
  return ret
}

/** Returns the visitor's saved choice, or null when they have not chosen yet. */
export function readConsent(): ConsentChoice | null {
  const prefix = `${CONSENT_COOKIE}=`
  const stored = document.cookie.split('; ').find(cookie => cookie.startsWith(prefix))?.slice(prefix.length)

  let choice: ConsentChoice | null = null
  if (stored) {
    try {
      const parsed = JSON.parse(decodeURIComponent(stored))
      if (typeof parsed?.analytics === 'boolean' && typeof parsed?.marketing === 'boolean') {
        choice = { analytics: parsed.analytics, marketing: parsed.marketing }
        if (parsed.sharingOptOut === true) {
          choice.sharingOptOut = true
        }
      }
    } catch {
      // An unreadable value counts as no choice, so the banner asks again.
    }
  }
  return choice
}

/** Saves the visitor's choice for later visits to the site and the Kinotic Cloud portal. */
export function persistConsent(choice: ConsentChoice): void {
  const { hostname, protocol } = window.location
  // A Domain attribute shares the cookie with subdomains; a single-label host such as localhost cannot take one.
  const domain = hostname.includes('.') ? `; Domain=${hostname}` : ''
  const secure = protocol === 'https:' ? '; Secure' : ''
  const stored: ConsentChoice = { analytics: choice.analytics, marketing: choice.marketing }
  if (choice.sharingOptOut === true && !choice.marketing) {
    stored.sharingOptOut = true
  }
  document.cookie = `${CONSENT_COOKIE}=${encodeURIComponent(JSON.stringify(stored))}; Path=/; `
    + `Max-Age=${CONSENT_MAX_AGE_SECONDS}; SameSite=Lax${domain}${secure}`
}

/**
 * Matches each provider to the visitor's choice: grants or revokes analytics and advertising storage for Clarity,
 * Google Analytics and HubSpot, sets whether the Meta Pixel runs in Meta's Limited Data Use mode, and keeps or deletes
 * the campaign tags' cookie.
 */
export function applyConsent(choice: ConsentChoice): void {
  setClarityConsent(choice)
  setGoogleAnalyticsConsent(choice)
  setHubSpotConsent(choice)
  setMetaPixelConsent(choice)
  setLandingTagsConsent(choice)
}
