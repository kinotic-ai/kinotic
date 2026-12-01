import type { ServerInfo } from '@kinotic-ai/core'

/**
 * The variables a deployment hands a UI's build to name the application's API host, as Vite exposes them
 * on {@code import.meta.env}.
 */
export interface KinoticBuildEnv {
    /** The application's API host, such as {@code acme--orders.apps-api.kinotic.io}. */
    readonly VITE_KINOTIC_HOST?: string
    /** Its port, 1 through 65535; absent, the default port of the scheme. */
    readonly VITE_KINOTIC_PORT?: string
    /** {@code "true"} when the host is reached over TLS. */
    readonly VITE_KINOTIC_USE_SSL?: string
    /** The build's other variables, so {@code import.meta.env} is accepted whether or not the UI declares these three. */
    readonly [name: string]: any
}

/**
 * The server a UI was built against.
 * @param env the build's variables; a Vite UI passes {@code import.meta.env}
 * @return the application's API host, to connect to and to send the sign-in requests to
 * @throws Error when the build was handed no host, or a port that is not one
 */
export function serverFromEnv(env: KinoticBuildEnv): ServerInfo {
    const host = env.VITE_KINOTIC_HOST
    if (!host) {
        throw new Error('VITE_KINOTIC_HOST is not set: the build was not handed the address of the application\'s API host')
    }
    const useSSL = env.VITE_KINOTIC_USE_SSL === 'true'
    let port = useSSL ? 443 : 80
    if (env.VITE_KINOTIC_PORT) {
        // parseInt would read the digits a mistyped value starts with
        port = /^\d+$/.test(env.VITE_KINOTIC_PORT) ? Number(env.VITE_KINOTIC_PORT) : NaN
        if (!(port >= 1 && port <= 65535)) {
            throw new Error(`VITE_KINOTIC_PORT is not a port: ${env.VITE_KINOTIC_PORT}`)
        }
    }
    return { host, port, useSSL }
}
