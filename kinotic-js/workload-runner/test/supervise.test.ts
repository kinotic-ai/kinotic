import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { type ChildProcess, spawn } from 'node:child_process'
import { existsSync, mkdirSync, readFileSync, renameSync, rmSync, symlinkSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { tmpdir } from 'node:os'

const SUPERVISE = join(import.meta.dir, '..', 'src', 'supervise.ts')

describe('supervise entrypoint', () => {

    let appDir: string
    let supervisor: ChildProcess | null = null

    beforeEach(() => {
        appDir = join(tmpdir(), `workload-runner-supervise-${crypto.randomUUID()}`)
        mkdirSync(appDir, { recursive: true })
    })

    afterEach(async () => {
        // SIGTERM lets the supervisor stop its microservice; a SIGKILL would orphan it
        if (supervisor) {
            const stopping = supervisor
            const exited = new Promise<void>(resolve => stopping.once('exit', () => resolve()))
            stopping.kill('SIGTERM')
            await Promise.race([exited, Bun.sleep(5_000).then(() => stopping.kill('SIGKILL'))])
        }
        supervisor = null
        rmSync(appDir, { recursive: true, force: true })
    })

    /** Runs the supervisor the way its workload does: as a process over a checkout dir. */
    function startSupervisor(env: Record<string, string> = {}, bunOptions: string[] = []): void {
        supervisor = spawn('bun', [...bunOptions, SUPERVISE], {
            env: {
                ...process.env,
                KINOTIC_APP_DIR: appDir,
                KINOTIC_APP_ENTRY: 'service.ts',
                KINOTIC_RELOAD_POLL_MS: '100',
                ...env,
            },
            stdio: 'ignore',
        })
    }

    function startCount(): number {
        try {
            return readFileSync(join(appDir, 'starts.log'), 'utf-8').split('\n').filter(Boolean).length
        } catch {
            return 0
        }
    }

    async function waitForStarts(count: number, timeoutMs: number): Promise<void> {
        const deadline = Date.now() + timeoutMs
        while (startCount() < count) {
            if (Date.now() > deadline) {
                throw new Error(`expected ${count} starts, saw ${startCount()}`)
            }
            await Bun.sleep(50)
        }
    }

    // Mirrors the sync entrypoint's atomic write + rename
    function writeSentinel(content: string): void {
        mkdirSync(join(appDir, '.kinotic'), { recursive: true })
        writeFileSync(join(appDir, '.kinotic', 'reload.tmp'), content)
        renameSync(join(appDir, '.kinotic', 'reload.tmp'), join(appDir, '.kinotic', 'reload'))
    }

    it('restarts the microservice when the sentinel changes', async () => {
        writeFileSync(join(appDir, 'service.ts'),
                      `import { appendFileSync } from 'node:fs'
                       appendFileSync('starts.log', 'start\\n')
                       setInterval(() => {}, 1000)`)
        startSupervisor()
        await waitForStarts(1, 10_000)

        writeSentinel('sha-1')
        await waitForStarts(2, 10_000)

        // A second write while running restarts again; an unchanged sentinel would not
        writeSentinel('sha-2')
        await waitForStarts(3, 10_000)
    }, 40_000)

    it('mirrors its own and the microservice output into the node log directory', async () => {
        const logDir = join(appDir, 'logs')
        mkdirSync(logDir)
        writeFileSync(join(appDir, 'service.ts'),
                      `import { appendFileSync } from 'node:fs'
                       appendFileSync('starts.log', 'start\\n')
                       console.log('service says hello')
                       console.log({ greeting: 'hello' })
                       console.error('service says oops')
                       setInterval(() => {}, 1000)`)
        startSupervisor({ KINOTIC_LOG_DIR: logDir, KINOTIC_LOG_MAX_SIZE_MB: '1', KINOTIC_LOG_MAX_FILES: '1' })
        await waitForStarts(1, 10_000)

        const deadline = Date.now() + 5_000
        let content = ''
        while (!content.includes('service says oops')) {
            if (Date.now() > deadline) {
                throw new Error(`log file never carried the service output: ${JSON.stringify(content)}`)
            }
            await Bun.sleep(50)
            content = existsSync(join(logDir, 'workload.log')) ? readFileSync(join(logDir, 'workload.log'), 'utf-8') : ''
        }
        expect(content).toContain('[workload-runner] starting service.ts')
        expect(content).toContain('service says hello')
        // bun colors an inspected object only when forced to, its output being a pipe
        expect(content).toMatch(/\x1b\[[0-9;]*mgreeting/)
    }, 40_000)

    it('respawns a crashed microservice', async () => {
        writeFileSync(join(appDir, 'service.ts'),
                      `import { appendFileSync } from 'node:fs'
                       appendFileSync('starts.log', 'start\\n')
                       process.exit(1)`)
        startSupervisor()

        // Two starts prove the crash respawn; the first comes at once
        await waitForStarts(2, 10_000)
    }, 40_000)

    describe('process report', () => {

        interface ProcessReport {
            commitSha: string | null
            up: boolean
            lastEnd: { type: string, exitCode: number, message: string | null } | null
            crashCount: number
        }

        let statusFile: string

        beforeEach(() => {
            statusFile = join(appDir, 'status.json')
        })

        async function waitForReport(what: string, matches: (report: ProcessReport) => boolean): Promise<ProcessReport> {
            const deadline = Date.now() + 20_000
            let last: ProcessReport | null = null
            while (last === null || !matches(last)) {
                if (Date.now() > deadline) {
                    throw new Error(`never reported ${what}; last: ${JSON.stringify(last)}`)
                }
                await Bun.sleep(20)
                last = existsSync(statusFile) ? JSON.parse(readFileSync(statusFile, 'utf-8')) : null
            }
            return last
        }

        it('reports the commit that is up, and the next one once it is loaded', async () => {
            writeFileSync(join(appDir, 'service.ts'), 'setInterval(() => {}, 1000)')
            writeSentinel('sha-1')
            startSupervisor({ KINOTIC_STATUS_FILE: statusFile })

            expect(await waitForReport('sha-1 starting', report => !report.up))
                .toEqual({ commitSha: 'sha-1', up: false, lastEnd: null, crashCount: 0 })
            await waitForReport('sha-1 up', report => report.up && report.commitSha === 'sha-1')

            writeSentinel('sha-2')
            await waitForReport('sha-2 starting', report => !report.up && report.commitSha === 'sha-2')
            await waitForReport('sha-2 up', report => report.up && report.commitSha === 'sha-2')
        }, 40_000)

        it('keeps restarting a microservice that ends every time, and reports how often and how it ended', async () => {
            // The backoffs add up to an hour, so the supervisor waits a thousandth of each and notes it
            const preload = join(appDir, 'fast-respawn.ts')
            writeFileSync(preload,
                          `import { appendFileSync } from 'node:fs'
                           const setTimer = globalThis.setTimeout
                           globalThis.setTimeout = ((callback: () => void, ms: number) => {
                               const respawn = callback.name === 'startChild'
                               if (respawn) {
                                   appendFileSync(${JSON.stringify(join(appDir, 'backoffs.log'))}, ms / 1000 + ' ')
                               }
                               return setTimer(callback, respawn ? ms / 1000 : ms)
                           }) as typeof setTimeout`)
            writeFileSync(join(appDir, 'service.ts'), 'process.exit(3)')
            startSupervisor({ KINOTIC_STATUS_FILE: statusFile }, ['--preload', preload])

            const crashed = await waitForReport('many crashes', report => report.crashCount >= 20)
            expect(crashed.up).toBe(false)
            expect(crashed.lastEnd).toEqual({ type: 'EXITED', exitCode: 3, message: null })
            expect(supervisor!.exitCode).toBeNull()
            expect(readFileSync(join(appDir, 'backoffs.log'), 'utf-8')).toStartWith('0 10 20 40 80 160 300 300 300 ')
        }, 40_000)

        it('reports a microservice that recovered as up, and starts its count over once it has stayed up', async () => {
            // a hundredth of the backoff, and of the waits for a process that has crashed to be up and to be stable
            const preload = join(appDir, 'fast-recovery.ts')
            writeFileSync(preload,
                          `const setTimer = globalThis.setTimeout
                           globalThis.setTimeout = ((callback: () => void, ms: number) =>
                               setTimer(callback, ms >= 10_000 ? ms / 100 : ms)) as typeof setTimeout`)
            writeFileSync(join(appDir, 'service.ts'),
                          `import { appendFileSync, readFileSync } from 'node:fs'
                           appendFileSync('starts.log', 'start\\n')
                           if (readFileSync('starts.log', 'utf-8').split('\\n').length < 4) {
                               throw new Error('no database yet')
                           }
                           setInterval(() => {}, 1000)`)
            startSupervisor({ KINOTIC_STATUS_FILE: statusFile }, ['--preload', preload])

            const recovered = await waitForReport('the recovery', report => report.up)
            expect(recovered.crashCount).toBe(2)
            expect(recovered.lastEnd!.message).toBe('error: no database yet')
            expect(await waitForReport('a count started over', report => report.crashCount === 0 && report.up))
                .toEqual({ commitSha: null, up: true, lastEnd: null, crashCount: 0 })
        }, 40_000)

        it('counts the crashes of a commit from its own first start', async () => {
            writeFileSync(join(appDir, 'service.ts'), 'process.exit(1)')
            writeSentinel('sha-1')
            startSupervisor({ KINOTIC_STATUS_FILE: statusFile })
            expect((await waitForReport('two crashes', report => report.crashCount === 2)).up).toBe(false)

            writeFileSync(join(appDir, 'service.ts'), 'process.kill(process.pid, "SIGKILL")')
            writeSentinel('sha-2')
            const killed = await waitForReport('a crash of sha-2', report => report.commitSha === 'sha-2' && report.crashCount > 0)
            expect(killed.crashCount).toBe(1)
            expect(killed.lastEnd).toEqual({ type: 'KILLED', exitCode: 137, message: null })
        }, 40_000)

        // Each service is run by bun itself, whose own words say what went wrong
        const ends: Array<{ what: string, service: string | null, type: string, message: string }> = [
            { what: 'an error nobody caught', type: 'EXITED', message: 'TypeError: no database url',
              service: `console.log('starting')\nthrow new TypeError('no database url')` },
            { what: 'a dependency that does not answer', type: 'EXITED', message: 'error: connect ECONNREFUSED 127.0.0.1:1',
              service: `import net from 'node:net'\nnet.connect(1, '127.0.0.1')` },
            { what: 'a dependency that answers with something else', type: 'EXITED', message: 'SyntaxError: JSON Parse error',
              service: `JSON.parse('<html>')` },
            { what: 'an exit after a line of its own', type: 'EXITED', message: 'giving up',
              service: `console.log('giving up')\nprocess.exit(1)` },
            { what: 'an entry file that is missing', type: 'NOT_LOADED', message: 'error: Module not found "service.ts"', service: null },
            { what: 'a module that is missing', type: 'NOT_LOADED', message: `error: Cannot find module './nope'`,
              service: `import nope from './nope'\nconsole.log(nope)` },
            { what: 'an export that is missing', type: 'NOT_LOADED', message: `SyntaxError: Export named 'nope' not found`,
              service: `import { nope } from './other.ts'\nconsole.log(nope)` },
            { what: 'code that does not parse', type: 'NOT_LOADED', message: 'error: Unexpected ;', service: 'const a = ;' },
            { what: 'memory it could not have', type: 'OUT_OF_MEMORY', message: 'RangeError: Out of memory',
              service: `throw new RangeError('Out of memory')` },
        ]
        for (const { what, service, type, message } of ends) {
            it(`says that the microservice ended for ${what}`, async () => {
                writeFileSync(join(appDir, 'other.ts'), 'export const other = 1')
                if (service !== null) {
                    writeFileSync(join(appDir, 'service.ts'), service)
                }
                startSupervisor({ KINOTIC_STATUS_FILE: statusFile })

                const { lastEnd } = await waitForReport('a crash', report => report.lastEnd !== null)
                expect(lastEnd!.type).toBe(type)
                expect(lastEnd!.exitCode).toBe(1)
                expect(lastEnd!.message).toStartWith(message)
            }, 40_000)
        }

        it('gives the microservice the secrets of the file the node names, and deletes the file', async () => {
            const secretsFile = join(appDir, 'secrets.json')
            writeFileSync(secretsFile, JSON.stringify({ KINOTIC_CLIENT_SECRET: 'machine-secret' }))
            writeFileSync(join(appDir, 'service.ts'),
                          `import { existsSync, writeFileSync } from 'node:fs'
                           writeFileSync('seen.json', JSON.stringify({
                               secret: process.env.KINOTIC_CLIENT_SECRET,
                               file: process.env.KINOTIC_SECRETS_FILE ?? null,
                               fileExists: existsSync(${JSON.stringify(secretsFile)}),
                           }))
                           throw new Error(\`refused \${process.env.KINOTIC_CLIENT_SECRET}\`)`)
            startSupervisor({ KINOTIC_STATUS_FILE: statusFile, KINOTIC_SECRETS_FILE: secretsFile })

            // a secret that arrived in the file is kept out of the report as one from the environment is
            expect((await waitForReport('a crash', report => report.lastEnd !== null)).lastEnd!.message).toBe('error: refused ***')
            expect(JSON.parse(readFileSync(join(appDir, 'seen.json'), 'utf-8')))
                .toEqual({ secret: 'machine-secret', file: null, fileExists: false })
        }, 40_000)

        it('leaves the credentials of the microservice out of what it reports', async () => {
            writeFileSync(join(appDir, 'service.ts'), 'throw new Error(`refused ${process.env.KINOTIC_CLIENT_SECRET}`)')
            startSupervisor({ KINOTIC_STATUS_FILE: statusFile, KINOTIC_CLIENT_SECRET: 'machine-secret' })

            expect((await waitForReport('a crash', report => report.lastEnd !== null)).lastEnd!.message).toBe('error: refused ***')
        }, 40_000)

        it('reports no part of a credential that scrolled half out of the output it keeps', async () => {
            // the 64 KiB kept of the line start in the middle of the credential
            writeFileSync(join(appDir, 'service.ts'),
                          `process.stdout.write(process.env.KINOTIC_CLIENT_SECRET + '.'.repeat(64 * 1024 - 8) + '\\n')
                           process.exitCode = 1`)
            startSupervisor({ KINOTIC_STATUS_FILE: statusFile, KINOTIC_CLIENT_SECRET: 'machine-secret' })

            expect((await waitForReport('a crash', report => report.lastEnd !== null)).lastEnd!.message).toBeNull()
        }, 40_000)
    })

    it('reports a project whose OpenTelemetry API is newer than the one its SDK is registered with', async () => {
        const logDir = join(appDir, 'logs')
        mkdirSync(logDir)
        // The copy the project's entry resolves, at a minor version no image release reaches, with the
        // exports map of the real package, which does not list its package.json
        mkdirSync(join(appDir, 'node_modules', '@opentelemetry', 'api'), { recursive: true })
        writeFileSync(join(appDir, 'node_modules', '@opentelemetry', 'api', 'package.json'),
                      JSON.stringify({ name: '@opentelemetry/api', version: '1.999.0',
                                       exports: { '.': { default: './dist/index.mjs' } } }))
        writeFileSync(join(appDir, 'service.ts'),
                      `import { appendFileSync } from 'node:fs'
                       appendFileSync('starts.log', 'start\\n')
                       setInterval(() => {}, 1000)`)
        startSupervisor({
            KINOTIC_LOG_DIR: logDir, KINOTIC_LOG_MAX_SIZE_MB: '1', KINOTIC_LOG_MAX_FILES: '1',
            OTEL_EXPORTER_OTLP_ENDPOINT: 'http://127.0.0.1:9',
            OTEL_TRACES_EXPORTER: 'none', OTEL_METRICS_EXPORTER: 'none', OTEL_LOGS_EXPORTER: 'none',
        })
        await waitForStarts(1, 10_000)

        // The supervisor forwards the microservice's stderr after the microservice has written its start
        const deadline = Date.now() + 5_000
        let content = readFileSync(join(logDir, 'workload.log'), 'utf-8')
        while (!content.includes('no traces or metrics will be exported') && Date.now() < deadline) {
            await Bun.sleep(50)
            content = readFileSync(join(logDir, 'workload.log'), 'utf-8')
        }
        expect(content).toContain('no traces or metrics will be exported')
        expect(content).toContain('@opentelemetry/api 1.999.0')
    }, 40_000)

    describe('telemetry preload', () => {

        interface OtlpRequest {
            path: string
            authorization: string | null
            body: Buffer
        }

        let collector: ReturnType<typeof Bun.serve>
        let received: OtlpRequest[]

        beforeEach(() => {
            received = []
            collector = Bun.serve({
                hostname: '127.0.0.1',
                port: 0,
                async fetch(request) {
                    received.push({
                        path: new URL(request.url).pathname,
                        authorization: request.headers.get('authorization'),
                        body: Buffer.from(await request.arrayBuffer()),
                    })
                    return new Response(new Uint8Array(0))
                },
            })
            // The project resolves @opentelemetry/api from its own install, as a checkout does
            symlinkSync(join(import.meta.dir, '..', 'node_modules'), join(appDir, 'node_modules'))
            writeFileSync(join(appDir, 'service.ts'),
                          `import { appendFileSync } from 'node:fs'
                           import { trace } from '@opentelemetry/api'
                           trace.getTracer('service').startSpan('handle-request').end()
                           appendFileSync('starts.log', 'start\\n')
                           setInterval(() => {}, 1000)`)
        })

        afterEach(() => {
            collector.stop(true)
        })

        /** The environment the node lays into a guest holding an OTLP endpoint. */
        function otlpEnvironment(scheduleDelayMs: number): Record<string, string> {
            return {
                OTEL_EXPORTER_OTLP_ENDPOINT: `http://127.0.0.1:${collector.port}`,
                OTEL_EXPORTER_OTLP_PROTOCOL: 'http/protobuf',
                OTEL_EXPORTER_OTLP_HEADERS: 'authorization=Bearer%20secret-token',
                OTEL_TRACES_EXPORTER: 'otlp',
                OTEL_METRICS_EXPORTER: 'none',
                OTEL_LOGS_EXPORTER: 'none',
                OTEL_SERVICE_NAME: 'service-under-test',
                OTEL_BSP_SCHEDULE_DELAY: String(scheduleDelayMs),
            }
        }

        async function waitForTraces(timeoutMs: number): Promise<OtlpRequest> {
            const deadline = Date.now() + timeoutMs
            let ret = received.find(r => r.path === '/v1/traces')
            while (ret === undefined) {
                if (Date.now() > deadline) {
                    throw new Error(`no trace export arrived; requests: ${JSON.stringify(received.map(r => r.path))}`)
                }
                await Bun.sleep(50)
                ret = received.find(r => r.path === '/v1/traces')
            }
            return ret
        }

        it('exports the spans the microservice records through the OpenTelemetry API', async () => {
            startSupervisor(otlpEnvironment(100))
            await waitForStarts(1, 10_000)

            const export_ = await waitForTraces(10_000)
            expect(export_.authorization).toBe('Bearer secret-token')
            // Protobuf carries strings verbatim, so the span and service names are visible as bytes
            expect(export_.body.includes('handle-request')).toBe(true)
            expect(export_.body.includes('service-under-test')).toBe(true)
        }, 40_000)

        it('flushes pending spans when the microservice is stopped', async () => {
            // A schedule delay longer than the test means only the shutdown flush can export the span
            startSupervisor(otlpEnvironment(60_000))
            await waitForStarts(1, 10_000)

            const exited = new Promise<void>(resolve => supervisor!.once('exit', () => resolve()))
            supervisor!.kill('SIGTERM')
            await Promise.race([exited, Bun.sleep(10_000).then(() => { throw new Error('supervisor did not exit') })])
            supervisor = null

            expect(received.some(r => r.path === '/v1/traces' && r.body.includes('handle-request'))).toBe(true)
        }, 40_000)
    })
})
