import { UseTurnOutcome } from '@kinotic-ai/app-api'
import { UseTurnFlagType, type UseTurnRecord } from '@kinotic-ai/system-api'

/** How a flag reads on a chip, and the Tag severity that colours it. */
export const FLAGS: Record<UseTurnFlagType, { label: string, severity: string, description: string }> = {
    [UseTurnFlagType.FAILED]: { label: 'Failed', severity: 'danger', description: 'The turn failed' },
    [UseTurnFlagType.CUT_OFF]: { label: 'Cut off', severity: 'danger', description: 'The turn stopped because the answers kept reaching the output limit' },
    [UseTurnFlagType.STEP_LIMIT]: { label: 'Step limit', severity: 'danger', description: 'The turn stopped at the most tool calls a turn makes' },
    [UseTurnFlagType.TOOL_FAILED]: { label: 'Tool failed', severity: 'warn', description: 'A tool call failed, timed out or named a tool Kin was not offered' },
    [UseTurnFlagType.ANSWER_CUT_OFF]: { label: 'Answer cut off', severity: 'warn', description: 'An answer reached the output limit and was carried on' },
    [UseTurnFlagType.NO_REPLY]: { label: 'No reply', severity: 'warn', description: 'The turn ended without Kin saying anything' },
    [UseTurnFlagType.RETRIED]: { label: 'Retried', severity: 'warn', description: 'The user sent the message again after a turn that recorded no reply' },
    [UseTurnFlagType.CONTINUED]: { label: 'Continue', severity: 'info', description: 'The user only told Kin to carry on' },
    [UseTurnFlagType.REPEATED_CALL]: { label: 'Repeated call', severity: 'info', description: 'Kin called the same tool with the same arguments more than once' }
}

/** The flags in the order the chips list them, the most serious first. */
export const FLAG_ORDER = Object.keys(FLAGS) as UseTurnFlagType[]

const OUTCOME_SEVERITIES: Record<UseTurnOutcome, string> = {
    [UseTurnOutcome.ANSWERED]: 'success',
    [UseTurnOutcome.AWAITING_APPROVAL]: 'info',
    [UseTurnOutcome.CUT_OFF]: 'danger',
    [UseTurnOutcome.STEP_LIMIT]: 'danger',
    [UseTurnOutcome.FAILED]: 'danger'
}

export function outcomeSeverity(outcome: UseTurnOutcome): string {
    return OUTCOME_SEVERITIES[outcome]
}

export function outcomeLabel(outcome: UseTurnOutcome): string {
    const words = outcome.toLowerCase().replaceAll('_', ' ')
    return words.charAt(0).toUpperCase() + words.slice(1)
}

/** Every token the turns' prompts and answers added up to. */
export function totalTokens(turns: UseTurnRecord[]): number {
    return turns.reduce((sum, turn) => sum + turn.inputTokens + turn.cacheReadTokens + turn.cacheWriteTokens + turn.outputTokens, 0)
}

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
    return `$${(microDollars / 1_000_000).toFixed(2)}`
}

/** The list of builder conversations, narrowed to one organization's. */
export function builderReviewsPath(organizationId: string): string {
    return `/builder-reviews?organization=${encodeURIComponent(organizationId)}`
}

export function builderReviewPath(organizationId: string, conversationId: string): string {
    return `/builder-reviews/${encodeURIComponent(organizationId)}/${encodeURIComponent(conversationId)}`
}
