import type { ServerInfo } from '@kinotic-ai/core'

/**
 * The application's API host as the deployment handed it to the build of the UI: the
 * {@code KINOTIC_HOST}, {@code KINOTIC_PORT} and {@code KINOTIC_USE_SSL} variables, under the prefix the
 * UI's build tool exposes to a page ({@code VITE_} for Vite, {@code NEXT_PUBLIC_} for Next.js,
 * {@code PUBLIC_} for Rsbuild). Absent a port, it is the default port of the scheme.
 * @return the server to connect to and to send the sign-in requests to
 * @throws Error when the build was handed no host, or a port that is not one
 */
export function serverFromBuild(): ServerInfo {
    // each expression is spelled out in full, since a build tool substitutes the value for the exact text
    const host = firstSet(() => import.meta.env.VITE_KINOTIC_HOST,
                          () => process.env.NEXT_PUBLIC_KINOTIC_HOST,
                          () => process.env.PUBLIC_KINOTIC_HOST)
    const portVariable = firstSet(() => import.meta.env.VITE_KINOTIC_PORT,
                                  () => process.env.NEXT_PUBLIC_KINOTIC_PORT,
                                  () => process.env.PUBLIC_KINOTIC_PORT)
    const useSSL = firstSet(() => import.meta.env.VITE_KINOTIC_USE_SSL,
                            () => process.env.NEXT_PUBLIC_KINOTIC_USE_SSL,
                            () => process.env.PUBLIC_KINOTIC_USE_SSL) === 'true'
    if (!host) {
        throw new Error('The build was not handed the application\'s API host: it is read from VITE_KINOTIC_HOST (Vite), '
                        + 'NEXT_PUBLIC_KINOTIC_HOST (Next.js) or PUBLIC_KINOTIC_HOST (Rsbuild). '
                        + 'With another build tool, pass the server to ApplicationLogin')
    }
    let port = useSSL ? 443 : 80
    if (portVariable) {
        // parseInt would read the digits a mistyped value starts with
        port = /^\d+$/.test(portVariable) ? Number(portVariable) : NaN
        if (!(port >= 1 && port <= 65535)) {
            throw new Error(`KINOTIC_PORT is not a port: ${portVariable}`)
        }
    }
    return { host, port, useSSL }
}

/**
 * @return the value of the first read that yields one
 */
function firstSet(...reads: Array<() => string | undefined>): string | undefined {
    let ret: string | undefined
    for (const read of reads) {
        if (!ret) {
            try {
                ret = read()
            } catch {
                // a build tool leaves the other tools' expressions as they are, and the object one reads
                // from (import.meta.env, process) may not exist in the page
            }
        }
    }
    return ret
}
