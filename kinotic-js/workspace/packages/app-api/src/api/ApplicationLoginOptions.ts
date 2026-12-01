import type { ServerInfo, SessionKeepAliveMode } from '@kinotic-ai/core'

/**
 * How an {@link ApplicationLogin} signs in and keeps its session.
 */
export interface ApplicationLoginOptions {

    /**
     * The application's API host, to connect to and to send the sign-in requests to. Absent, it is the
     * one the deployment handed the UI's build, as the {@code KINOTIC_HOST}, {@code KINOTIC_PORT} and
     * {@code KINOTIC_USE_SSL} variables under the prefix the build tool exposes to a page: {@code VITE_}
     * for Vite, {@code NEXT_PUBLIC_} for Next.js, {@code PUBLIC_} for Rsbuild. A UI built with another
     * tool gives the server here. A call of a login that has no server, in a build that was handed no
     * host or a port that is not one, rejects.
     */
    server?: ServerInfo

    /**
     * The tenant to sign in to from a page that is not one of the tenant's sites; a page served at a
     * tenant's site signs in to that tenant without it.
     */
    tenantId?: string

    /**
     * What keeps the session alive while the page's connection is open; absent,
     * {@link SessionKeepAliveMode.ACTIVITY}.
     * <ul>
     *   <li>{@link SessionKeepAliveMode.ACTIVITY}: the session expires once it has gone unused, by any
     *       page's requests and any connection's messages, for the server's session timeout.</li>
     *   <li>{@link SessionKeepAliveMode.CONNECTION}: an open connection keeps the session alive by
     *       itself, so a page left open stays signed in.</li>
     *   <li>{@link SessionKeepAliveMode.NONE}: a connection keeps no session alive.</li>
     * </ul>
     */
    sessionKeepAlive?: SessionKeepAliveMode
}
