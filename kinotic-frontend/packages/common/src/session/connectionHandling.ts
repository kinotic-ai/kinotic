import { ConnectedInfo, Kinotic, type SessionEnd, SessionEndType } from '@kinotic-ai/core'
import type { ToastServiceMethods } from 'primevue/toastservice'
import type { Router } from 'vue-router'
import { createDebug } from '../util/debug'
import { showErrorToast } from '../util/helpers'
import { CONNECTION_STATE } from './connectionState'
import type { ISessionState } from './SessionState'

const debug = createDebug('connection')

/** Walks the cause chain to the innermost Error, which carries the server's actual message. */
function rootCause(error: Error): Error {
    let ret = error
    while (ret.cause instanceof Error) {
        ret = ret.cause
    }
    return ret
}

/**
 * Installs the app's handling of the realtime connection every request rides on. A connection the client
 * is retrying covers the app until it is back; one the client will not retry ends the session: the
 * handler clears the authenticated state, tells the user they were signed out (or, when the session is
 * still live, why the connection was lost), and routes to {@code /login?referer=<fullPath>} for the user
 * to sign in again.
 */
export function installConnectionHandler(router: Router,
                                         sessionState: ISessionState,
                                         toast: ToastServiceMethods): void {

    Kinotic.session.ended.subscribe(({ type, cause }: SessionEnd) => {
        debug('The session ended: %O', cause)
        if (type === SessionEndType.SIGNED_OUT) {
            toast.add({
                severity: 'info',
                summary: 'Signed out',
                detail: 'Your session has ended. Sign in again to continue.',
                life: 5000
            })
        } else {
            // The outer error is a generic wrapper ('STOMP connection error'); the server's reason — an
            // ERROR frame's message header, or 'Authentication required' — is the root cause.
            showErrorToast(toast, 'Connection lost', rootCause(cause))
        }
    })

    Kinotic.eventBus.connectionEnded.subscribe((reason: Error | null) => {
        if (Kinotic.eventBus.isConnectionActive()) {
            // The client is reconnecting on its own, and the session cookie outlives the connection. Only a drop of
            // the authenticated connection counts: a disconnect() from login() or logout() of a connection that
            // already dropped reports no end that would mark the server reachable again.
            if (sessionState.isAuthenticated()) {
                CONNECTION_STATE.reachable = false
            }
        } else {
            // The client stopped retrying on the server's answer or on its own request, so the app is not
            // waiting on the server any more: the toast and the login page are the message rather than the overlay.
            CONNECTION_STATE.reachable = true
            // A failure ended the signed-in page's connection, so the page leaves at once; Kinotic.session
            // reports which end it was, for the toast, once the server has said. An end without a reason is
            // a disconnect() this client made, in login() or logout().
            if (reason !== null && sessionState.isAuthenticated()) {
                const current = router.currentRoute.value
                const { authenticationRequired } = current.meta
                if (authenticationRequired === undefined || authenticationRequired) {
                    void router.push({ path: '/login', query: { referer: current.fullPath } })
                }
            }
            // Cleared so the auth guard stops admitting protected routes on the dead connection.
            sessionState.connectedInfo = null
        }
    })

    // the client retries a failed attempt, during login() as well as while reconnecting, so the app waits on the server
    Kinotic.eventBus.connectionAttemptFailed.subscribe(() => {
        CONNECTION_STATE.reachable = false
    })

    Kinotic.eventBus.connectionEstablished.subscribe((connectedInfo: ConnectedInfo) => {
        CONNECTION_STATE.reachable = true
        // each connection is issued a session view of its own, and the one login() stored ended with its
        // connection, so everything reading the participant follows the live one
        sessionState.connectedInfo = connectedInfo
        const current = router.currentRoute.value
        const referer = current.query.referer
        // The guard parks a navigation it could not answer for on /login, which is where an unreachable
        // server leaves the user. The session it was waiting for is here, so it goes on to what was asked
        // for; the login page's own redirect names the same route, and the second navigation is dropped.
        if (current.meta.authenticationRequired === false && typeof referer === 'string') {
            void router.push(referer)
        }
    })
}
