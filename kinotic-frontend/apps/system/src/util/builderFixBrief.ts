import type { UseTurnRecord } from '@kinotic-ai/system-api'

import { outcomeLabel, type ReviewedTurn } from '@/util/builderReview'
import { firstLine, ReviewStepType, type ReviewedStep } from '@/util/builderSteps'
import { formatSpan } from '@/util/formats'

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
