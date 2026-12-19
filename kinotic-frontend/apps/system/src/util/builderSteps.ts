import type { UseStep } from '@kinotic-ai/app-api'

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

export function firstLine(text: string): string {
    return text.split('\n', 1)[0] ?? ''
}

export function shortSha(sha: string): string {
    return sha.slice(0, 7)
}

// what a call of one of the builder's own tools did; a function of one of Kinotic's services is told by its title
interface BuilderTool {
    /** What the tool is called where its calls are counted. */
    name: string
    type: ReviewStepType
    /**
     * Writes what the call did onto its step: the label, the detail and whether it went wrong.
     *
     * @param result what the call answered, without the prefix of a failed call
     * @return why the call went wrong, when that is more than the first line of its answer
     */
    read: (step: ReviewedStep, input: string, result: string) => string | void
}

function commitOf(step: ReviewedStep): string {
    return step.commitSha ? shortSha(step.commitSha) : ''
}

const BUILDER_TOOLS: Record<string, BuilderTool> = {
    listProjectFiles: {
        name: 'List the files', type: ReviewStepType.READ,
        read: step => { step.label = 'Listed the project\'s files' }
    },
    readProjectFiles: {
        name: 'Read files', type: ReviewStepType.READ,
        read: (step, input) => {
            const paths = listArgument(input, 'paths')
            const commit = commitOf(step)
            step.label = `Read ${paths.values.length}${paths.cutOff ? '+' : ''} file${paths.values.length === 1 && !paths.cutOff ? '' : 's'}${commit ? ` at ${commit}` : ''}`
            step.detail = paths.values.map(path => path.split('/').pop()).join(', ')
        }
    },
    listProjectCommits: {
        name: 'List the commits', type: ReviewStepType.READ,
        read: step => { step.label = 'Listed the latest commits' }
    },
    readProjectCommit: {
        name: 'Read a commit', type: ReviewStepType.READ,
        read: step => { step.label = `Read the changes of ${commitOf(step) || 'a commit'}` }
    },
    readSkill: {
        name: 'Read a guide', type: ReviewStepType.GUIDE,
        read: (step, input) => {
            step.label = `Read the guide ${argument(input, 'skill') ?? ''}`
            step.detail = argument(input, 'file') ?? ''
        }
    },
    writeProjectFiles: {
        name: 'Commit', type: ReviewStepType.COMMIT,
        read: (step, input, result) => {
            const committed = /^Committed ([0-9a-f]+)/.exec(result)
            step.commitSha = committed?.[1] ?? null
            step.label = committed ? `Committed ${shortSha(committed[1] ?? '')}` : 'Commit not made'
            step.detail = argument(input, 'message') ?? ''
            step.problem = step.problem || !committed
        }
    },
    waitForDeployment: {
        name: 'Deployment', type: ReviewStepType.DEPLOYMENT,
        read: (step, _input, result) => {
            let reason: string | undefined
            if (result.startsWith('The deployment is running')) {
                step.problem = step.problem || result.includes('not serving this commit yet')
                step.label = step.problem ? 'Deployed, not serving yet' : 'Deployed'
                step.detail = result.split('\n').slice(1).join(', ')
            } else if (result.startsWith('The deployment failed')) {
                reason = result.slice('The deployment failed: '.length)
                step.label = 'Deployment failed'
                step.detail = reason
                step.problem = true
            } else {
                step.label = 'Deployment did not finish'
                step.problem = true
            }
            return reason
        }
    },
    reportMissingFeature: {
        name: 'Report a missing feature', type: ReviewStepType.REPORT,
        read: (step, input) => {
            step.label = 'Reported a missing feature'
            step.detail = argument(input, 'feature') ?? ''
        }
    },
    reportWrongResult: {
        name: 'Report what the member says is wrong', type: ReviewStepType.REPORT,
        read: (step, input) => {
            step.label = 'Reported what the member says is wrong'
            step.detail = argument(input, 'problem') ?? ''
        }
    }
}

/** What a tool is called for a reviewer: its title when it has one, since a service's function has a generated name. */
export function toolName(tool: string, title: string | null): string {
    return BUILDER_TOOLS[tool]?.name ?? title ?? (/^[a-z0-9]{16,}$/.test(tool) ? 'A Kinotic service' : tool)
}

/**
 * Reads a tool call into what it did.
 *
 * @param step  the call, as a reply keeps it or as a turn's transcript does
 * @param title what the call is called for a person to read, or null when its tool has no title
 * @param whole whether the step holds all of the call's arguments and answer
 */
export function reviewStep(step: UseStep, title: string | null, whole: boolean): ReviewedStep {
    const input = step.input ?? ''
    // a call that failed answers with what went wrong behind a prefix that says whose failure it is
    const result = (step.result ?? '').replace(/^The (?:function|call) failed: /, '')
    const tool = BUILDER_TOOLS[step.tool]
    const ret: ReviewedStep = {
        step, whole, type: tool?.type ?? ReviewStepType.SERVICE, label: toolName(step.tool, title), detail: '', problem: step.failed,
        repeated: false, commitSha: argument(input, 'commitSha'), projectId: argument(input, 'projectId'), arguments: reviewArguments(input)
    }
    let reason: string | void = undefined
    if (tool) {
        reason = tool.read(ret, input, result)
    } else {
        ret.detail = ret.arguments.map(kept => kept.value.split('\n', 1)[0]).join(', ')
    }
    if (ret.problem && (step.failed || !ret.detail)) {
        ret.detail = reason ?? firstLine(result)
    }
    return ret
}
