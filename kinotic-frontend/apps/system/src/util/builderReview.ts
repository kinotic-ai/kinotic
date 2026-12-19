import { UseMessageRole, UseTurnOutcome, type UseMessage, type UseStep } from '@kinotic-ai/app-api'
import { UseTurnFlagType, type UseModelCall, type UseReviewedConversation, type UseTurnRecord } from '@kinotic-ai/system-api'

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

/** What sort of thing a tool call did, which picks its icon and where its time is counted. */
export enum ReviewStepType {
    READ = 'READ',
    GUIDE = 'GUIDE',
    COMMIT = 'COMMIT',
    DEPLOYMENT = 'DEPLOYMENT',
    SERVICE = 'SERVICE'
}

/** One argument of a tool call, as the record kept it. */
export interface ReviewedArgument {
    name: string
    value: string
}

/** A tool call of a turn, read for a reviewer. */
export interface ReviewedStep {
    step: UseStep
    type: ReviewStepType
    /** What the call did, in a few words. */
    label: string
    /** What the label leaves out: the files read, the commit's message, or why the call failed. */
    detail: string
    /** Whether the call failed, or answered that what it waited for failed. */
    problem: boolean
    /** The commit the call made, read or waited for. */
    commitSha: string | null
    projectId: string | null
    /** The call's arguments by name; the files of a commit are named by their paths. */
    arguments: ReviewedArgument[]
    /** The turn's first wait for the deployment of the commit the call made. */
    deployment?: ReviewedStep
}

/** An answer of the model or a tool call, placed in its turn by when it started. */
export interface ReviewedEvent {
    started: number
    call?: UseModelCall
    step?: ReviewedStep
}

/** One thing in a conversation a reviewer should look at, and the turn it is in. */
export interface ReviewFinding {
    turn: number
    severity: string
    title: string
    detail: string
}

/** Where a turn's time went, in milliseconds. */
export interface ReviewedTime {
    model: number
    tools: number
    deployment: number
    other: number
}

/** A turn of a builder conversation with what was said in it and what its record and tool calls add up to. */
export interface ReviewedTurn {
    number: number
    /** The turn's record; null for an exchange from before Kin's turns were recorded, which keeps only its words and steps. */
    record: UseTurnRecord | null
    /** The turn's flags, the most serious first, without the one its outcome already states. */
    flags: UseTurnFlagType[]
    /** The Tag severity of the worst thing in the turn; success for a turn with nothing to look at. */
    severity: string
    durationMs: number
    time: ReviewedTime
    /** When the member sent the message: the turn's start, or the message's own time for a turn with no record; null when neither was kept. */
    sent: string | null
    message: string
    reply: string
    events: ReviewedEvent[]
    commits: number
    deployments: number
    problemCalls: number
    findings: ReviewFinding[]
    /** What went wrong in the turn, in a sentence; empty for a turn in which nothing did. */
    problem: string
}

const SEVERITY_ORDER = ['danger', 'warn', 'info', 'success']

// a stored step keeps the start of its arguments, so they are read with patterns that take JSON cut off anywhere
function argument(input: string, name: string): string | null {
    const found = new RegExp(`"${name}"\\s*:\\s*"((?:[^"\\\\]|\\\\.)*)`).exec(input)
    let ret: string | null = null
    if (found) {
        try {
            ret = JSON.parse(`"${found[1]}"`)
        } catch {
            ret = found[1] ?? null
        }
    }
    return ret
}

function listArgument(input: string, name: string): { values: string[], cutOff: boolean } {
    const start = new RegExp(`"${name}"\\s*:\\s*\\[`).exec(input)
    let ret = { values: [] as string[], cutOff: false }
    if (start) {
        const rest = input.slice(start.index + start[0].length)
        const end = rest.indexOf(']')
        const listed = end >= 0 ? rest.slice(0, end) : rest
        ret = { values: [...listed.matchAll(/"((?:[^"\\]|\\.)*)"/g)].map(match => match[1] ?? ''), cutOff: end < 0 }
    }
    return ret
}

// the files of a commit are told by their paths, which say what it touched in far less room than their content
function argumentText(value: unknown): string {
    let ret: string
    if (typeof value === 'string') {
        ret = value
    } else if (Array.isArray(value) && value.length && value.every(item => typeof item?.path === 'string')) {
        ret = value.map(item => item.path).join('\n')
    } else {
        ret = JSON.stringify(value, null, 2)
    }
    return ret
}

const STRING_ARGUMENT = /"((?:[^"\\]|\\.)*)"/y
const ARGUMENT_NAME = /\s*[{,]?\s*"(\w+)"\s*:\s*/y
const FILE_PATH = /"path"\s*:\s*"((?:[^"\\]|\\.)*)"/g

function unescaped(text: string): string {
    let ret = text
    try {
        ret = JSON.parse(`"${text}"`)
    } catch {
        // an escape cut in half is shown as it was kept
    }
    return ret
}

// arguments cut off at the record's limit are no longer JSON: the leading string arguments are read by name, and
// the first argument that is not a whole string takes what is left, as the paths in it when it names files
function keptArguments(input: string): ReviewedArgument[] {
    const ret: ReviewedArgument[] = []
    let at = 0
    let more = true
    while (more) {
        ARGUMENT_NAME.lastIndex = at
        const name = ARGUMENT_NAME.exec(input)
        if (name) {
            STRING_ARGUMENT.lastIndex = ARGUMENT_NAME.lastIndex
            const text = STRING_ARGUMENT.exec(input)
            if (text) {
                ret.push({ name: name[1] ?? '', value: unescaped(text[1] ?? '') })
                at = STRING_ARGUMENT.lastIndex
            } else {
                const rest = input.slice(ARGUMENT_NAME.lastIndex)
                const paths = [...rest.matchAll(FILE_PATH)].map(match => unescaped(match[1] ?? ''))
                ret.push({ name: name[1] ?? '', value: paths.length ? paths.join('\n') : rest })
                more = false
            }
        } else {
            more = false
        }
    }
    return ret
}

function reviewArguments(input: string): ReviewedArgument[] {
    let ret: ReviewedArgument[]
    try {
        ret = Object.entries(JSON.parse(input) as Record<string, unknown>).map(([name, value]) => ({ name, value: argumentText(value) }))
    } catch {
        ret = keptArguments(input)
    }
    return ret
}

function firstLine(text: string): string {
    return text.split('\n', 1)[0] ?? ''
}

export function shortSha(sha: string): string {
    return sha.slice(0, 7)
}

/** Reads a stored tool call into what it did. */
export function reviewStep(step: UseStep): ReviewedStep {
    const input = step.input ?? ''
    const result = step.result ?? ''
    const ret: ReviewedStep = {
        step, type: ReviewStepType.SERVICE, label: step.tool, detail: '', problem: step.failed,
        commitSha: argument(input, 'commitSha'), projectId: argument(input, 'projectId'), arguments: reviewArguments(input)
    }
    const commit = ret.commitSha ? shortSha(ret.commitSha) : ''
    switch (step.tool) {
        case 'listProjectFiles':
            ret.type = ReviewStepType.READ
            ret.label = 'Listed the project\'s files'
            break
        case 'readProjectFiles': {
            const paths = listArgument(input, 'paths')
            ret.type = ReviewStepType.READ
            ret.label = `Read ${paths.values.length}${paths.cutOff ? '+' : ''} file${paths.values.length === 1 && !paths.cutOff ? '' : 's'}${commit ? ` at ${commit}` : ''}`
            ret.detail = paths.values.map(path => path.split('/').pop()).join(', ')
            break
        }
        case 'listProjectCommits':
            ret.type = ReviewStepType.READ
            ret.label = 'Listed the latest commits'
            break
        case 'readProjectCommit':
            ret.type = ReviewStepType.READ
            ret.label = `Read the changes of ${commit || 'a commit'}`
            break
        case 'readSkill':
            ret.type = ReviewStepType.GUIDE
            ret.label = `Read the guide ${argument(input, 'skill') ?? ''}`
            ret.detail = argument(input, 'file') ?? ''
            break
        case 'writeProjectFiles': {
            const committed = /^Committed ([0-9a-f]+)/.exec(result)
            ret.type = ReviewStepType.COMMIT
            ret.commitSha = committed?.[1] ?? null
            ret.label = committed ? `Committed ${shortSha(committed[1] ?? '')}` : 'Commit not made'
            ret.detail = argument(input, 'message') ?? ''
            ret.problem = step.failed || !committed
            break
        }
        case 'waitForDeployment':
            ret.type = ReviewStepType.DEPLOYMENT
            if (result.startsWith('The deployment is running')) {
                ret.problem = step.failed || result.includes('not serving this commit yet')
                ret.label = ret.problem ? 'Deployed, not serving yet' : 'Deployed'
                ret.detail = result.split('\n').slice(1).join(', ')
            } else if (result.startsWith('The deployment failed')) {
                ret.label = 'Deployment failed'
                ret.detail = result.slice('The deployment failed: '.length)
                ret.problem = true
            } else {
                ret.label = 'Deployment did not finish'
                ret.problem = true
            }
            break
        default:
            // a function of one of Kinotic's services is listed under a generated name
            if (/^[a-z0-9]{16,}$/.test(step.tool)) {
                ret.label = 'Called a Kinotic service'
            }
            ret.detail = input
    }
    if (ret.problem && (step.failed || !ret.detail)) {
        ret.detail = firstLine(result).replace(/^The function failed: /, '')
    }
    return ret
}

function reviewTurn(number: number, messageIndex: number, record: UseTurnRecord | null, messages: UseMessage[]): ReviewedTurn {
    const replyIndex = record ? record.replyIndex : messages[messageIndex + 1]?.role === UseMessageRole.ASSISTANT ? messageIndex + 1 : null
    const reply = replyIndex !== null ? messages[replyIndex] : undefined
    const modelCalls = record?.modelCalls ?? []
    const recordFlags = record?.flags ?? []
    const steps = (reply?.steps ?? []).map(reviewStep)
    // the first wait for a commit's deployment is told with that commit, and has no row of its own
    const rows: ReviewedStep[] = []
    for (const step of steps) {
        const commit = step.type === ReviewStepType.DEPLOYMENT
            ? rows.find(row => row.type === ReviewStepType.COMMIT && !!row.commitSha && row.commitSha === step.commitSha && !row.deployment)
            : undefined
        if (commit) {
            commit.deployment = step
        } else {
            rows.push(step)
        }
    }
    const events: ReviewedEvent[] = [
        ...modelCalls.map(call => ({ started: Date.parse(call.started), call })),
        // a step recorded before calls were timed sorts after the answers
        ...rows.map(step => ({ started: step.step.started ? Date.parse(step.step.started) : Number.MAX_SAFE_INTEGER, step }))
    ].sort((a, b) => a.started - b.started)
    const problems = steps.filter(step => step.problem)
    const findings: ReviewFinding[] = [
        // a flag for failed tool calls is told by the calls themselves when the reply kept them
        ...FLAG_ORDER.filter(flag => recordFlags.includes(flag) && !(flag === UseTurnFlagType.TOOL_FAILED && problems.length))
                     .map(flag => ({ turn: number, severity: FLAGS[flag].severity, title: FLAGS[flag].label, detail: FLAGS[flag].description })),
        ...problems.map(step => ({ turn: number, severity: 'warn', title: step.label, detail: step.detail }))
    ]
    const worst = findings.find(finding => finding.severity === 'danger' || finding.severity === 'warn')
    const durationMs = record ? Date.parse(record.ended) - Date.parse(record.started) : 0
    const spent = (matching: ReviewedStep[]) => matching.reduce((sum, step) => sum + (step.step.durationMs ?? 0), 0)
    const model = modelCalls.reduce((sum, call) => sum + call.durationMs, 0)
    const deployment = spent(steps.filter(step => step.type === ReviewStepType.DEPLOYMENT))
    const tools = spent(steps.filter(step => step.type !== ReviewStepType.DEPLOYMENT))
    return {
        number,
        record,
        // the outcome's own flag says what the outcome tag beside it already does
        flags: FLAG_ORDER.filter(flag => recordFlags.includes(flag) && flag as string !== record?.outcome),
        severity: SEVERITY_ORDER.find(severity => findings.some(finding => finding.severity === severity)) ?? 'success',
        durationMs,
        time: { model, tools, deployment, other: Math.max(0, durationMs - model - tools - deployment) },
        sent: record?.started ?? messages[messageIndex]?.sent ?? null,
        message: messages[messageIndex]?.text ?? '',
        reply: reply?.text ?? '',
        events,
        commits: steps.filter(step => step.type === ReviewStepType.COMMIT && !step.problem).length,
        deployments: steps.filter(step => step.type === ReviewStepType.DEPLOYMENT && !step.problem).length,
        problemCalls: problems.length,
        findings,
        // the calls that went wrong say more than the flag that counts them
        problem: problems.length
            ? problems.slice(0, 2).map(step => `${step.label}: ${step.detail}`).join('; ') + (problems.length > 2 ? `; and ${problems.length - 2} more` : '')
            : worst?.detail ?? ''
    }
}

/**
 * Every exchange of an opened conversation in the order it ran, each with its words, its calls and what to look at in
 * it; an exchange from before Kin's turns were recorded has no record.
 */
export function reviewTurns(opened: UseReviewedConversation): ReviewedTurn[] {
    const messages = opened.conversation.messages ?? []
    const recorded = new Set(opened.review.turns.map(record => record.messageIndex))
    const exchanges: { messageIndex: number, record: UseTurnRecord | null }[] = [
        ...opened.review.turns.map(record => ({ messageIndex: record.messageIndex, record })),
        ...messages.flatMap((message, messageIndex) =>
            message.role === UseMessageRole.USER && !recorded.has(messageIndex) ? [{ messageIndex, record: null }] : [])
    ]
    // a stable sort keeps the records of one message in the order they ran
    exchanges.sort((a, b) => a.messageIndex - b.messageIndex)
    return exchanges.map((exchange, index) => reviewTurn(index + 1, exchange.messageIndex, exchange.record, messages))
}

/** The list of builder conversations, narrowed to one organization's. */
export function builderReviewsPath(organizationId: string): string {
    return `/builder-reviews?organization=${encodeURIComponent(organizationId)}`
}

export function builderReviewPath(organizationId: string, conversationId: string): string {
    return `/builder-reviews/${encodeURIComponent(organizationId)}/${encodeURIComponent(conversationId)}`
}
