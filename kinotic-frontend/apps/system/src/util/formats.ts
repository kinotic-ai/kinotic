import type { OrganizationActivity } from '@kinotic-ai/system-api'

/** A count of tokens, in thousands or millions once it is that large. */
export function formatTokens(tokens: number): string {
    let ret: string
    if (tokens >= 1_000_000) {
        ret = `${(tokens / 1_000_000).toFixed(1)}M`
    } else if (tokens >= 1_000) {
        ret = `${(tokens / 1_000).toFixed(1)}k`
    } else {
        ret = String(tokens)
    }
    return ret
}

/** An amount the server keeps in millionths of a dollar, as dollars and cents. */
export function formatDollars(microDollars: number): string {
    return microDollars > 0 && microDollars < 10_000 ? '<$0.01' : `$${(microDollars / 1_000_000).toFixed(2)}`
}

/** How long a turn or a call took, in the units a build is read in: seconds, then minutes, then hours. */
export function formatSpan(ms: number): string {
    const seconds = Math.round(ms / 1000)
    let ret: string
    if (seconds < 1) {
        ret = '<1 s'
    } else if (seconds < 60) {
        ret = `${seconds} s`
    } else if (seconds < 3600) {
        ret = `${Math.floor(seconds / 60)}m ${String(seconds % 60).padStart(2, '0')}s`
    } else {
        ret = `${Math.floor(seconds / 3600)}h ${String(Math.floor(seconds % 3600 / 60)).padStart(2, '0')}m`
    }
    return ret
}

export function plural(count: number, noun: string): string {
    return `${count} ${noun}${count === 1 ? '' : 's'}`
}

/** The organization's name, or that it was deleted once the delete removed its name. */
export function organizationLabel(activity: OrganizationActivity): string {
    return activity.organizationName ?? (activity.deleted ? 'Deleted organization' : activity.id)
}
