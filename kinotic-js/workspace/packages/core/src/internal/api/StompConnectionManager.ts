import {buildBrokerUrl, type ConnectOptions, type IWebSocket, type ServerInfo, SessionKeepAliveMode} from '@/api/ConnectOptions'
import type {CredentialsResolver} from '@/api/security/CredentialsResolver'
import {EventConstants} from '@/api/event/IEventBus'
import {ConnectedInfo} from '@/api/security/ConnectedInfo'
import {type IFrame, RxStomp, RxStompConfig, StompHeaders, RxStompState} from '@stomp/rx-stomp'
import {ReconnectionTimeMode} from '@stomp/stompjs'
import debug from 'debug'
import {Observable, Subject} from 'rxjs'
import {skip} from 'rxjs/operators'
import {v4 as uuidv4} from 'uuid'
import {holdsLogin} from './SessionRoutes'
import {StompActivation} from './StompActivation'

type HeaderWebSocketConstructor = new (url: string, options: {headers: Record<string, string>}) => IWebSocket

/**
 * The WebSocket a connection that authenticates with upgrade headers is opened with: the ws one in Node, and the
 * runtime's own everywhere else, such as Bun, whose WebSocket takes the headers too.
 */
async function headerWebSocket(): Promise<HeaderWebSocketConstructor> {
    let ret: unknown
    if (typeof process !== 'undefined' && process.versions?.node && !process.versions.bun) {
        // Node's own WebSocket hides the gateway's answer to the upgrade; loaded here, ws stays out of a browser's
        // initial bundle, where its browser entry is a stub
        ret = (await import('ws')).WebSocket
    } else {
        ret = WebSocket
    }
    return ret as HeaderWebSocketConstructor
}

/**
 * Owns the process's single RxStomp client and manages its connection lifecycle.
 * The client is created once and reused across activate/deactivate cycles, so
 * subscriptions made through it (service registrations, observed CRIs) survive a
 * disconnect and are re-subscribed by RxStomp on the next activation. Each activate()
 * owns its own listeners and pending state, so a deactivate() only ever ends the
 * activation it was called for, and an activate() waits for an in-flight deactivate().
 */
export class StompConnectionManager {

    public lastWebsocketError: Event | null = null
    /**
     * This will return true if a {@link ConnectOptions#maxConnectionAttempts} threshold was set and was reached
     */
    public maxConnectionAttemptsReached: boolean = false

    /**
     * Invoked once each time a connection ends: a drop before any reconnect, a failure that ends it for
     * good, or deactivate(). The reason is the failure that ended it, or null when nothing failed. The
     * server releases everything it held for the connection at the same moment, so nothing in flight can
     * complete any more. Whether the connection is being retried afterwards is {@link active}.
     */
    public connectionEndedHandler: ((reason: Error | null) => void) | null = null
    /**
     * The process-lifetime RxStomp client. Never replaced: watch() subscriptions made on it
     * queue until connected and re-subscribe on every (re)connection, which is what keeps
     * published services and observed CRIs alive across disconnect/connect cycles.
     */
    public readonly rxStomp: RxStomp = new RxStomp()
    // the connection being maintained; null while inactive
    private activation: StompActivation | null = null
    // a deactivate() still closing its socket; the next activate() waits for it
    private teardown: Promise<void> | null = null
    private readonly INITIAL_RECONNECT_DELAY: number = 2000
    private readonly JITTER_MAX: number = 5000
    private readonly MAX_RECONNECT_DELAY: number = 120000 // 2 mins
    private readonly CONNECTION_TIMEOUT: number = 10000
    private connectionAttempts: number = 0
    private debugLogger = debug('kinotic:stomp')
    private readonly connectionEstablishedSubject: Subject<ConnectedInfo> = new Subject<ConnectedInfo>()
    private readonly connectionAttemptFailedSubject: Subject<void> = new Subject<void>()
    private initialConnectionSuccessful: boolean = false
    private rxStompHasConnected: boolean = false

    private _replyToCri: string | null = null

    /**
     * The reply destination CRI of the current connection, or null while there is none. It is minted on
     * every CONNECTED frame from the server-generated replyToId and a discriminator of this connection's
     * own, so the consumer the server still holds for a previous socket never receives this one's replies.
     */
    public get replyToCri(): string | null {
        return this._replyToCri
    }

    /**
     * @return true if this {@link StompConnectionManager} is actively trying to maintain a connection to the Stomp server, false if not.
     */
    public get active(): boolean {
        return this.activation !== null
    }

    /**
     * return true if this {@link StompConnectionManager} is active and has a connection to the stomp server
     */
    public get connected(): boolean {
        return this.activation !== null && this.rxStomp.connected()
    }

    /**
     * Emits each time a connection is established, on the first connect and on every reconnect after it,
     * with the {@link ConnectedInfo} the server issued for it. The reply destination is minted before the
     * emission, so a subscriber may send on the connection from its handler.
     */
    public get connectionEstablished(): Observable<ConnectedInfo> {
        return this.connectionEstablishedSubject.asObservable()
    }

    /**
     * Emits each time an attempt to connect fails before the server accepts the connection and the client
     * will try again: the server could not be reached, it closed the socket before answering CONNECT, or it
     * had not answered within the connection timeout. An
     * attempt that ends the connection for good is reported to {@link connectionEndedHandler} instead.
     */
    public get connectionAttemptFailed(): Observable<void> {
        return this.connectionAttemptFailedSubject.asObservable()
    }

    public async activate(options: ConnectOptions): Promise<ConnectedInfo> {
        // Validate state and short circuit
        if (!options?.server?.host) {
            throw new Error('No host provided')
        }
        if (this.activation) {
            throw new Error('Stomp connection already active')
        }
        // a deactivate() still closing its socket finishes before a new socket is opened
        await this.teardown
        if (this.activation) {
            throw new Error('Stomp connection already active')
        }

        const server: ServerInfo = options.server as ServerInfo
        const credentialsResolver: CredentialsResolver | undefined = options.credentials

        // Claimed before credential resolution, so a deactivate() from here on ends this activation
        const activation = new StompActivation()
        this.activation = activation

        // The connection's auth mode is fixed for its life: a user factory owns the socket
        // outright; otherwise the initial resolution decides between upgrade-header auth and
        // the browser session cookie. Per-attempt resolution below refreshes the headers.
        let headerAuth = false
        try {
            if (!options.webSocketFactory) {
                if (!credentialsResolver) {
                    throw new Error('No credentials supplied and no default resolution applied')
                }
                const resolved = await credentialsResolver.resolve(server)
                if (resolved === null) {
                    throw new Error('No Kinotic credentials found; consulted: ' + credentialsResolver.name)
                }
                headerAuth = resolved.authHeaders != null
            }
            if (activation.ended) {
                throw new Error('Deactivated before the connection was established')
            }
        } catch (e) {
            if (this.activation === activation) {
                this.activation = null
            }
            throw e
        }

        return new Promise((resolve, reject): void => {

            // we reset most state here so, it will persist on a connection failure
            this.connectionAttempts = 0
            this.initialConnectionSuccessful = false
            this.lastWebsocketError = null
            this.maxConnectionAttemptsReached = false

            const url = buildBrokerUrl(server)

            // Sockets may be produced asynchronously (a user factory, or credential resolution
            // refreshing a short-lived secret), but @stomp/stompjs only accepts a synchronous
            // factory. So the socket is produced in beforeConnect — which stompjs awaits
            // immediately before creating the socket — and handed back synchronously here. The
            // activation holds it until stompjs takes it, so one it never takes is closed with the
            // activation instead of being orphaned.
            const usesPreparedSocket = options.webSocketFactory != null || headerAuth
            const takePreparedSocket = (): IWebSocket => {
                const socket = activation.preparedSocket as IWebSocket
                activation.preparedSocket = null
                return socket
            }

            const stompConfig: RxStompConfig = {
                brokerURL: url,
                connectHeaders: {
                    [EventConstants.SESSION_KEEP_ALIVE_HEADER]: options.sessionKeepAlive ?? SessionKeepAliveMode.ACTIVITY
                },
                // Both match the gateway's 30 s heartbeat, so a gateway that vanishes without closing the
                // socket is closed here once it has been silent for two intervals, the same bound the gateway
                // applies to a client
                heartbeatIncoming: 30000,
                heartbeatOutgoing: 30000,
                // stompjs waits forever on an attempt by default; this closes one whose socket or CONNECTED frame
                // has not arrived in time, and the close is a failed attempt that is retried like any other
                connectionTimeout: this.CONNECTION_TIMEOUT,
                reconnectDelay: this.INITIAL_RECONNECT_DELAY,
                maxReconnectDelay: this.MAX_RECONNECT_DELAY,
                reconnectTimeMode: ReconnectionTimeMode.EXPONENTIAL,
                webSocketFactory: usesPreparedSocket ? takePreparedSocket : undefined,
                beforeConnect: (): Promise<void> => {
                    const attempt = this.prepareAttempt(activation, options, server, headerAuth)
                    // stompjs resumes its _connect in the microtasks after the attempt settles and opens a socket
                    // for whichever activation is active then; the teardown of this one waits one macrotask past
                    // that so the next activation cannot be active yet
                    const settled = (): Promise<void> => new Promise(resolve => setTimeout(resolve, 0))
                    activation.attempt = attempt.then(settled, settled)
                    return attempt
                }
            }

            if(this.debugLogger.enabled){
                stompConfig.debug = (msg: string): void => {
                    this.debugLogger(msg)
                }
            }

            this.rxStomp.configure(stompConfig)

            // Handles Websocket Errors
            activation.own(this.rxStomp.webSocketErrors$.subscribe(value => {
                this.lastWebsocketError = value
            }))

            // Server-issued ERROR frames close the connection and indicate an unrecoverable
            // condition (auth failure, protocol error), so one ends the connection here.
            activation.own(this.rxStomp.stompErrors$.subscribe((frame: IFrame) => {
                const stompError = new Error(frame.headers['message'] as string, { cause: frame })
                this.failConnection(activation, new Error('STOMP connection error', { cause: stompError }))
            }))

            // The first connection of this activation: from here the connect can only resolve. Each connection
            // gets the full attempt budget again for its reconnects.
            activation.own(this.rxStomp.connected$.subscribe(() =>{
                activation.established()
                this.initialConnectionSuccessful = true
                this.connectionAttempts = 0
            }))

            // A failure or a deactivate() before the socket opened rejects the connect with its reason
            activation.pending(reject)

            // Triggered on every CONNECTED frame, including reconnects; each one mints this connection's
            // reply destination. serverHeaders$ is a BehaviorSubject on an rxStomp that outlives a
            // deactivate/activate cycle, so a later activation is replayed the previous connection's frame
            // on subscribe; skipping it stops activate() resolving with a destination that is gone. Stays on
            // serverHeaders$ rather than connected$: rx-stomp emits the headers before it reports OPEN, so
            // the destination is set before anything can be sent on the new connection.
            activation.own(this.rxStomp.serverHeaders$
                                                 .pipe(skip(this.rxStompHasConnected ? 1 : 0))
                                                 .subscribe((value: StompHeaders) => {
                this.rxStompHasConnected = true

                const connectedInfoJson: string | undefined = value[EventConstants.CONNECTED_INFO_HEADER]
                if (connectedInfoJson == null) {
                    if (!this.initialConnectionSuccessful) {
                        this.failConnection(activation, new Error('Server did not return proper data for successful login'))
                    }
                    return
                }

                const connectedInfo: ConnectedInfo = JSON.parse(connectedInfoJson)
                if (connectedInfo.replyToId == null) {
                    if (!this.initialConnectionSuccessful) {
                        this.failConnection(activation, new Error('Server did not return a replyToId for successful login'))
                    }
                    return
                }

                // A fresh discriminator per connection: the server keeps the previous socket's reply
                // consumer until its heartbeat times out, and two consumers on one address would share
                // the replies
                const newReplyToCri: string = EventConstants.REPLY_DESTINATION_PREFIX
                    + connectedInfo.replyToId + ':' + uuidv4()
                    + '@kinotic.js.EventBus/replyHandler'

                this._replyToCri = newReplyToCri
                if (!this.initialConnectionSuccessful) {
                    resolve(connectedInfo)
                }
                this.connectionEstablishedSubject.next(connectedInfo)
            }))

            // An open socket dropping: the socket and everything the server held behind it are gone. A failed
            // attempt also ends in CLOSED, but from CONNECTING, and loses nothing new. A close that
            // deactivate() itself causes passes through CLOSING and is reported by deactivate().
            let previousState: RxStompState = this.rxStomp.connectionState$.getValue()
            activation.own(this.rxStomp.connectionState$.subscribe((state: RxStompState) => {
                if (state === RxStompState.CLOSED && this.activation === activation) {
                    if (previousState === RxStompState.OPEN) {
                        // the client reconnects from here, so the end carries no reason
                        this.connectionEndedHandler?.(null)
                    } else if (previousState === RxStompState.CONNECTING) {
                        // The attempt that just failed was the last the budget allows — end the connection now
                        // instead of paying the reconnect delay before the next beforeConnect notices. stompjs
                        // reads the deactivation this causes before it schedules a reconnect.
                        if (options.maxConnectionAttempts && this.connectionAttempts >= options.maxConnectionAttempts) {
                            this.maxConnectionAttemptsReached = true
                            this.failConnection(activation, new Error(
                                'Max number of reconnection attempts reached',
                                { cause: this.lastWebsocketError ?? undefined }
                            ))
                        } else {
                            this.connectionAttemptFailedSubject.next()
                        }
                    }
                }
                previousState = state
            }))

            this.rxStomp.activate()
        })
    }

    /**
     * One connection attempt of the activation, run by stompjs before it opens the socket: the session
     * check, the attempt budget, the reconnect jitter, and the socket or headers the attempt needs.
     * A failing outcome ends the activation from here and the attempt still resolves.
     */
    private async prepareAttempt(activation: StompActivation,
                                 options: ConnectOptions,
                                 server: ServerInfo,
                                 headerAuth: boolean): Promise<void> {
        const credentialsResolver: CredentialsResolver | undefined = options.credentials
        const userWebSocketFactory = options.webSocketFactory
        const usesPreparedSocket = userWebSocketFactory != null || headerAuth
        const url = buildBrokerUrl(server)

        // Cookie-auth clients (browser, headerless credentials) can't read a rejected WS
        // upgrade, so the session is checked over a readable REST status first, on the same
        // host as the socket. A gateway holding no login for the cookie is not retriable, so
        // fail fast: this rejects the initial connect and ends the connection on a later
        // reconnect, instead of looping on an unauthenticated socket. Any other answer
        // (incl. a server without the route) proceeds.
        if(!usesPreparedSocket){
            try {
                // bounded like the socket attempt, since stompjs starts its connectionTimeout only after this
                // attempt, and the teardown of a deactivate() waits for the attempt to settle
                const signedIn = await holdsLogin(server, AbortSignal.any([activation.signal, AbortSignal.timeout(this.CONNECTION_TIMEOUT)]))
                if(!signedIn){
                    // Not signed in (or the session expired) — an expected outcome, not a
                    // failure; fail the connect and the app routes to /login from here.
                    this.failConnection(activation, new Error('Authentication required'))
                    return
                }
            } catch (e) {
                // Couldn't reach the check in time (network, CORS, no answer) — treat as transient and let the
                // socket try; the connection attempt that follows reports the real outcome. One the activation's
                // end aborted stops at the ended check below.
                this.debugLogger('Session check of %s failed: %O', server.host, e)
            }
        }

        // counted here; the close of the attempt that reaches maxConnectionAttempts ends the connection
        if(options?.maxConnectionAttempts){
            this.connectionAttempts++
        }
        await this.connectionJitterDelay(activation)
        // a deactivate() during the delay ends the attempt before it produces anything
        if (activation.ended) {
            return
        }

        if(userWebSocketFactory){
            try {
                activation.preparedSocket = await userWebSocketFactory()
            } catch (e) {
                this.failConnection(activation, new Error('WebSocket factory failed', { cause: e }))
            }
        } else if (headerAuth) {
            // resolved on every attempt so short-lived credentials refresh each connect
            try {
                // loaded first, so the credentials go into the socket in the turn they are resolved in
                const HeaderWebSocket = await headerWebSocket()
                // a deactivate() waits for this attempt, so a resolution that may be slow is not started after one
                if (activation.ended) {
                    return
                }
                const resolved = await credentialsResolver!.resolve(server)
                // a deactivate() landed while the credentials were resolved
                if (activation.ended) {
                    return
                }
                if (resolved?.authHeaders == null) {
                    this.failConnection(activation, new Error(
                        'Credentials resolver no longer supplies auth headers: ' + credentialsResolver!.name))
                } else {
                    const socket = new HeaderWebSocket(url, {headers: resolved.authHeaders})
                    // a deactivate() may close the socket before stompjs takes it and sets its own handler; ws reports
                    // that close as an error, which with no handler would end a Node process
                    socket.onerror = (): void => {}
                    this.endOnRejectedUpgrade(activation, socket)
                    activation.preparedSocket = socket
                }
            } catch (e) {
                this.failConnection(activation, new Error('Credential resolution failed', { cause: e }))
            }
        }
        // a deactivate() landed while the socket was being produced; stompjs will not take it
        if (activation.ended && activation.preparedSocket) {
            activation.preparedSocket.close()
            activation.preparedSocket = null
        }
    }

    /**
     * Ends the connection for good when the gateway answers the socket's upgrade with a 4xx, on the initial
     * connect and on a reconnect alike: the answer is the gateway's verdict on the credentials, which no retry
     * changes. Any other answer is a failed attempt, retried as a socket that could not be opened is. The ws
     * WebSocket reports the answer; where the runtime's own one is used and hides it, a rejection is a failed attempt.
     */
    private endOnRejectedUpgrade(activation: StompActivation, socket: IWebSocket): void {
        const emitter = socket as unknown as {
            on?: (event: 'unexpected-response', listener: (request: unknown, response: {statusCode?: number}) => void) => unknown
        }
        if (typeof emitter.on === 'function') {
            emitter.on('unexpected-response', (_request, response) => {
                const status = response.statusCode ?? 0
                if (status >= 400 && status < 500) {
                    this.failConnection(activation, new Error('Connection rejected with status ' + status))
                }
                // with a listener, ws leaves the answered handshake to it: closing aborts the handshake, which stompjs
                // reads as the attempt's close
                socket.close()
            })
        }
    }

    /**
     * Ends the current activation and reports the connection's end to {@link connectionEndedHandler}. A
     * second call while the socket is still closing returns the same teardown; a call while inactive
     * resolves at once.
     * @param force close the socket without a DISCONNECT frame
     * @param reason the failure that ended the connection, or null when this is an orderly end
     */
    public deactivate(force?: boolean, reason: Error | null = null): Promise<void> {
        const activation = this.activation
        let ret: Promise<void>
        if (activation) {
            this.activation = null
            activation.end()
            const wasOpen = this.rxStomp.connected()
            this._replyToCri = null
            // a connect still waiting for its socket is settled now, not after the close round trip, and
            // with the failure that ended the connection rather than the generic reason
            activation.failIfPending(reason ?? new Error('Deactivated before the connection was established'))
            // a socket produced for stompjs that it never took
            activation.preparedSocket?.close()
            activation.preparedSocket = null
            // stompjs resolves at once while an attempt is still in beforeConnect, so the attempt is waited for too
            const teardown: Promise<void> = this.rxStomp.deactivate({force: force})
                                                .then(() => activation.attempt ?? undefined)
                                                .finally(() => {
                // watch() subscriptions survive deactivation and re-subscribe on the next activation; the
                // listeners this activation owns end with it
                activation.unsubscribeAll()
                this.teardown = null
            })
            this.teardown = teardown
            // Reported after the teardown is stored, so a connect() issued from the handler waits for it in
            // activate(), and before the close completes, so a socket that never finishes closing cannot
            // withhold the news. A failure ends the connection even when no socket was open, and there the
            // reason is the whole of the news.
            if (wasOpen || reason !== null) {
                this.connectionEndedHandler?.(reason)
            }
            ret = teardown
        } else {
            ret = this.teardown ?? Promise.resolve()
        }
        return ret
    }

    /**
     * Make sure clients don't all try to reconnect at the same time.
     */
    private async connectionJitterDelay(activation: StompActivation): Promise<void> {
        if(this.initialConnectionSuccessful) {
            const randomJitter = Math.random() * this.JITTER_MAX;
            this.debugLogger(`Adding ${randomJitter}ms of jitter delay`)
            await activation.delay(randomJitter)
        }
    }

    /**
     * Ends the activation the failure belongs to, which reports the connection's end with the failure as
     * its reason. The connection is already in its terminal state when the report goes out — no further
     * reconnection attempts — so a subscriber reacts without racing the cleanup. The socket finishes closing
     * afterwards, and the next {@link activate} or {@link deactivate} waits for it.
     */
    private failConnection(activation: StompActivation, err: Error): void {
        // deactivate() has ended and reported this activation; a failure of its attempt is nobody's news
        if (!activation.ended) {
            this.debugLogger('Connection failed, ending it: %O', err)
            // The teardown is held in this.teardown for whoever connects or disconnects next. A failing attempt
            // must not wait for it: the teardown waits for the attempt to settle.
            this.deactivate(undefined, err).catch(e => this.debugLogger('Closing the failed connection failed: %O', e))
        }
    }

}
