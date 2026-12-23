import type { ConsentChoice } from '~/utils/consent'

/**
 * The cookie holding the campaign tags of the link that first brought the visitor to the site, kept while they allow
 * Marketing. It is set on the site's own domain and its subdomains, so the Kinotic Cloud portal reads it by this name
 * at sign-up and records which campaign the organization came from.
 */
const LANDING_TAGS_COOKIE = 'kinotic-utm'
const MAX_AGE_SECONDS = 90 * 24 * 60 * 60
const CLICK_ID = 'fbclid'
// What names the ad, which is the same for everyone who followed its link
const AD_TAGS = ['utm_source', 'utm_medium', 'utm_campaign', 'utm_content', 'utm_term',
  'fb_campaign_id', 'fb_adset_id', 'fb_ad_id']
// The longest value of each tag the sign-up records
const MAX_TAG_LENGTH = 200
const MAX_CLICK_ID_LENGTH = 500
// Browsers drop a cookie whose name and value pass 4096 bytes together
const MAX_COOKIE_LENGTH = 4000
const SIGNUP_URL = 'https://portal.kinotic.ai/signup'

// The tags of the page the visitor landed on, held in memory until they leave the site
const landingTags: Record<string, string> = {}

function encode(tags: Record<string, string>): string {
  return encodeURIComponent(JSON.stringify(tags))
}

function writeCookie(value: string, maxAgeSeconds: number): void {
  const { hostname, protocol } = window.location
  // A Domain attribute shares the cookie with subdomains; a single-label host such as localhost cannot take one.
  const domain = hostname.includes('.') ? `; Domain=${hostname}` : ''
  const secure = protocol === 'https:' ? '; Secure' : ''
  document.cookie = `${LANDING_TAGS_COOKIE}=${value}; Path=/; Max-Age=${maxAgeSeconds}; SameSite=Lax${domain}${secure}`
}

// Names the ad on a sign-up link as it is followed, so the portal knows it without anything kept in the browser
function tagSignUpLink(event: MouseEvent): void {
  const link = (event.target as Element | null)?.closest?.<HTMLAnchorElement>(`a[href^="${SIGNUP_URL}"]`)
  if (!link) return
  const url = new URL(link.href)
  for (const tag of AD_TAGS) {
    if (landingTags[tag]) url.searchParams.set(tag, landingTags[tag])
  }
  link.href = url.href
}

/** Reads the campaign tags of the page the visitor landed on, and passes the ones naming the ad on with every sign-up link. */
export function readLandingTags(): void {
  const params = new URLSearchParams(window.location.search)
  for (const tag of [...AD_TAGS, CLICK_ID]) {
    const value = params.get(tag)
    if (value && value.length <= (tag === CLICK_ID ? MAX_CLICK_ID_LENGTH : MAX_TAG_LENGTH)) {
      landingTags[tag] = value
      if (encode(landingTags).length > MAX_COOKIE_LENGTH) {
        delete landingTags[tag]
      }
    }
  }
  // in the capture phase, before anything else follows the link; a middle click fires auxclick instead of click
  document.addEventListener('click', tagSignUpLink, true)
  document.addEventListener('auxclick', tagSignUpLink, true)
}

/**
 * Keeps the landing page's tags in the cookie while the visitor allows Marketing, unless an earlier visit's are still
 * kept, and deletes the cookie once they do not.
 */
export function setLandingTagsConsent(choice: ConsentChoice): void {
  const kept = document.cookie.split('; ').some(cookie => cookie.startsWith(`${LANDING_TAGS_COOKIE}=`))
  if (!choice.marketing) {
    if (kept) writeCookie('', 0)
  } else if (!kept && Object.keys(landingTags).length > 0) {
    writeCookie(encode(landingTags), MAX_AGE_SECONDS)
  }
}
