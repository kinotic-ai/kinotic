import { UseMessageRole, UseTurnOutcome, type UseMessage, type UseStep } from '@kinotic-ai/app-api'
import {
    USE_PROBLEM_FLAGS,
    UseTranscriptEntryType, UseTurnFlagType, type UseModelCall, type UseProblem, type UseReviewedConversation, type UseTranscriptEntry,
    type UseTurnRecord
} from '@kinotic-ai/system-api'

/** How a flag reads on a chip, the Tag severity that colours it, and what it says about a turn that carries it. */
export const FLAGS: Record<UseTurnFlagType, { label: string, severity: string, description: string }> = {
    [UseTurnFlagType.FAILED]: { label: 'Failed', severity: 'danger', description: 'The turn failed' },
    [UseTurnFlagType.CUT_OFF]: { label: 'Cut off', severity: 'danger', description: 'The turn stopped because the answers kept reaching the output limit' },
    [UseTurnFlagType.STEP_LIMIT]: { label: 'Step limit', severity: 'danger', description: 'The turn stopped at the most tool calls a turn makes' },
    [UseTurnFlagType.MISSING_FEATURE]: { label: 'Missing feature', severity: 'danger', description: 'The member asked for something Kinotic cannot do' },
    [UseTurnFlagType.WRONG_RESULT]: { label: 'Said it\'s wrong', severity: 'danger', description: 'The member said something Kin built is wrong, broken or not what they asked for' },
    [UseTurnFlagType.TOOL_FAILED]: { label: 'Tool failed', severity: 'warn', description: 'A tool call failed, timed out or named a tool Kin was not offered, and Kin did not get past it' },
    [UseTurnFlagType.ANSWER_CUT_OFF]: { label: 'Answer cut off', severity: 'warn', description: 'An answer reached the output limit and was carried on' },
    [UseTurnFlagType.NO_REPLY]: { label: 'No reply', severity: 'warn', description: 'The turn ended without Kin saying anything' },
    [UseTurnFlagType.RETRIED]: { label: 'Sent again', severity: 'warn', description: 'The member sent the same message again, so the turn before did not give them what they asked for' },
    [UseTurnFlagType.CONTINUED]: { label: 'Continue', severity: 'warn', description: 'The member only told Kin to carry on, so Kin had stopped before its work was done' },
    [UseTurnFlagType.REPEATED_CALL]: { label: 'Repeated call', severity: 'secondary', description: 'Kin called the same tool with the same arguments more than once' }
}

/** The flags that make a turn a flagged one, in the order the chips list them, the most serious first. */
export const FLAG_ORDER = (Object.keys(FLAGS) as UseTurnFlagType[]).filter(flag => USE_PROBLEM_FLAGS.includes(flag))

/** The flags that describe a turn without anything having gone wrong. */
export const NOTE_ORDER = (Object.keys(FLAGS) as UseTurnFlagType[]).filter(flag => !USE_PROBLEM_FLAGS.includes(flag))

/** Whether something went wrong in a turn or a conversation that carries the flags. */
export function isFlagged(flags: UseTurnFlagType[]): boolean {
    return flags.some(flag => USE_PROBLEM_FLAGS.includes(flag))
}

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
    REPORT = 'REPORT',
    SERVICE = 'SERVICE'
}

/** One argument of a tool call, as the record kept it. */
export interface ReviewedArgument {
    name: string
    value: string
    /** Whether the argument is a file's content or change, named by the file's path and shown at full width. */
    wide?: boolean
}

/** A tool call of a turn, read for a reviewer. */
export interface ReviewedStep {
    step: UseStep
    /** Whether the step holds all of the call's arguments and answer, which only a turn's transcript does. */
    whole: boolean
    type: ReviewStepType
    /** What the call did, in a few words. */
    label: string
    /** What the label leaves out: the files read, the commit's message, or why the call failed. */
    detail: string
    /** Whether the call failed, or answered that what it waited for failed. */
    problem: boolean
    /** Whether an earlier call of the turn named the same tool with the same arguments. */
    repeated: boolean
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
    /** What Kin said in the answer before the calls that follow it. */
    said?: string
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
    /** The position of the turn's record in the review's turns, which names its transcript; null for an exchange with no record. */
    position: number | null
    /** The turn's record; null for an exchange from before Kin's turns were recorded, which keeps only its words and steps. */
    record: UseTurnRecord | null
    /** Whether the turn carries a flag that says something went wrong in it. */
    flagged: boolean
    /** The flags that say what went wrong, the most serious first, without the one the turn's outcome already states. */
    flags: UseTurnFlagType[]
    /** The flags that describe the turn without anything having gone wrong, each with what it says. */
    notes: { label: string, detail: string }[]
    /** The Tag severity of the worst thing in the turn; success for a turn with nothing to look at. */
    severity: string
    durationMs: number
    time: ReviewedTime
    /** When the member sent the message: the turn's start, or the message's own time for a turn with no record; null when neither was kept. */
    sent: string | null
    message: string
    /** What Kin said last: its whole reply, or its closing words when the turn's transcript places the rest among the steps. */
    reply: string
    events: ReviewedEvent[]
    commits: number
    deployments: number
    problemCalls: number
    findings: ReviewFinding[]
    /** What went wrong in the turn, in a sentence; empty for a turn in which nothing did. */
    problem: string
}

// the characters of a call's arguments a kept step holds before the mark that says they were cut off
const STEP_INPUT_COMPARED = 297

const SEVERITY_ORDER = ['danger', 'warn', 'success']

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

function isFiles(value: unknown): value is Array<Record<string, unknown> & { path: string }> {
    return Array.isArray(value) && value.length > 0 && value.every(item => typeof item?.path === 'string')
}

// the files of a commit are told by their paths, which say what it touched in far less room than their content
function argumentText(value: unknown): string {
    let ret: string
    if (typeof value === 'string') {
        ret = value
    } else if (isFiles(value)) {
        ret = value.map(item => item.path).join('\n')
    } else if (Array.isArray(value) && value.every(item => typeof item !== 'object')) {
        ret = value.join('\n')
    } else {
        ret = JSON.stringify(value, null, 2)
    }
    return ret
}

const FILE_PARTS: Record<string, string> = { oldText: 'Replaces', newText: 'With' }

// what a commit writes to one file: its content, or the text an edit replaces and the text that replaces it
function fileText(file: Record<string, unknown>): string {
    return typeof file.content === 'string'
        ? file.content
        : Object.entries(file).filter(([name]) => name !== 'path')
                .map(([name, value]) => `${FILE_PARTS[name] ?? name}:\n${argumentText(value)}`).join('\n\n')
}

// an argument by name, followed by the content of each file it names
function namedArgument(name: string, value: unknown): ReviewedArgument[] {
    const files = isFiles(value) ? value.filter(file => Object.keys(file).length > 1) : []
    return [{ name, value: argumentText(value) }, ...files.map(file => ({ name: file.path, value: fileText(file), wide: true }))]
}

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

// where the JSON value that starts at an index ends, or -1 when the input is cut off inside it
function valueEnd(input: string, from: number): number {
    let depth = 0
    let quoted = false
    let ret = -1
    for (let at = from; at < input.length && ret < 0; at++) {
        const char = input[at]
        if (quoted) {
            if (char === '\\') {
                at++
            } else if (char === '"') {
                quoted = false
                ret = depth === 0 ? at + 1 : -1
            }
        } else if (char === '"') {
            quoted = true
        } else if (char === '[' || char === '{') {
            depth++
        } else if (char === ']' || char === '}') {
            depth--
            // a bracket that closes the arguments themselves ends a number, a boolean or a null before it
            ret = depth === 0 ? at + 1 : depth < 0 ? at : -1
        } else if (char === ',' && depth === 0) {
            ret = at
        }
    }
    return ret
}

// arguments cut off at the record's limit are no longer JSON: each argument that is whole is read by name, and the
// one the input is cut off in takes what is left, as the paths in it when it names files
function keptArguments(input: string): ReviewedArgument[] {
    const ret: ReviewedArgument[] = []
    let at = 0
    let more = true
    while (more) {
        ARGUMENT_NAME.lastIndex = at
        const name = ARGUMENT_NAME.exec(input)
        const from = ARGUMENT_NAME.lastIndex
        const end = name ? valueEnd(input, from) : -1
        if (name && end > from) {
            ret.push({ name: name[1] ?? '', value: argumentText(parsed(input.slice(from, end))) })
            at = end
        } else {
            if (name) {
                const rest = input.slice(from)
                const paths = [...rest.matchAll(FILE_PATH)].map(match => unescaped(match[1] ?? ''))
                ret.push({ name: name[1] ?? '', value: paths.length ? paths.join('\n') : rest })
            }
            more = false
        }
    }
    return ret
}

// a value of the arguments, or its text as it was kept when that is not JSON
function parsed(text: string): unknown {
    let ret: unknown = text
    try {
        ret = JSON.parse(text)
    } catch {
        // shown as it was kept
    }
    return ret
}

function reviewArguments(input: string): ReviewedArgument[] {
    let ret: ReviewedArgument[]
    try {
        ret = Object.entries(JSON.parse(input) as Record<string, unknown>).flatMap(([name, value]) => namedArgument(name, value))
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

// the builder's own tools by what they do; a function of one of Kinotic's services is named by its title
const TOOL_NAMES: Record<string, string> = {
    listProjectFiles: 'List the files',
    readProjectFiles: 'Read files',
    listProjectCommits: 'List the commits',
    readProjectCommit: 'Read a commit',
    readSkill: 'Read a guide',
    writeProjectFiles: 'Commit',
    waitForDeployment: 'Deployment',
    reportMissingFeature: 'Report a missing feature',
    reportWrongResult: 'Report what the member says is wrong'
}

/** What a tool is called for a reviewer: its title when it has one, since a service's function has a generated name. */
export function toolName(tool: string, title: string | null): string {
    return TOOL_NAMES[tool] ?? title ?? (/^[a-z0-9]{16,}$/.test(tool) ? 'A Kinotic service' : tool)
}

/**
 * Reads a tool call into what it did.
 *
 * @param step  the call, as a reply keeps it or as a turn's transcript does
 * @param title what the call is called for a person to read, or null when its tool has no title
 * @param whole whether the step holds all of the call's arguments and answer
 */
function reviewStep(step: UseStep, title: string | null, whole: boolean): ReviewedStep {
    const input = step.input ?? ''
    // a call that failed answers with what went wrong behind a prefix that says whose failure it is
    const result = (step.result ?? '').replace(/^The (?:function|call) failed: /, '')
    const ret: ReviewedStep = {
        step, whole, type: ReviewStepType.SERVICE, label: step.tool, detail: '', problem: step.failed, repeated: false,
        commitSha: argument(input, 'commitSha'), projectId: argument(input, 'projectId'), arguments: reviewArguments(input)
    }
    let reason = firstLine(result)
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
                reason = result.slice('The deployment failed: '.length)
                ret.label = 'Deployment failed'
                ret.detail = reason
                ret.problem = true
            } else {
                ret.label = 'Deployment did not finish'
                ret.problem = true
            }
            break
        case 'reportMissingFeature':
            ret.type = ReviewStepType.REPORT
            ret.label = 'Reported a missing feature'
            ret.detail = argument(input, 'feature') ?? ''
            break
        case 'reportWrongResult':
            ret.type = ReviewStepType.REPORT
            ret.label = 'Reported what the member says is wrong'
            ret.detail = argument(input, 'problem') ?? ''
            break
        default:
            ret.label = toolName(step.tool, title)
            ret.detail = ret.arguments.map(kept => kept.value.split('\n', 1)[0]).join(', ')
    }
    if (ret.problem && (step.failed || !ret.detail)) {
        ret.detail = reason
    }
    return ret
}

// what a flag says about the turn that carries it, with what the turn's record adds
function flagDetail(flag: UseTurnFlagType, turn: number, record: UseTurnRecord): string {
    const issues = record.issues.filter(issue => issue.flag === flag)
    let ret = FLAGS[flag].description
    if (issues.length) {
        ret = `${ret}: ${issues.map(issue => `${issue.subject} (${issue.detail})`).join('; ')}`
    } else if (flag === UseTurnFlagType.CONTINUED && turn > 1) {
        ret = `The member only told Kin to carry on, so turn ${turn - 1} stopped before its work was done`
    }
    return ret
}

// a member's message and what answered it: the record of its turn with that record's position in the review's turns,
// or neither for an exchange from before Kin's turns were recorded
interface Exchange {
    messageIndex: number
    record: UseTurnRecord | null
    position: number | null
}

function reviewTurn(number: number, exchange: Exchange, messages: UseMessage[], transcript: UseTranscriptEntry[]): ReviewedTurn {
    const { messageIndex, record } = exchange
    const replyIndex = record ? record.replyIndex : messages[messageIndex + 1]?.role === UseMessageRole.ASSISTANT ? messageIndex + 1 : null
    const reply = replyIndex !== null ? messages[replyIndex] : undefined
    const modelCalls = record?.modelCalls ?? []
    const recordFlags = record?.flags ?? []
    // a turn's transcript holds its calls whole; a turn without one is read from the start of each call its reply kept
    const steps = transcript.length
        ? transcript.filter(entry => entry.type === UseTranscriptEntryType.TOOL_CALL).map(entry => reviewStep({
            tool: entry.tool ?? '', input: entry.input ?? '', result: entry.result ?? '', started: entry.started,
            durationMs: entry.durationMs, failed: entry.failed
        }, entry.title, true))
        : (reply?.steps ?? []).map(step => reviewStep(step, null, false))
    // the record's flag for a repeated call compares the start of each call's arguments, which is what a kept step holds
    const called = new Set<string>()
    for (const step of steps) {
        const call = `${step.step.tool} ${step.step.input.slice(0, STEP_INPUT_COMPARED)}`
        step.repeated = called.has(call)
        called.add(call)
    }
    // the first wait for a commit's deployment is told with that commit, and has no row of its own
    const rows: ReviewedStep[] = []
    for (const step of steps) {
        const commit = step.type === ReviewStepType.DEPLOYMENT
            ? rows.find(row => row.type === ReviewStepType.COMMIT && !!row.commitSha && row.commitSha === step.commitSha
                               && row.projectId === step.projectId && !row.deployment)
            : undefined
        if (commit) {
            commit.deployment = step
        } else {
            rows.push(step)
        }
    }
    // an answer's words are placed with the model call that was asked for it at the same instant
    const said = new Map(transcript.filter(entry => entry.type === UseTranscriptEntryType.ANSWER)
                                   .map(entry => [Date.parse(entry.started), entry.text ?? '']))
    const events: ReviewedEvent[] = [
        ...modelCalls.map(call => ({ started: Date.parse(call.started), call, said: said.get(Date.parse(call.started)) })),
        // a step recorded before calls were timed sorts after the answers
        ...rows.map(step => ({ started: step.step.started ? Date.parse(step.step.started) : Number.MAX_SAFE_INTEGER, step }))
    ].sort((a, b) => a.started - b.started)
    // the words of the turn's last answer are its closing reply, which is shown once, after the steps
    const last = events[events.length - 1]
    const closing = said.size ? last?.said ?? '' : reply?.text ?? ''
    if (said.size && last?.said) {
        last.said = undefined
    }
    // a failed call the record says Kin got past is told as a note, as the server leaves it unflagged; the record
    // lists its failures in the order the calls failed
    const recovered = steps.filter(step => step.step.failed).filter((_, index) => record?.failures[index]?.recovered)
    const problems = steps.filter(step => step.problem && !recovered.includes(step))
    const repeats = steps.filter(step => step.repeated)
    const findings: ReviewFinding[] = [
        // a flag for failed tool calls is told by the calls themselves when the reply kept them
        ...FLAG_ORDER.filter(flag => recordFlags.includes(flag) && !(flag === UseTurnFlagType.TOOL_FAILED && problems.length))
                     .map(flag => ({
                         turn: number, severity: FLAGS[flag].severity, title: FLAGS[flag].label,
                         // a flag is read from a record, so a turn that carries one has its record
                         detail: flagDetail(flag, number, record!)
                     })),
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
        position: exchange.position,
        record,
        flagged: isFlagged(recordFlags),
        // the outcome's own flag says what the outcome tag beside it already does
        flags: FLAG_ORDER.filter(flag => recordFlags.includes(flag) && flag as string !== record?.outcome),
        notes: NOTE_ORDER.filter(flag => recordFlags.includes(flag)).map(flag => ({
            label: FLAGS[flag].label,
            detail: flag === UseTurnFlagType.REPEATED_CALL && repeats.length
                ? `${FLAGS[flag].description}: ${[...new Set(repeats.map(step => step.label))].join(', ')}` : FLAGS[flag].description
        })).concat(recovered.map(step => ({ label: `${step.label}, and Kin got past it`, detail: step.detail }))),
        severity: SEVERITY_ORDER.find(severity => findings.some(finding => finding.severity === severity)) ?? 'success',
        durationMs,
        time: { model, tools, deployment, other: Math.max(0, durationMs - model - tools - deployment) },
        sent: record?.started ?? messages[messageIndex]?.sent ?? null,
        message: messages[messageIndex]?.text ?? '',
        reply: closing,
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
 *
 * @param opened      the conversation and its review
 * @param transcripts the transcripts read so far, by the position of their turn in the review's turns
 */
export function reviewTurns(opened: UseReviewedConversation, transcripts: Map<number, UseTranscriptEntry[]>): ReviewedTurn[] {
    const messages = opened.conversation.messages ?? []
    const recorded = new Set(opened.review.turns.map(record => record.messageIndex))
    const exchanges: Exchange[] = [
        ...opened.review.turns.map((record, position) => ({ messageIndex: record.messageIndex, record, position })),
        ...messages.flatMap((message, messageIndex) =>
            message.role === UseMessageRole.USER && !recorded.has(messageIndex) ? [{ messageIndex, record: null, position: null }] : [])
    ]
    // a stable sort keeps the records of one message in the order they ran
    exchanges.sort((a, b) => a.messageIndex - b.messageIndex)
    return exchanges.map((exchange, index) =>
        reviewTurn(index + 1, exchange, messages, exchange.position !== null ? transcripts.get(exchange.position) ?? [] : []))
}

/** What a problem of the builds is called, and what tells it apart from the others. */
export function problemName(problem: UseProblem): { title: string, text: string, severity: string } {
    const flag = FLAGS[problem.flag]
    let ret: { title: string, text: string, severity: string }
    if (problem.tool) {
        ret = { title: `${toolName(problem.tool, problem.toolTitle)} failed`, text: problem.signature ?? '', severity: flag.severity }
    } else {
        // a missing feature is told apart by its name, any other flag by what it says
        ret = { title: flag.label, text: problem.signature ?? flag.description, severity: flag.severity }
    }
    return ret
}

/** What a fix brief says about the conversation its turn is in. */
export interface FixBriefSubject {
    conversation: string
    /** Where the turn opens in the console. */
    url: string
    organization: string
    application: string
    repository: string | null
    turns: number
}

// the most of a step's argument or answer a brief quotes, which keeps a commit's files from burying the failure
const BRIEF_QUOTE = 4000

// text set apart as an indented block, which Markdown shows as it was written
function quoted(text: string): string {
    const kept = text.length > BRIEF_QUOTE ? `${text.slice(0, BRIEF_QUOTE)}\n[cut off here, ${text.length - BRIEF_QUOTE} more characters]` : text
    return `    ${kept.replaceAll('\n', '\n    ')}`
}

// a named value of a failed step: on its line when it is short, as a block under its name otherwise
function briefField(name: string, value: string): string {
    return value.includes('\n') || value.length > 120 ? `  - ${name}:\n\n${quoted(value).replaceAll('\n', '\n  ').replace(/^/, '  ')}\n` : `  - ${name}: ${value}`
}

// a step in one line, followed by its tool, arguments and answer when it went wrong
function briefStep(step: ReviewedStep): string[] {
    const line = (part: ReviewedStep) => `- ${part.problem ? 'FAILED: ' : ''}${part.label}${part.detail ? `: ${firstLine(part.detail)}` : ''}`
        + (part.type === ReviewStepType.COMMIT && part.commitSha ? ` (commit ${part.commitSha})` : '')
    return [step, step.deployment].filter(part => !!part).flatMap(part => [
        line(part),
        ...(part.problem ? [
            briefField('Tool', part.step.tool),
            ...part.arguments.map(kept => briefField(kept.name, kept.value)),
            briefField('Answer', part.step.result)
        ] : [])
    ])
}

/**
 * A turn of a builder conversation written out for whoever fixes what went wrong in it: what the member asked, what
 * Kin said and did in order, each failed call with its arguments and answer, and the prompt and skills it ran with.
 *
 * @return the brief, as Markdown
 */
export function fixBrief(turn: ReviewedTurn, record: UseTurnRecord, subject: FixBriefSubject): string {
    const steps = turn.events.flatMap(event => [
        ...(event.call?.cutOff ? ['- FAILED: An answer was cut off at the output limit'] : []),
        ...(event.call && !event.call.finishReason ? ['- FAILED: A model call failed'] : []),
        ...(event.said ? ['- Kin said:', '', quoted(event.said), ''] : []),
        ...(event.step ? briefStep(event.step) : [])
    ])
    // a call that went wrong says more than a flag that counts it, and the calls follow the flags in the findings
    const worst = turn.findings[turn.problemCalls ? turn.findings.length - turn.problemCalls : 0]
    return [
        `# Builder problem: ${worst ? `${worst.title}${worst.detail ? `: ${firstLine(worst.detail)}` : ''}` : 'a turn to look at'}`,
        '',
        `- Conversation: ${subject.conversation}, turn ${turn.number} of ${subject.turns} (${subject.url})`,
        `- Organization: ${subject.organization}`,
        `- Application: ${subject.application}${subject.repository ? `, repository ${subject.repository}` : ''}`,
        `- Turn: started ${record.started}, took ${formatSpan(turn.durationMs)}, ended ${outcomeLabel(record.outcome)}`,
        `- Model: ${record.model ?? 'unknown'}, prompt ${record.promptHash}, skills ${record.skillsVersion}${record.traceId ? `, trace ${record.traceId}` : ''}`,
        '',
        '## What went wrong',
        '',
        ...(turn.findings.length ? turn.findings.map(finding => `- ${finding.title}: ${firstLine(finding.detail)}`) : ['- Nothing was flagged in this turn.']),
        '',
        '## The member asked',
        '',
        quoted(turn.message || '(no message)'),
        '',
        '## What Kin said and did',
        '',
        ...(steps.length ? steps : ['- Kin made no call.']),
        '',
        '## Kin\'s closing reply',
        '',
        quoted(turn.reply || '(none)'),
        '',
        '## Where a fix lands',
        '',
        `The builder's prompt (${record.promptHash}), a skill of the agent plugin (${record.skillsVersion}), or the tool that failed.`,
        ''
    ].join('\n')
}

/** The list of builder conversations, narrowed to one organization's. */
export function builderReviewsPath(organizationId: string): string {
    return `/builder-reviews?organization=${encodeURIComponent(organizationId)}`
}

/** The value of the list's {@code flag} query parameter that narrows it to the flagged conversations. */
export const FLAGGED_FILTER = 'flagged'

/** The list of builder conversations, narrowed to those of one organization in which something went wrong. */
export function flaggedBuilderReviewsPath(organizationId: string): string {
    return `${builderReviewsPath(organizationId)}&flag=${FLAGGED_FILTER}`
}

/**
 * A builder conversation's page.
 *
 * @param turn the number of the turn the page opens at, counted from one; left out, the page opens folded
 */
export function builderReviewPath(organizationId: string, conversationId: string, turn?: number): string {
    return `/builder-reviews/${encodeURIComponent(organizationId)}/${encodeURIComponent(conversationId)}${turn ? `?turn=${turn}` : ''}`
}
