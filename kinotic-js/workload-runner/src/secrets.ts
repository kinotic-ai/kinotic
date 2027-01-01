import { readFileSync, rmSync } from 'node:fs'

/**
 * Takes the workload's secrets when this module loads. A node that keeps secrets out of the
 * environment names a file in KINOTIC_SECRETS_FILE, a JSON object of name to value: each entry
 * becomes an environment variable of this process, and the file is deleted, so that nothing the
 * workload runs afterwards finds it. A node that names no file has passed the secrets as
 * environment variables already.
 */
const secretsFile = process.env.KINOTIC_SECRETS_FILE
if (secretsFile) {
    const secrets: Record<string, string> = JSON.parse(readFileSync(secretsFile, 'utf-8'))
    rmSync(secretsFile)
    Object.assign(process.env, secrets)
    delete process.env.KINOTIC_SECRETS_FILE
}
