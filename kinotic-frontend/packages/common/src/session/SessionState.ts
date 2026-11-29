import { ConnectedInfo, Kinotic } from '@kinotic-ai/core'
import { serverOverrides } from '../util/helpers'

export interface ISessionState {
    connectedInfo: ConnectedInfo | null

    isAuthenticated(): boolean

    /**
     * Opens the realtime connection, authenticated by the session cookie a prior REST login
     * established. Resolves with the connection's {@link ConnectedInfo} once connected; rejects when the gateway says there is no valid session — so
     * on app start it doubles as the "is the browser still signed in?" check. A gateway that cannot
     * answer at all is waited out, so the call stays pending for as long as the server is unreachable.
     * Overlapping login/logout calls run one at a time, so only a single realtime connection is ever open.
     */
    login(): Promise<ConnectedInfo>

    /** Destroys the server session and closes the realtime connection. */
    logout(): Promise<void>
}

/**
 * The page's session as an app renders it: the {@link ConnectedInfo} of {@code Kinotic.session}, held in a
 * field a Vue app makes reactive.
 */
export class SessionState implements ISessionState {
    public connectedInfo: ConnectedInfo | null = null

    public async login(): Promise<ConnectedInfo> {
        this.connectedInfo = null
        let ret: ConnectedInfo
        try {
            ret = await Kinotic.session.resume({server: serverOverrides()})
        } catch (reason: any) {
            // the connection handler stored the connection if it was established before the login failed
            this.connectedInfo = null
            throw new Error(reason ? String(reason) : 'Session authentication failed')
        }
        this.connectedInfo = ret
        return ret
    }

    public async logout(): Promise<void> {
        this.connectedInfo = null
        await Kinotic.session.logout()
        // a login() still pending when this was called stored its connection after the clear above
        this.connectedInfo = null
    }

    public isAuthenticated(): boolean {
        return this.connectedInfo !== null
    }
}
