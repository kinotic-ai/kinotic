import type { SessionKeepAliveMode } from '@kinotic-ai/core'

/**
 * How an {@link ApplicationLogin} signs in and keeps its session.
 */
export interface ApplicationLoginOptions {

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
