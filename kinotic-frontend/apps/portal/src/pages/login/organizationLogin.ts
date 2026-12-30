import { apiUrl, createDebug } from '@kinotic-ai/frontend-common'

const debug = createDebug('organization-login')

/** A sign-in provider an organization's login offers, as `GET /api/auth/org/login/:orgId/providers` lists it. */
export interface LoginProvider {
    id: string
    /** PASSWORD for an email and a password, OIDC for a provider. */
    type: 'PASSWORD' | 'OIDC'
    name: string
    provider: string | null
}

/** The sign-in providers the login of organization `organizationId` offers, which also accept its invitations. */
export async function findLoginProviders(organizationId: string): Promise<LoginProvider[]> {
    const res = await fetch(apiUrl(`/api/auth/org/login/${encodeURIComponent(organizationId)}/providers`),
                            { credentials: 'same-origin' })
    if (!res.ok) {
        throw new Error(`The organization's sign-in providers could not be loaded (${res.status})`)
    }
    return await res.json()
}

/** localStorage key of the id of the organization this browser last signed in to. */
const LAST_ORGANIZATION_KEY = 'kinotic.lastOrganization'

/** The id of the organization this browser last signed in to, or null when none is remembered. */
export function rememberedOrganization(): string | null {
    let ret: string | null = null
    try {
        ret = localStorage.getItem(LAST_ORGANIZATION_KEY) || null
    } catch {
        // blocked storage reads as a fresh browser
    }
    return ret
}

/** Remembers the organization this browser signed in to, for its next visit to the landing page. */
export function rememberOrganization(organizationId: string): void {
    try {
        localStorage.setItem(LAST_ORGANIZATION_KEY, organizationId)
    } catch {
        // blocked storage leaves the landing page asking for the organization
    }
}

/** Forgets the organization this browser last signed in to. */
export function forgetOrganization(): void {
    try {
        localStorage.removeItem(LAST_ORGANIZATION_KEY)
    } catch {
        // blocked storage leaves the landing page asking for the organization
    }
}

/**
 * Key, in the history state of a navigation to the landing page, of the remembered organization the
 * organization page found no longer exists. The landing page prefills its organization field with it.
 */
export const UNKNOWN_ORGANIZATION_STATE = 'unknownOrganization'

/** The portal path of an organization's login page. */
export function organizationLoginPath(organizationId: string): string {
    return '/login/' + encodeURIComponent(organizationId)
}

/**
 * An organization by its id and name, as `GET /api/auth/org/login/choices` lists those offered to the page and
 * `GET /api/auth/org/login/:organization` answers.
 */
export interface OrganizationChoice {
    id: string
    name: string
}

/**
 * The organization a person names by its id or by its name, as they typed it: "acme corp" finds the organization
 * "Acme Corp". Null when no organization is so named.
 */
export async function findOrganization(named: string): Promise<OrganizationChoice | null> {
    const res = await fetch(apiUrl(`/api/auth/org/login/${encodeURIComponent(named)}`), { credentials: 'same-origin' })
    let ret: OrganizationChoice | null = null
    if (res.ok) {
        ret = await res.json()
    } else if (res.status !== 404) {
        throw new Error(`The organization could not be found (${res.status})`)
    }
    return ret
}

/**
 * The organizations the social identity this page last sent to its provider signs in to, offered for a while after
 * the round-trip: after a landing-page sign-in that found several, and on a sign-up's org-naming page. Null when the
 * request itself failed, where an empty list is the server's answer.
 */
export async function loadOrganizationChoices(): Promise<OrganizationChoice[] | null> {
    let ret: OrganizationChoice[] | null = null
    try {
        const res = await fetch(apiUrl('/api/auth/org/login/choices'), { credentials: 'include' })
        if (res.ok) {
            const data = await res.json()
            ret = Array.isArray(data)
                ? data.filter((choice): choice is OrganizationChoice => typeof choice?.id === 'string' && choice.id.length > 0
                                                                       && typeof choice.name === 'string')
                : []
        } else {
            debug('Organization choices returned %d', res.status)
        }
    } catch (err) {
        debug('Failed to load the organization choices: %O', err)
    }
    return ret
}

/**
 * How what a person typed names an organization, for {@link findOrganization}: an organization's host
 * (`acme.kinotic.io`) names it by its first label, its id, and one of its sites' URLs (`orders--web.acme.kinotic.io`)
 * by its second; anything else is the organization's id or name as typed. Empty when nothing was typed.
 */
export function organizationNamed(typed: string): string {
    let ret = typed.trim().toLowerCase()
    ret = ret.replace(/^[a-z]+:\/\//, '')
    const labels = (ret.split('/')[0] ?? '').split('.')
    // a site's label joins its names with --, which an organization id never contains
    const label = labels[0]?.includes('--') ? labels[1] : labels[0]
    return label ?? ''
}
