import debug from 'debug'
import {type Observable, Subject, Subscription} from 'rxjs'
import type {ConnectOptions, ServerInfo} from '@/api/ConnectOptions'
import type {IEventBus} from '@/api/event/IEventBus'
import type {IKinotic} from '@/api/Kinotic'
import type {ConnectedInfo} from '@/api/security/ConnectedInfo'
import type {ISession} from '@/api/security/ISession'
import type {SessionEnd} from '@/api/security/SessionEnd'
import {SessionEndType} from '@/api/security/SessionEndType'
import {endLogin, holdsLogin} from './SessionRoutes'
import {Util} from './Util'

// how long a session route is waited on before the gateway counts as not answering
const SESSION_REQUEST_TIMEOUT_MS = 5000

/**
 * The {@link ISession} of an {@link IKinotic}: it opens and closes the connection through it, and reads the
 * connection's lifecycle from its event bus.
 */
export class Session implements ISession {

    private _connectedInfo: ConnectedInfo | null = null
    // the gateway of the latest resume(), which the classification of an end asks about
    private server: ServerInfo | null = null
    private inFlight: Promise<unknown> = Promise.resolve()
    // the resume() and logout() calls made so far, by which an end being classified sees that the client has moved on
    private requests: number = 0
    private subscriptions: Subscription = new Subscription()
    private readonly endedSubject: Subject<SessionEnd> = new Subject<SessionEnd>()
    private readonly debugLogger = debug('kinotic:session')

    constructor(private readonly kinotic: IKinotic) {
        this.observe(kinotic.eventBus)
    }

    public get connectedInfo(): ConnectedInfo | null {
        return this._connectedInfo
    }

    public get ended(): Observable<SessionEnd> {
        return this.endedSubject.asObservable()
    }

    /** Drops the connection the session holds, for a client that is closing it itself. */
    public release(): void {
        this._connectedInfo = null
    }

    /** Follows the connection lifecycle {@code eventBus} reports, in place of the event bus followed so far. */
    public observe(eventBus: IEventBus): void {
        this.subscriptions.unsubscribe()
        this.subscriptions = new Subscription()
        this.subscriptions.add(eventBus.connectionEstablished.subscribe((connectedInfo: ConnectedInfo) => {
            // a reconnect of the session's connection; the first connection is stored by resume()
            if (this._connectedInfo !== null) {
                this._connectedInfo = connectedInfo
            }
        }))
        this.subscriptions.add(eventBus.connectionEnded.subscribe((reason: Error | null) => {
            // An end the client reconnects from keeps the session. resume() and logout() clear
            // connectedInfo before they close the connection, and a failure before resume() succeeds
            // rejects that call, so neither is an end of the session.
            if (this._connectedInfo !== null && !this.kinotic.eventBus.isConnectionActive()) {
                this._connectedInfo = null
                // an end without a reason is a disconnect() this client made
                if (reason !== null) {
                    void this.classifyEnd(reason)
                }
            }
        }))
    }

    public resume(options?: ConnectOptions): Promise<ConnectedInfo> {
        this.requests++
        return this.serialize(async () => {
            this._connectedInfo = null
            try {
                await this.kinotic.disconnect()
            } catch (e) {
                this.debugLogger('Closing the previous connection failed: %O', e)
            }
            const resolved = Util.resolveConnectOptions(options)
            this.server = resolved.server as ServerInfo
            let ret: ConnectedInfo
            try {
                ret = await this.kinotic.connect(resolved)
            } catch (e) {
                // a connect that fails once its socket is open, as a refused service registration does, leaves it open
                await this.kinotic.disconnect().catch(error => this.debugLogger('Closing the failed connection failed: %O', error))
                throw e
            }
            this._connectedInfo = ret
            return ret
        })
    }

    public logout(): Promise<void> {
        this.requests++
        return this.serialize(async () => {
            this._connectedInfo = null
            // the login is held by the gateway the client is connected to, whichever call connected it
            const server = this.kinotic.eventBus.serverInfo ?? this.server ?? Util.resolveConnectOptions().server as ServerInfo
            try {
                await endLogin(server, AbortSignal.timeout(SESSION_REQUEST_TIMEOUT_MS))
            } catch (e) {
                this.debugLogger('The logout request failed: %O', e)
            }
            try {
                await this.kinotic.disconnect()
            } catch (e) {
                this.debugLogger('Closing the connection failed: %O', e)
            }
        })
    }

    private async classifyEnd(cause: Error): Promise<void> {
        const requestsAtEnd = this.requests
        let signedOut = false
        try {
            signedOut = !(await holdsLogin(this.server!, AbortSignal.timeout(SESSION_REQUEST_TIMEOUT_MS)))
        } catch (e) {
            this.debugLogger('The session check failed: %O', e)
        }
        // a resume() or logout() made while the gateway answered is the client's own answer to this end
        if (this.requests === requestsAtEnd) {
            this.endedSubject.next({type: signedOut ? SessionEndType.SIGNED_OUT : SessionEndType.CONNECTION_LOST, cause})
        }
    }

    private serialize<T>(operation: () => Promise<T>): Promise<T> {
        const result = this.inFlight.then(operation)
        // the next call waits for this one, pass or fail
        this.inFlight = result.catch(() => {})
        return result
    }
}
