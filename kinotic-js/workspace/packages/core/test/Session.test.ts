import { describe, expect, inject, it } from 'vitest'
import { type ConnectOptions, KinoticSingleton, type SessionEnd, SessionEndType } from '../src'
import { type SessionGateway, sessionGateway } from './SessionGateway'

const sleep = (ms: number) => new Promise(resolve => setTimeout(resolve, ms))

async function waitFor(condition: () => boolean): Promise<void> {
    const deadline = Date.now() + 15_000
    while (!condition() && Date.now() < deadline) {
        await sleep(50)
    }
}

/**
 * Runs a test against a gateway and a client of its own, handing it every end the client's session
 * reports, and closes both whatever the test's outcome.
 */
async function withSession(test: (gateway: SessionGateway, kinotic: KinoticSingleton, reported: SessionEnd[]) => Promise<void>): Promise<void> {
    const gateway = await sessionGateway()
    const kinotic = new KinoticSingleton()
    const reported: SessionEnd[] = []
    kinotic.session.ended.subscribe(end => reported.push(end))
    try {
        await test(gateway, kinotic, reported)
    } finally {
        await kinotic.disconnect().catch(() => {})
        gateway.close()
    }
}

describe('session', () => {

    it('resumes on the session cookie, and logout ends the login before it closes the connection', () => withSession(async (gateway, kinotic, reported) => {
        const connected = await kinotic.session.resume(gateway.options)
        expect(connected.replyToId).toBe('reply-1')
        expect(kinotic.session.connectedInfo).toBe(connected)
        expect(kinotic.eventBus.isConnected()).toBe(true)

        await kinotic.session.logout()
        expect(gateway.exchanges).toEqual(['GET /api/auth/me', 'CONNECT', 'POST /api/auth/logout'])
        expect(kinotic.session.connectedInfo).toBeNull()
        expect(kinotic.eventBus.isConnectionActive()).toBe(false)
        // the gateway would answer that the page is signed out, were the session to ask
        await sleep(200)
        expect(reported).toEqual([])
    }))

    it('rejects resume() when the gateway holds no login for the cookie', () => withSession(async (gateway, kinotic, reported) => {
        gateway.restart()

        await expect(kinotic.session.resume(gateway.options)).rejects.toThrow('Authentication required')
        expect(kinotic.session.connectedInfo).toBeNull()
        expect(gateway.exchanges).toEqual(['GET /api/auth/me'])
        await sleep(200)
        expect(reported).toEqual([])
    }))

    it('reports SIGNED_OUT once when the gateway ends the login', () => withSession(async (gateway, kinotic, reported) => {
        await kinotic.session.resume(gateway.options)

        gateway.endLogin()
        await waitFor(() => reported.length > 0)
        await sleep(200)
        expect(reported.map(end => end.type)).toEqual([SessionEndType.SIGNED_OUT])
        expect((reported[0]!.cause.cause as Error).message).toBe('The session has ended')
        expect(kinotic.session.connectedInfo).toBeNull()
    }))

    it('reports SIGNED_OUT when a reconnect finds the login gone, and resumes once signed in again', () => withSession(async (gateway, kinotic, reported) => {
        await kinotic.session.resume(gateway.options)

        gateway.restart()
        // the drop alone is an end the client reconnects from
        expect(reported).toEqual([])
        await waitFor(() => reported.length > 0)
        expect(reported.map(end => end.type)).toEqual([SessionEndType.SIGNED_OUT])
        expect(reported[0]!.cause.message).toBe('Authentication required')

        gateway.signIn()
        const connected = await kinotic.session.resume(gateway.options)
        expect(kinotic.session.connectedInfo).toBe(connected)
    }), 30_000)

    it('reports CONNECTION_LOST when the connection ends for good while the login lives', () => withSession(async (gateway, kinotic, reported) => {
        await kinotic.session.resume(gateway.options)

        gateway.refuseConnections()
        await waitFor(() => reported.length > 0)
        expect(reported.map(end => end.type)).toEqual([SessionEndType.CONNECTION_LOST])
        expect((reported[0]!.cause.cause as Error).message).toBe('The node is shutting down')
        expect(kinotic.session.connectedInfo).toBeNull()
    }))

    it('reports CONNECTION_LOST when the gateway gives no answer about the login', () => withSession(async (gateway, kinotic, reported) => {
        await kinotic.session.resume(gateway.options)

        gateway.refuseConnections()
        gateway.close()
        await waitFor(() => reported.length > 0)
        expect(reported.map(end => end.type)).toEqual([SessionEndType.CONNECTION_LOST])
    }))

    it('reports nothing of an end the client answered with a logout() while the gateway was asked about it', () => withSession(async (gateway, kinotic, reported) => {
        await kinotic.session.resume(gateway.options)
        const answerSessionChecks = gateway.holdSessionChecks()

        gateway.endLogin()
        // the second session check is the session asking which end this was
        await waitFor(() => gateway.exchanges.filter(exchange => exchange === 'GET /api/auth/me').length === 2)
        await kinotic.session.logout()
        answerSessionChecks()

        await sleep(300)
        expect(reported).toEqual([])
    }))

    it('follows the connection a reconnect establishes', () => withSession(async (gateway, kinotic) => {
        const first = await kinotic.session.resume(gateway.options)

        // drops the socket and keeps the session, so the client reconnects on its own
        gateway.restart()
        gateway.signIn()
        await waitFor(() => kinotic.session.connectedInfo !== first)
        expect(kinotic.session.connectedInfo?.replyToId).toBe('reply-2')
    }), 30_000)

    it('holds no connection once the client closed it itself, and reports nothing of it', () => withSession(async (gateway, kinotic, reported) => {
        await kinotic.session.resume(gateway.options)

        await kinotic.disconnect()
        expect(kinotic.session.connectedInfo).toBeNull()
        await sleep(200)
        expect(reported).toEqual([])
        expect(gateway.exchanges).toEqual(['GET /api/auth/me', 'CONNECT'])
    }))

    it('holds no connection once the client closed one it was reconnecting, and takes no later connect() for its own', () => withSession(async (gateway, kinotic, reported) => {
        await kinotic.session.resume(gateway.options)

        gateway.restart()
        await waitFor(() => !kinotic.eventBus.isConnected())
        await kinotic.disconnect()
        expect(kinotic.session.connectedInfo).toBeNull()

        gateway.signIn()
        await kinotic.connect(gateway.options)
        expect(kinotic.session.connectedInfo).toBeNull()
        expect(reported).toEqual([])
    }))

    it('ends the login at the gateway of a connection the client opened with connect()', () => withSession(async (gateway, kinotic) => {
        await kinotic.connect(gateway.options)

        await kinotic.session.logout()
        expect(gateway.exchanges).toEqual(['GET /api/auth/me', 'CONNECT', 'POST /api/auth/logout'])
        expect(kinotic.eventBus.isConnectionActive()).toBe(false)
    }))

    it('runs overlapping resume() and logout() calls one at a time', () => withSession(async (gateway, kinotic) => {
        const resumed = kinotic.session.resume(gateway.options)
        const loggedOut = kinotic.session.logout()
        await resumed
        await loggedOut
        // a logout that overtook the resume would have left the connection open and the login ended first
        expect(gateway.exchanges).toEqual(['GET /api/auth/me', 'CONNECT', 'POST /api/auth/logout'])
        expect(kinotic.eventBus.isConnectionActive()).toBe(false)
        expect(kinotic.session.connectedInfo).toBeNull()
    }))
})

describe('session routes of the RPC test server', () => {

    // a client outside a browser holds no session cookie, so the gateway holds no login for it
    function cookieOptions(): ConnectOptions {
        return {
            server: { host: inject('KINOTIC_HOST'), port: inject('KINOTIC_PORT'), useSSL: false },
            credentials: { name: 'session cookie', resolve: async () => ({}) },
            maxConnectionAttempts: 1
        }
    }

    it('rejects resume() for a client that holds no login', async () => {
        const kinotic = new KinoticSingleton()
        await expect(kinotic.session.resume(cookieOptions())).rejects.toThrow('Authentication required')
        expect(kinotic.session.connectedInfo).toBeNull()
    })

    it('answers the sign-out of a client that holds no login', async () => {
        const { host, port } = cookieOptions().server!
        const response = await fetch(`http://${host}:${port}/api/auth/logout`, { method: 'POST' })
        expect(response.status).toBe(204)
    })
})
