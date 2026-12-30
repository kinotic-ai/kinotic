import { readFileSync } from 'node:fs'
import { constants } from 'node:os'
import { readableText } from './log.ts'

/** What ended the microservice process, as well as the supervisor can tell. */
export type ProcessEndType =
    /** It ended by itself, with an error nobody caught or by exiting. */
    | 'EXITED'
    /** Its code could not be loaded: the entry file or a module is missing, or one does not parse. */
    | 'NOT_LOADED'
    /** It needed more memory than there is. */
    | 'OUT_OF_MEMORY'
    /** A signal ended it. */
    | 'KILLED'

/** How the microservice process ended. */
export interface ProcessEnd {
    type: ProcessEndType
    /** The code it ended with, 128 plus the signal number for a signal. */
    exitCode: number
    /** The last error it printed, or its last line when none reads as one; null when it printed nothing. */
    message: string | null
}

/** The most characters of a message, which the node accepts no more than. */
const MAX_MESSAGE_LENGTH = 500

// What bun prints when it cannot load a module: one that is missing, one without the export asked for,
// and one that does not parse, whose position has no function and so is indented less than a stack frame
const NOT_LOADED = [
    /^error: (?:Module not found|Cannot find (?:module|package)) /m,
    /^SyntaxError: .+ not found in module /m,
    /^error: .+\n {4}at \S+:\d+:\d+$/m,
]

const OUT_OF_MEMORY = /\bout of memory\b/i

// An error as bun prints it: its class, or `error` for a plain one
const ERROR_LINE = /^(?:error|\w*(?:Error|Exception)): \S/

// The frames under an error, and the version bun ends its report with
const NOT_A_MESSAGE = /^\s*(?:at .+)?$|^Bun v\d/

/** How many processes the VM's kernel has killed for want of memory, or 0 where it does not say. */
export function countMemoryKills(): number {
    try {
        return Number(/^oom_kill (\d+)$/m.exec(readFileSync('/proc/vmstat', 'utf-8'))?.[1] ?? 0)
    } catch {
        return 0
    }
}

/**
 * Tells how the process ended from what the runtime and the kernel say of it.
 *
 * @param code the code it exited with, or null when a signal ended it
 * @param signal the signal that ended it, or null
 * @param output the end of what it printed
 * @param memoryKills how many processes the kernel killed for want of memory while it ran
 */
export function describeEnd(code: number | null, signal: NodeJS.Signals | null, output: string, memoryKills: number): ProcessEnd {
    const text = readableText(output)
    const lines = text.split('\n').filter(line => !NOT_A_MESSAGE.test(line))
    const message = lines.findLast(line => ERROR_LINE.test(line)) ?? lines.at(-1) ?? null
    let type: ProcessEndType
    if ((signal === 'SIGKILL' && memoryKills > 0) || (code !== 0 && message !== null && OUT_OF_MEMORY.test(message))) {
        type = 'OUT_OF_MEMORY'
    } else if (signal !== null) {
        type = 'KILLED'
    } else if (code === 1 && NOT_LOADED.some(pattern => pattern.test(text))) {
        type = 'NOT_LOADED'
    } else {
        type = 'EXITED'
    }
    return {
        type,
        exitCode: signal === null ? code! : 128 + constants.signals[signal],
        message: message?.trim().slice(0, MAX_MESSAGE_LENGTH) ?? null,
    }
}
