import { describe, expect, inject, it } from 'vitest'
import { type ConnectOptions, KinoticSingleton, type SessionEnd, SessionEndType } from '../src'
import { closeServer, sessionGateway } from './SessionGateway'

const sleep = (ms: number) => new Promise(resolve => setTimeout(resolve, ms))

/** Collects every end the session reports. */
function ends(kinotic: KinoticSingleton): SessionEnd[] {
    const ret: SessionEnd[] = []
    kinotic.session.ended.subscribe(end => ret.push(end))
    return ret
}

async function waitForEnd(reported: SessionEnd[]): Promise<void> {
    const deadline = Date.now() + 15_000
    while (reported.length === 0 && Date.now() < deadline) {
        await sleep(50)
    }
}

describe('session', () => {

    it('resumes on the session cookie, and logout ends the login before it closes the connection', async () => {
        const gateway = await sessionGateway()
        try {
            const kinotic = new KinoticSingleton()
            const reported = ends(kinotic)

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
        } finally {
            closeServer(gateway.http)
        }
    })

    it('rejects resume() when the gateway holds no login for the cookie', async () => {
        const gateway = await sessionGateway()
        try {
            gateway.restart()
            const kinotic = new KinoticSingleton()
            const reported = ends(kinotic)

            await expect(kinotic.session.resume(gateway.options)).rejects.toThrow('Authentication required')
            expect(kinotic.session.connectedInfo).toBeNull()
            expect(gateway.exchanges).toEqual(['GET /api/auth/me'])
            await sleep(200)
            expect(reported).toEqual([])
        } finally {
            closeServer(gateway.http)
        }
    })

    it('reports SIGNED_OUT once when the gateway ends the login', async () => {
        const gateway = await sessionGateway()
        try {
            const kinotic = new KinoticSingleton()
            const reported = ends(kinotic)
            await kinotic.session.resume(gateway.options)

            gateway.endLogin()
            await waitForEnd(reported)
            await sleep(200)
            expect(reported.map(end => end.type)).toEqual([SessionEndType.SIGNED_OUT])
            expect((reported[0]!.cause.cause as Error).message).toBe('The session has ended')
            expect(kinotic.session.connectedInfo).toBeNull()
        } finally {
            closeServer(gateway.http)
        }
    })

    it('reports SIGNED_OUT when a reconnect finds the login gone, and resumes once signed in again', async () => {
        const gateway = await sessionGateway()
        try {
            const kinotic = new KinoticSingleton()
            const reported = ends(kinotic)
            await kinotic.session.resume(gateway.options)

            gateway.restart()
            // the drop alone is an end the client reconnects from
            expect(reported).toEqual([])
            await waitForEnd(reported)
            expect(reported.map(end => end.type)).toEqual([SessionEndType.SIGNED_OUT])
            expect(reported[0]!.cause.message).toBe('Authentication required')

            gateway.signIn()
            const connected = await kinotic.session.resume(gateway.options)
            expect(kinotic.session.connectedInfo).toBe(connected)
            await kinotic.session.logout()
        } finally {
            closeServer(gateway.http)
        }
    }, 30_000)

    it('reports CONNECTION_LOST when the connection ends for good while the login lives', async () => {
        const gateway = await sessionGateway()
        try {
            const kinotic = new KinoticSingleton()
            const reported = ends(kinotic)
            await kinotic.session.resume(gateway.options)

            gateway.refuseConnections()
            await waitForEnd(reported)
            expect(reported.map(end => end.type)).toEqual([SessionEndType.CONNECTION_LOST])
            expect((reported[0]!.cause.cause as Error).message).toBe('The node is shutting down')
            expect(kinotic.session.connectedInfo).toBeNull()
        } finally {
            closeServer(gateway.http)
        }
    })

    it('reports CONNECTION_LOST when the gateway gives no answer about the login', async () => {
        const gateway = await sessionGateway()
        const kinotic = new KinoticSingleton()
        const reported = ends(kinotic)
        await kinotic.session.resume(gateway.options)

        gateway.refuseConnections()
        closeServer(gateway.http)
        await waitForEnd(reported)
        expect(reported.map(end => end.type)).toEqual([SessionEndType.CONNECTION_LOST])
    })

    it('follows the connection a reconnect establishes', async () => {
        const gateway = await sessionGateway()
        try {
            const kinotic = new KinoticSingleton()
            const first = await kinotic.session.resume(gateway.options)

            // drops the socket and keeps the session, so the client reconnects on its own
            gateway.restart()
            gateway.signIn()
            const deadline = Date.now() + 15_000
            while (kinotic.session.connectedInfo === first && Date.now() < deadline) {
                await sleep(50)
            }
            expect(kinotic.session.connectedInfo?.replyToId).toBe('reply-2')
            await kinotic.session.logout()
        } finally {
            closeServer(gateway.http)
        }
    }, 30_000)

    it('says nothing of a connection the client closed itself', async () => {
        const gateway = await sessionGateway()
        try {
            const kinotic = new KinoticSingleton()
            const reported = ends(kinotic)
            await kinotic.session.resume(gateway.options)

            await kinotic.disconnect()
            await sleep(200)
            expect(reported).toEqual([])
            expect(gateway.exchanges).toEqual(['GET /api/auth/me', 'CONNECT'])
        } finally {
            closeServer(gateway.http)
        }
    })

    it('runs overlapping resume() and logout() calls one at a time', async () => {
        const gateway = await sessionGateway()
        try {
            const kinotic = new KinoticSingleton()
            const resumed = kinotic.session.resume(gateway.options)
            const loggedOut = kinotic.session.logout()
            await resumed
            await loggedOut
            // a logout that overtook the resume would have left the connection open and the login ended first
            expect(gateway.exchanges).toEqual(['GET /api/auth/me', 'CONNECT', 'POST /api/auth/logout'])
            expect(kinotic.eventBus.isConnectionActive()).toBe(false)
            expect(kinotic.session.connectedInfo).toBeNull()
        } finally {
            closeServer(gateway.http)
        }
    })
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
