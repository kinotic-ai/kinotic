import { UseMessageRole, UseTurnOutcome, type UseMessage, type UseStep } from '@kinotic-ai/app-api'
import {
    USE_PROBLEM_FLAGS, USE_TURN_FLAG_SEVERITIES,
    UseTranscriptEntryType, UseTurnFlagSeverity, UseTurnFlagType, type UseModelCall, type UseProblem, type UseReviewedConversation,
    type UseTranscriptEntry, type UseTurnRecord
} from '@kinotic-ai/system-api'

import { ReviewStepType, reviewStep, toolName, type ReviewedStep } from '@/util/builderSteps'

// the Tag severity that colours a flag of each severity
const TAG_SEVERITIES: Record<UseTurnFlagSeverity, string> = {
    [UseTurnFlagSeverity.UNRECOVERED]: 'danger',
    [UseTurnFlagSeverity.RECOVERED]: 'warn',
    [UseTurnFlagSeverity.NOTE]: 'secondary'
}

// how each flag reads on a chip and what it says about a turn that carries it, the most serious first
const FLAG_TEXTS: Record<UseTurnFlagType, { label: string, description: string }> = {
    [UseTurnFlagType.FAILED]: { label: 'Failed', description: 'The turn failed' },
    [UseTurnFlagType.CUT_OFF]: { label: 'Cut off', description: 'The turn stopped because the answers kept reaching the output limit' },
    [UseTurnFlagType.STEP_LIMIT]: { label: 'Step limit', description: 'The turn stopped at the most tool calls a turn makes' },
    [UseTurnFlagType.NO_REPLY]: { label: 'No reply', description: 'The turn ended without Kin saying anything' },
    [UseTurnFlagType.MISSING_FEATURE]: { label: 'Missing feature', description: 'The member asked for something Kinotic cannot do' },
    [UseTurnFlagType.WRONG_RESULT]: { label: 'Said it\'s wrong', description: 'The member said something Kin built is wrong, broken or not what they asked for' },
    [UseTurnFlagType.TOOL_FAILED]: { label: 'Tool failed', description: 'A tool call failed, timed out or named a tool Kin was not offered, and Kin did not get past it' },
    [UseTurnFlagType.ANSWER_CUT_OFF]: { label: 'Answer cut off', description: 'An answer reached the output limit and was carried on' },
    [UseTurnFlagType.RETRIED]: { label: 'Sent again', description: 'The member sent the same message again, so the turn before did not give them what they asked for' },
    [UseTurnFlagType.CONTINUED]: { label: 'Continue', description: 'The member only told Kin to carry on, so Kin had stopped before its work was done' },
    [UseTurnFlagType.REPEATED_CALL]: { label: 'Repeated call', description: 'Kin called the same tool with the same arguments more than once' }
}

/** How a flag reads on a chip, the Tag severity that colours it, and what it says about a turn that carries it. */
export const FLAGS = Object.fromEntries(Object.entries(FLAG_TEXTS).map(
    ([flag, text]) => [flag, { ...text, severity: TAG_SEVERITIES[USE_TURN_FLAG_SEVERITIES[flag as UseTurnFlagType]] }]
)) as Record<UseTurnFlagType, { label: string, severity: string, description: string }>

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
    /** The commits Kin made, in order. */
    commits: ReviewedStep[]
    /** The waits for a deployment that ended with it serving its commit. */
    deployments: ReviewedStep[]
    problemCalls: number
    findings: ReviewFinding[]
    /** What went wrong in the turn, in a sentence; empty for a turn in which nothing did. */
    problem: string
}

/** What became of the commits of a conversation, as far as Kin saw their deployments. */
export interface ReviewedCommits {
    made: number
    /** The commits Kin did not see deployed whose project it saw deployed at a later commit, which holds their changes. */
    superseded: number
    /** The commits whose changes Kin saw deployed by neither their own deployment nor a later one. */
    undeployed: number
}

/** Counts what became of the commits of the given turns, which are in the order they ran. */
export function countCommits(turns: ReviewedTurn[]): ReviewedCommits {
    const keyOf = (step: ReviewedStep) => `${step.projectId}@${step.commitSha}`
    const deployed = new Set(turns.flatMap(turn => turn.deployments).map(keyOf))
    const commits = turns.flatMap(turn => turn.commits)
    const ret: ReviewedCommits = { made: commits.length, superseded: 0, undeployed: 0 }
    // from the last commit to the first, so a project is known to have been deployed later when a commit of it is read
    const deployedLater = new Set<string | null>()
    for (const commit of commits.reverse()) {
        if (deployed.has(keyOf(commit))) {
            deployedLater.add(commit.projectId)
        } else if (deployedLater.has(commit.projectId)) {
            ret.superseded++
        } else {
            ret.undeployed++
        }
    }
    return ret
}

// the characters of a call's arguments a kept step holds before the mark that says they were cut off
const STEP_INPUT_COMPARED = 297

const SEVERITY_ORDER = ['danger', 'warn', 'success']

// what a flag says about the turn that carries it, with what the turn's record and steps add
function flagDetail(flag: UseTurnFlagType, turn: number, record: UseTurnRecord, steps: ReviewedStep[]): string {
    const issues = record.issues.filter(issue => issue.flag === flag)
    const repeated = [...new Set(steps.filter(step => step.repeated).map(step => step.label))]
    let ret = FLAGS[flag].description
    if (issues.length) {
        ret = `${ret}: ${issues.map(issue => `${issue.subject} (${issue.detail})`).join('; ')}`
    } else if (flag === UseTurnFlagType.CONTINUED && turn > 1) {
        ret = `The member only told Kin to carry on, so turn ${turn - 1} stopped before its work was done`
    } else if (flag === UseTurnFlagType.REPEATED_CALL && repeated.length) {
        ret = `${ret}: ${repeated.join(', ')}`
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

// the tool calls of a turn, each marked when an earlier one named the same tool with the same arguments. A turn's
// transcript holds its calls whole; a turn without one is read from the start of each call its reply kept.
function readSteps(kept: UseStep[], transcript: UseTranscriptEntry[]): ReviewedStep[] {
    const ret = transcript.length
        ? transcript.filter(entry => entry.type === UseTranscriptEntryType.TOOL_CALL).map(entry => reviewStep({
            tool: entry.tool ?? '', input: entry.input ?? '', result: entry.result ?? '', started: entry.started,
            durationMs: entry.durationMs, failed: entry.failed
        }, entry.title, true))
        : kept.map(step => reviewStep(step, null, false))
    // the record's flag for a repeated call compares the start of each call's arguments, which is what a kept step holds
    const called = new Set<string>()
    for (const step of ret) {
        const call = `${step.step.tool} ${step.step.input.slice(0, STEP_INPUT_COMPARED)}`
        step.repeated = called.has(call)
        called.add(call)
    }
    return ret
}

// the steps as the rows a turn lists: the first wait for a commit's deployment is told with that commit, and has no
// row of its own
function pairDeployments(steps: ReviewedStep[]): ReviewedStep[] {
    const ret: ReviewedStep[] = []
    for (const step of steps) {
        const commit = step.type === ReviewStepType.DEPLOYMENT
            ? ret.find(row => row.type === ReviewStepType.COMMIT && !!row.commitSha && row.commitSha === step.commitSha
                              && row.projectId === step.projectId && !row.deployment)
            : undefined
        if (commit) {
            commit.deployment = step
        } else {
            ret.push(step)
        }
    }
    return ret
}

// the answers of the model and the rows of steps in the order they started, each answer with the words the
// transcript kept of it
function placeEvents(modelCalls: UseModelCall[], rows: ReviewedStep[], transcript: UseTranscriptEntry[]): ReviewedEvent[] {
    // an answer's words are placed with the model call that was asked for it at the same instant
    const said = new Map(transcript.filter(entry => entry.type === UseTranscriptEntryType.ANSWER)
                                   .map(entry => [Date.parse(entry.started), entry.text ?? '']))
    return [
        ...modelCalls.map(call => ({ started: Date.parse(call.started), call, said: said.get(Date.parse(call.started)) })),
        // a step recorded before calls were timed sorts after the answers
        ...rows.map(step => ({ started: step.step.started ? Date.parse(step.step.started) : Number.MAX_SAFE_INTEGER, step }))
    ].sort((a, b) => a.started - b.started)
}

function timeOf(durationMs: number, modelCalls: UseModelCall[], steps: ReviewedStep[]): ReviewedTime {
    const spent = (matching: ReviewedStep[]) => matching.reduce((sum, step) => sum + (step.step.durationMs ?? 0), 0)
    const model = modelCalls.reduce((sum, call) => sum + call.durationMs, 0)
    const deployment = spent(steps.filter(step => step.type === ReviewStepType.DEPLOYMENT))
    const tools = spent(steps.filter(step => step.type !== ReviewStepType.DEPLOYMENT))
    return { model, tools, deployment, other: Math.max(0, durationMs - model - tools - deployment) }
}

function reviewTurn(number: number, exchange: Exchange, messages: UseMessage[], transcript: UseTranscriptEntry[]): ReviewedTurn {
    const { messageIndex, record } = exchange
    const replyIndex = record ? record.replyIndex : messages[messageIndex + 1]?.role === UseMessageRole.ASSISTANT ? messageIndex + 1 : null
    const reply = replyIndex !== null ? messages[replyIndex] : undefined
    const modelCalls = record?.modelCalls ?? []
    const recordFlags = record?.flags ?? []
    const steps = readSteps(reply?.steps ?? [], transcript)
    const events = placeEvents(modelCalls, pairDeployments(steps), transcript)
    // the words of the turn's last answer are its closing reply, which is shown once, after the steps; a turn with
    // no transcript keeps its words in its reply alone
    const last = events[events.length - 1]
    const placed = events.some(event => event.said !== undefined)
    const closing = placed ? last?.said ?? '' : reply?.text ?? ''
    if (placed && last?.said) {
        last.said = undefined
    }
    // a failed call the record says Kin got past is told as a note, as the server leaves it unflagged; the record
    // lists its failures in the order the calls failed
    const recovered = steps.filter(step => step.step.failed).filter((_, index) => record?.failures[index]?.recovered)
    const problems = steps.filter(step => step.problem && !recovered.includes(step))
    const findings: ReviewFinding[] = [
        // a flag for failed tool calls is told by the calls themselves when the reply kept them
        ...FLAG_ORDER.filter(flag => recordFlags.includes(flag) && !(flag === UseTurnFlagType.TOOL_FAILED && problems.length))
                     .map(flag => ({
                         turn: number, severity: FLAGS[flag].severity, title: FLAGS[flag].label,
                         // a flag is read from a record, so a turn that carries one has its record
                         detail: flagDetail(flag, number, record!, steps)
                     })),
        ...problems.map(step => ({ turn: number, severity: FLAGS[UseTurnFlagType.TOOL_FAILED].severity, title: step.label, detail: step.detail }))
    ]
    const worst = findings.find(finding => finding.severity === 'danger' || finding.severity === 'warn')
    const durationMs = record ? Date.parse(record.ended) - Date.parse(record.started) : 0
    return {
        number,
        position: exchange.position,
        record,
        flagged: isFlagged(recordFlags),
        // the outcome's own flag says what the outcome tag beside it already does
        flags: FLAG_ORDER.filter(flag => recordFlags.includes(flag) && flag as string !== record?.outcome),
        notes: [
            ...NOTE_ORDER.filter(flag => recordFlags.includes(flag))
                         .map(flag => ({ label: FLAGS[flag].label, detail: flagDetail(flag, number, record!, steps) })),
            ...recovered.map(step => ({ label: `${step.label}, and Kin got past it`, detail: step.detail }))
        ],
        severity: SEVERITY_ORDER.find(severity => findings.some(finding => finding.severity === severity)) ?? 'success',
        durationMs,
        time: timeOf(durationMs, modelCalls, steps),
        sent: record?.started ?? messages[messageIndex]?.sent ?? null,
        message: messages[messageIndex]?.text ?? '',
        reply: closing,
        events,
        commits: steps.filter(step => step.type === ReviewStepType.COMMIT && !step.problem),
        deployments: steps.filter(step => step.type === ReviewStepType.DEPLOYMENT && !step.problem),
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
