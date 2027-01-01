// first, so the credentials read below include the ones the node gave in a file
import './secrets.ts'
import type { ChildProcess } from 'node:child_process'
import { closeSync, existsSync, openSync, renameSync, rmSync, statSync, writeSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Output of the runner and of the process it runs. Everything goes to the runner's own
 * stdout and stderr, and additionally to a size-rotated file when the node asks for one:
 * a node whose VM runtime captures no stdout mounts a log directory into the guest and
 * names it in the environment, and the files under it are what that node ships.
 *
 * Environment:
 * - KINOTIC_LOG_DIR          directory to write {@link LOG_FILE} into; unset means stdout only
 * - KINOTIC_LOG_MAX_SIZE_MB  size at which the file rotates; required with the directory
 * - KINOTIC_LOG_MAX_FILES    rotated files kept beside it; required with the directory
 */

/**
 * Name of the current log file. Rotated files are {@code workload.log.1} and up, which
 * deliberately do not end in {@code .log}: the node tails every {@code *.log} under the
 * directory, and a rotation must not surface as a new file to ingest from the start.
 */
export const LOG_FILE = 'workload.log'

class RotatingLogFile {

    private fd: number
    private size: number

    constructor(private readonly path: string,
                private readonly maxBytes: number,
                private readonly maxFiles: number) {
        this.fd = openSync(path, 'a')
        this.size = statSync(path).size
    }

    write(chunk: Uint8Array): void {
        if (this.size > 0 && this.size + chunk.byteLength > this.maxBytes) {
            this.rotate()
        }
        writeSync(this.fd, chunk)
        this.size += chunk.byteLength
    }

    private rotate(): void {
        closeSync(this.fd)
        rmSync(`${this.path}.${this.maxFiles}`, { force: true })
        for (let i = this.maxFiles - 1; i >= 1; i--) {
            if (existsSync(`${this.path}.${i}`)) {
                renameSync(`${this.path}.${i}`, `${this.path}.${i + 1}`)
            }
        }
        if (this.maxFiles > 0) {
            renameSync(this.path, `${this.path}.1`)
        } else {
            rmSync(this.path)
        }
        this.fd = openSync(this.path, 'a')
        this.size = 0
    }
}

function openFromEnvironment(): RotatingLogFile | null {
    const dir = process.env.KINOTIC_LOG_DIR
    let ret: RotatingLogFile | null = null
    if (dir) {
        const maxSizeMb = Number(process.env.KINOTIC_LOG_MAX_SIZE_MB)
        const maxFiles = Number(process.env.KINOTIC_LOG_MAX_FILES)
        if (!Number.isFinite(maxSizeMb) || maxSizeMb <= 0 || !Number.isInteger(maxFiles) || maxFiles < 0) {
            throw new Error('KINOTIC_LOG_DIR is set without a valid KINOTIC_LOG_MAX_SIZE_MB and KINOTIC_LOG_MAX_FILES')
        }
        ret = new RotatingLogFile(join(dir, LOG_FILE), maxSizeMb * 1024 * 1024, maxFiles)
    }
    return ret
}

const file = openFromEnvironment()

function emit(stream: NodeJS.WriteStream, chunk: string | Uint8Array): void {
    stream.write(chunk)
    file?.write(typeof chunk === 'string' ? Buffer.from(chunk) : chunk)
}

export function log(message: string): void {
    emit(process.stdout, `${message}\n`)
}

export function logError(message: string): void {
    emit(process.stderr, `${message}\n`)
}

/**
 * Environment for a child whose output is forwarded: its output reaches a pipe rather than a terminal, so
 * chalk, picocolors and bun leave out their ANSI colors unless forced, and the console's log view renders
 * them. Spread it before the workload's own environment, so a FORCE_COLOR the workload sets wins.
 */
export const FORCED_COLOR_ENV = { FORCE_COLOR: '1' }

/** The most lines an {@link OutputTail} keeps. */
const TAIL_LINES = 40

/** The most characters an {@link OutputTail} holds before it reads off its lines. */
const TAIL_CHARACTERS = 64 * 1024

/**
 * The end of what a child printed, stdout and stderr interleaved as they arrived, so a failure
 * can say what the child printed last.
 */
export class OutputTail {

    private text = ''
    // Whether text starts inside a line
    private cut = false

    push(text: string): void {
        const whole = this.text + text
        const start = whole.length - TAIL_CHARACTERS
        if (start > 0) {
            this.cut = whole[start - 1] !== '\n'
        }
        this.text = whole.slice(-TAIL_CHARACTERS)
    }

    /** The last lines the child printed, at most forty, each of them whole. */
    lines(): string {
        const lines = this.text.replace(/\n$/, '').split('\n')
        // the rest of a line cut in a credential would hold a part of it, which redact(...) does not know
        return lines.slice(this.cut ? 1 : 0).slice(-TAIL_LINES).join('\n')
    }
}

/**
 * Forwards a child's piped stdout and stderr to the runner's own, keeping the end of both. The
 * child must have been spawned with both streams piped.
 *
 * @return the end of what the child printed, filled as it prints
 */
export function forwardOutput(child: ChildProcess): OutputTail {
    const tail = new OutputTail()
    // one decoder per stream, so a character split across two chunks of a stream decodes whole
    const stdout = new TextDecoder()
    const stderr = new TextDecoder()
    child.stdout?.on('data', chunk => {
        emit(process.stdout, chunk)
        tail.push(stdout.decode(chunk, { stream: true }))
    })
    child.stderr?.on('data', chunk => {
        emit(process.stderr, chunk)
        tail.push(stderr.decode(chunk, { stream: true }))
    })
    return tail
}

/**
 * The credentials the workload is given, in its environment or in the file of secrets.ts. They are
 * read when this module loads, ahead of the entrypoint's own code, which removes GIT_TOKEN from the
 * environment before running anything of the project's.
 */
const CREDENTIALS = ['GIT_TOKEN', 'KINOTIC_CLIENT_SECRET', 'KINOTIC_TOKEN']
    .map(name => process.env[name])
    .filter((value): value is string => !!value)

// CSI sequences, then OSC, DCS, APC and PM strings, then every other escape, as the console's LogView parses them
const ANSI_ESCAPE = /\x1b\[[0-?]*[ -\/]*[@-~]|\x1b[\]P_^X][^\x07\x1b]*(?:\x07|\x1b\\)?|\x1b[ -\/]*[0-~]?/g
// The C0 controls a line can carry besides tab and carriage return, which draw nothing
const INVISIBLE_CONTROLS = /[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]/g

/**
 * What a process printed as a person reads it: each line as a terminal shows it, with every
 * credential the workload holds replaced by `***`.
 */
export function readableText(text: string): string {
    return redact(plainText(text))
}

// Each line as a terminal shows it: escapes and invisible controls removed, and only what the last
// carriage return redraws, as a progress bar leaves it
function plainText(text: string): string {
    return text.split('\n')
               .map(line => {
                   const redraws = line.replace(ANSI_ESCAPE, '').replace(INVISIBLE_CONTROLS, '').split('\r')
                   return redraws.findLast(redraw => redraw.length > 0) ?? ''
               })
               .join('\n')
}

function redact(text: string): string {
    return CREDENTIALS.reduce((redacted, credential) => redacted.replaceAll(credential, '***'), text)
}
