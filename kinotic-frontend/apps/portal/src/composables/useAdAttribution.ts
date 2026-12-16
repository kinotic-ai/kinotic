/**
 * What the browser knows about a sign-up that Meta's Conversions API can use, sent as `adAttribution` with the
 * request that creates the organization; the management server reports the sign-up to Meta under its own rules
 * (MetaConversionPolicy). It carries Meta's `_fbc` and `_fbp` cookies, which the
 * website's pixel sets on the parent domain, the visitor's Marketing choice from the website's cookie banner, whether
 * the visitor used the website footer's "Do Not Sell or Share My Personal Information" link, whether the browser sends
 * Global Privacy Control, the visitor's country, region and IP address from the website's /api/geo, and the UTM tags
 * of the link that first brought the visitor to the website. Never a name, email address or phone number.
 */

// Written by the Kinotic website's cookie banner (website/app/utils/consent.ts) on the parent domain.
const CONSENT_COOKIE = 'kinotic-consent'
// Written by the Kinotic website on the parent domain from the first landing URL that carried utm_* parameters.
const UTM_COOKIE = 'kinotic-utm'
const GEO_URL = 'https://kinotic.ai/api/geo'
const GEO_TIMEOUT_MS = 3000

/** The `adAttribution` of a sign-up completion request. */
export interface AdAttribution {
  fbc: string | null
  fbp: string | null
  marketing: boolean
  sharingOptOut: boolean
  globalPrivacyControl: boolean
  country: string | null
  region: string | null
  clientIp: string | null
  utm: UtmTags | null
}

/** The UTM tags of the link that first brought the visitor to the website. */
export interface UtmTags {
  source: string | null
  medium: string | null
  campaign: string | null
  content: string | null
  term: string | null
}

function readCookie(name: string): string | null {
  const prefix = name + '='
  const entry = document.cookie.split('; ').find(c => c.startsWith(prefix))
  if (!entry) return null
  try {
    return decodeURIComponent(entry.slice(prefix.length))
  } catch {
    return null
  }
}

// The Marketing choice and the sharing opt-out from the consent cookie; both false without a readable cookie.
function readConsent(): { marketing: boolean, sharingOptOut: boolean } {
  const ret = { marketing: false, sharingOptOut: false }
  const raw = readCookie(CONSENT_COOKIE)
  if (raw) {
    try {
      const parsed = JSON.parse(raw) as { marketing?: unknown, sharingOptOut?: unknown }
      ret.marketing = parsed.marketing === true
      ret.sharingOptOut = parsed.sharingOptOut === true
    } catch {
      // an unreadable value allows nothing and records no opt-out
    }
  }
  return ret
}

// The tags from the UTM cookie; null without a readable cookie or when it carries no tag.
function readUtmTags(): UtmTags | null {
  let ret: UtmTags | null = null
  const raw = readCookie(UTM_COOKIE)
  if (raw) {
    try {
      const parsed = JSON.parse(raw) as Record<string, unknown>
      const str = (v: unknown) => (typeof v === 'string' && v.length > 0 ? v : null)
      const tags: UtmTags = {
        source: str(parsed.utm_source),
        medium: str(parsed.utm_medium),
        campaign: str(parsed.utm_campaign),
        content: str(parsed.utm_content),
        term: str(parsed.utm_term),
      }
      if (Object.values(tags).some(tag => tag !== null)) {
        ret = tags
      }
    } catch {
      // an unreadable value names no campaign
    }
  }
  return ret
}

interface Geo {
  country: string | null
  region: string | null
  clientIp: string | null
}

// An unknown location when the website cannot be asked.
async function lookUpGeo(): Promise<Geo> {
  const unknown: Geo = { country: null, region: null, clientIp: null }
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), GEO_TIMEOUT_MS)
  try {
    const response = await fetch(GEO_URL, { credentials: 'omit', cache: 'no-store', signal: controller.signal })
    if (!response.ok) return unknown
    const body = await response.json() as Partial<Record<keyof Geo, unknown>>
    const str = (v: unknown) => (typeof v === 'string' ? v : null)
    return { country: str(body.country), region: str(body.region), clientIp: str(body.clientIp) }
  } catch {
    return unknown
  } finally {
    clearTimeout(timer)
  }
}

/** Collects the sign-up's `adAttribution`; never fails, and gives up on the location after a few seconds. */
export async function collectAdAttribution(): Promise<AdAttribution> {
  // read before the location lookup, so the choice is the one at sign-up time
  const consent = readConsent()
  const geo = await lookUpGeo()
  return {
    fbc: readCookie('_fbc'),
    fbp: readCookie('_fbp'),
    ...consent,
    globalPrivacyControl: (navigator as Navigator & { globalPrivacyControl?: boolean }).globalPrivacyControl === true,
    ...geo,
    utm: readUtmTags(),
  }
}
