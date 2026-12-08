import type {Observable} from 'rxjs'
import type {ConnectOptions} from '@/api/ConnectOptions'
import type {ConnectedInfo} from '@/api/security/ConnectedInfo'
import type {SessionEnd} from '@/api/security/SessionEnd'

/**
 * The browser session of a page: the login a gateway's REST sign-in established for it, held in the
 * session cookie, and the connection opened on that login. Calls to {@link resume} and {@link logout}
 * run one at a time, in the order they were made.
 */
export interface ISession {

    /**
     * The {@link ConnectedInfo} of the session's connection, following each reconnect, or null while
     * the session holds no connection.
     */
    readonly connectedInfo: ConnectedInfo | null

    /**
     * Opens the connection on the page's session cookie; rejects when the gateway holds no login for it.
     * A connection the client already holds is closed first, and a rejected call leaves none open. A
     * gateway that gives no answer is retried, so the call stays pending until it answers unless
     * {@link ConnectOptions#maxConnectionAttempts} bounds it.
     * @param options the server to reach and the connection's settings, resolved as {@link IKinotic#connect} resolves them
     * @return the {@link ConnectedInfo} of the connection
     */
    resume(options?: ConnectOptions): Promise<ConnectedInfo>

    /**
     * Ends the page's login on the gateway the client is connected to, or last resumed on, then closes
     * the connection. Resolves once both were tried, whether or not either succeeded.
     */
    logout(): Promise<void>

    /**
     * Emits when the session ends without this client asking, classified once: a failure ended the
     * session's connection for good, and the client has made no {@link resume} or {@link logout}
     * since. The gateway is asked which end it was: it ended the login, or the connection was lost
     * while the login lives.
     */
    readonly ended: Observable<SessionEnd>
}
