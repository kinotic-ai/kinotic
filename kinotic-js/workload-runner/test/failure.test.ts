import { describe, expect, it } from 'bun:test'
import { spawnSync } from 'node:child_process'
import { join } from 'node:path'

const FAILURE = join(import.meta.dir, '..', 'src', 'failure.ts')
const LOG = join(import.meta.dir, '..', 'src', 'log.ts')

/**
 * Prints the reason the failure module gives for the error the script throws, in a process whose
 * environment holds the credentials a deployment workload is given.
 */
function reasonFor(errorExpression: string, env: Record<string, string> = {}): string {
    const script = `import { failureReason, StepFailure } from ${JSON.stringify(FAILURE)}\n`
                   + `process.stdout.write(failureReason(${errorExpression}))`
    const result = spawnSync('bun', ['-e', script], { env: { ...process.env, ...env }, encoding: 'utf-8' })
    expect(result.status).toBe(0)
    return result.stdout
}

describe('failure reason', () => {

    it('is the error message when no step output comes with it', () => {
        expect(reasonFor(`new Error('artifacts: packages/ui/admin has no name')`))
            .toBe('artifacts: packages/ui/admin has no name')
    })

    it('follows the message with what the step printed, as a terminal shows it', () => {
        const output = JSON.stringify('\x1b[31merror\x1b[39m src/Order.ts(3,1): TS2322\nInstalling 10%\rInstalling 100%\n')
        expect(reasonFor(`new StepFailure('bun sync exited with 1', ${output})`))
            .toBe('bun sync exited with 1\nerror src/Order.ts(3,1): TS2322\nInstalling 100%\n')
    })

    it('replaces every credential the workload holds', () => {
        const env = { KINOTIC_CLIENT_SECRET: 'client-secret-value', GIT_TOKEN: 'git-token-value' }
        const reason = reasonFor(`new StepFailure('bun build exited with 1', 'env: KINOTIC_CLIENT_SECRET=client-secret-value GIT=git-token-value')`, env)

        expect(reason).toBe('bun build exited with 1\nenv: KINOTIC_CLIENT_SECRET=*** GIT=***')
    })

    it('keeps the message and the end of the output within 4,000 characters', () => {
        const reason = reasonFor(`new StepFailure('kinotic sync exited with 1', 'first line\\n' + 'x'.repeat(5000) + '\\nlast line')`)

        expect(reason.length).toBe(4000)
        expect(reason.startsWith('kinotic sync exited with 1\n')).toBeTrue()
        expect(reason.endsWith('\nlast line')).toBeTrue()
        expect(reason).not.toContain('first line')
    })
})

describe('output tail', () => {

    it('keeps the last forty lines a child printed on either stream', () => {
        const script = `import { spawn } from 'node:child_process'\n`
                       + `import { forwardOutput } from ${JSON.stringify(LOG)}\n`
                       + `const child = spawn('sh', ['-c', 'for i in $(seq 1 50); do echo out$i; done; echo err >&2'], { stdio: ['ignore', 'pipe', 'pipe'] })\n`
                       + `const tail = forwardOutput(child)\n`
                       + `child.on('close', () => console.error('TAIL:' + JSON.stringify(tail.lines())))`
        const result = spawnSync('bun', ['-e', script], { encoding: 'utf-8' })

        const lines = (JSON.parse(result.stderr.split('TAIL:')[1]!) as string).split('\n')
        expect(lines.length).toBe(40)
        expect(lines).toContain('err')
        expect(lines).toContain('out50')
        expect(lines).not.toContain('out10')
    })
})
