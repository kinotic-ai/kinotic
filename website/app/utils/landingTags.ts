/**
 * The cookie holding the campaign tags of the link that first brought the visitor to the site. It is set on the
 * site's own domain and its subdomains, so the Kinotic Cloud portal reads it by this name at sign-up and records
 * which campaign the organization came from.
 */
const LANDING_TAGS_COOKIE = 'kinotic-utm'
const MAX_AGE_SECONDS = 90 * 24 * 60 * 60
const TAGS = ['utm_source', 'utm_medium', 'utm_campaign', 'utm_content', 'utm_term',
  'fbclid', 'fb_campaign_id', 'fb_adset_id', 'fb_ad_id']
// The longest value of each tag the sign-up records
const MAX_TAG_LENGTH = 200
const MAX_CLICK_ID_LENGTH = 500
// Browsers drop a cookie whose name and value pass 4096 bytes together
const MAX_COOKIE_LENGTH = 4000

function encode(tags: Record<string, string>): string {
  return encodeURIComponent(JSON.stringify(tags))
}

/** Saves the campaign tags of the page's URL, unless an earlier visit's are still kept or the URL has none. */
export function saveLandingTags(): void {
  if (document.cookie.split('; ').some(cookie => cookie.startsWith(`${LANDING_TAGS_COOKIE}=`))) return
  const params = new URLSearchParams(window.location.search)
  const tags: Record<string, string> = {}
  for (const tag of TAGS) {
    const value = params.get(tag)
    if (value && value.length <= (tag === 'fbclid' ? MAX_CLICK_ID_LENGTH : MAX_TAG_LENGTH)) {
      tags[tag] = value
      if (encode(tags).length > MAX_COOKIE_LENGTH) {
        delete tags[tag]
      }
    }
  }
  if (Object.keys(tags).length === 0) return
  const { hostname, protocol } = window.location
  // A Domain attribute shares the cookie with subdomains; a single-label host such as localhost cannot take one.
  const domain = hostname.includes('.') ? `; Domain=${hostname}` : ''
  const secure = protocol === 'https:' ? '; Secure' : ''
  document.cookie = `${LANDING_TAGS_COOKIE}=${encode(tags)}; Path=/; `
    + `Max-Age=${MAX_AGE_SECONDS}; SameSite=Lax${domain}${secure}`
}
