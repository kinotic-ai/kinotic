/**
 * What the browser knows about a sign-up that Meta's Conversions API can use, sent as `adAttribution` with the
 * request that creates the organization; the management server reports the sign-up to Meta under its own rules
 * (MetaConversionPolicy). It carries Meta's `_fbc` and `_fbp` cookies, which the
 * website's pixel sets on the parent domain, the visitor's Marketing choice from the website's cookie banner, whether
 * the visitor used the website footer's "Do Not Sell or Share My Personal Information" link, whether the browser sends
 * Global Privacy Control, the visitor's country, region and IP address from the website's /api/geo, and the UTM tags
 * and Meta click and ad ids of the link that brought the visitor to the website. Never a name, email address or phone number.
 */

// Written by the Kinotic website's cookie banner (website/app/utils/consent.ts) on the parent domain.
const CONSENT_COOKIE = 'kinotic-consent'
// Written by the Kinotic website on the parent domain from the first landing URL that carried utm_*, fbclid or fb_*_id
// parameters, while the visitor allows Marketing.
const UTM_COOKIE = 'kinotic-utm'
// The tags the website's sign-up links carry, kept for this tab, so they are still here after a social provider's sign-in.
const LINK_TAGS_KEY = 'kinotic-signup-tags'
const LINK_TAGS = ['utm_source', 'utm_medium', 'utm_campaign', 'utm_content', 'utm_term',
  'fb_campaign_id', 'fb_adset_id', 'fb_ad_id']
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
  metaAd: MetaAdClick | null
}

/** The UTM tags of the link that first brought the visitor to the website. */
export interface UtmTags {
  source: string | null
  medium: string | null
  campaign: string | null
  content: string | null
  term: string | null
}

/** Meta's ids of the click and the ad of the link that first brought the visitor to the website. */
export interface MetaAdClick {
  clickId: string | null
  campaignId: string | null
  adSetId: string | null
  adId: string | null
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

function readTabTags(): string | null {
  try {
    return sessionStorage.getItem(LINK_TAGS_KEY)
  } catch {
    return null
  }
}

/** Keeps the campaign tags of the sign-up page's URL for this tab, for the request that creates the organization. */
export function keepSignUpLinkTags(): void {
  const params = new URLSearchParams(window.location.search)
  const tags = Object.fromEntries(LINK_TAGS.filter(name => params.get(name)).map(name => [name, params.get(name)]))
  if (Object.keys(tags).length === 0) return
  try {
    sessionStorage.setItem(LINK_TAGS_KEY, JSON.stringify(tags))
  } catch {
    // without storage the sign-up names no campaign
  }
}

// The landing tags from the UTM cookie, or else those the sign-up link carried; an empty object without either.
function readLandingTags(): Record<string, unknown> {
  let ret: Record<string, unknown> = {}
  const raw = readCookie(UTM_COOKIE) ?? readTabTags()
  if (raw) {
    try {
      const parsed: unknown = JSON.parse(raw)
      if (parsed !== null && typeof parsed === 'object') {
        ret = parsed as Record<string, unknown>
      }
    } catch {
      // an unreadable value names no campaign
    }
  }
  return ret
}

// the values picked from the landing tags; null when none of them is set
function pick<T extends object>(values: T): T | null {
  return Object.values(values).some(value => value !== null) ? values : null
}

function tag(tags: Record<string, unknown>, key: string): string | null {
  const value = tags[key]
  return typeof value === 'string' && value.length > 0 ? value : null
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

/** The campaign and ad the visitor came from, each null when unknown. */
export function readCampaign(): Pick<AdAttribution, 'utm' | 'metaAd'> {
  const landing = readLandingTags()
  return {
    utm: pick<UtmTags>({
      source: tag(landing, 'utm_source'),
      medium: tag(landing, 'utm_medium'),
      campaign: tag(landing, 'utm_campaign'),
      content: tag(landing, 'utm_content'),
      term: tag(landing, 'utm_term'),
    }),
    metaAd: pick<MetaAdClick>({
      clickId: tag(landing, 'fbclid'),
      campaignId: tag(landing, 'fb_campaign_id'),
      adSetId: tag(landing, 'fb_adset_id'),
      adId: tag(landing, 'fb_ad_id'),
    }),
  }
}

/** Collects the sign-up's `adAttribution`; never fails, and gives up on the location after a few seconds. */
export async function collectAdAttribution(): Promise<AdAttribution> {
  // read before the location lookup, so the choice is the one at sign-up time
  const consent = readConsent()
  const campaign = readCampaign()
  const geo = await lookUpGeo()
  return {
    fbc: readCookie('_fbc'),
    fbp: readCookie('_fbp'),
    ...consent,
    globalPrivacyControl: (navigator as Navigator & { globalPrivacyControl?: boolean }).globalPrivacyControl === true,
    ...geo,
    ...campaign,
  }
}
