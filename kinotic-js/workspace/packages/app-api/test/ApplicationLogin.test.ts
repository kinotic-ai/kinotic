import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it } from 'bun:test'
import type { Server } from 'bun'
import { Kinotic, SessionKeepAliveMode } from '@kinotic-ai/core'
import { ApplicationLogin, type ApplicationLoginOptions, LoginMethodType, SignUpStartedType } from '../src'

/** What the page sent the API host: the method, the path with its query, and the JSON body. */
interface Sent {
    method: string
    path: string
    body: unknown
}

/**
 * An API host stand-in on a real port. It records each request and answers it with the status and JSON
 * body set for its path, {@code 404} for any other path. At {@code /api/v1} it opens the connection: it
 * answers a STOMP CONNECT and records that frame's headers.
 */
let host: Server
let sent: Sent[]
let connects: Record<string, string>[]
let answers: Record<string, { status: number, body?: unknown }>

beforeAll(() => {
    host = Bun.serve({
        port: 0,
        hostname: '127.0.0.1',
        async fetch(request, server) {
            const url = new URL(request.url)
            if (url.pathname === '/api/v1' && server.upgrade(request, { headers: { 'Sec-WebSocket-Protocol': 'v12.stomp' } })) {
                return undefined
            }
            const text = await request.text()
            sent.push({ method: request.method, path: url.pathname + url.search, body: text ? JSON.parse(text) : undefined })
            const answer = answers[url.pathname] ?? { status: 404 }
            return answer.body === undefined ? new Response(null, { status: answer.status })
                                             : Response.json(answer.body, { status: answer.status })
        },
        websocket: {
            message(socket, message) {
                const text = typeof message === 'string' ? message : new TextDecoder().decode(message)
                for (const raw of text.split('\0')) {
                    const [command, ...headerLines] = raw.replace(/^\n+/, '').split('\n\n')[0]!.split('\n')
                    if (command === 'CONNECT' || command === 'STOMP') {
                        connects.push(Object.fromEntries(headerLines.map(line => [line.slice(0, line.indexOf(':')), line.slice(line.indexOf(':') + 1)])))
                        const info = JSON.stringify({ replyToId: 'reply-' + connects.length, participant: { id: 'ada' } })
                        socket.send('CONNECTED\nversion:1.2\nheart-beat:0,0\nconnected-info:' + info + '\n\n\0')
                    } else if (command === 'DISCONNECT') {
                        const receipt = headerLines.find(line => line.startsWith('receipt:'))
                        if (receipt) {
                            socket.send('RECEIPT\nreceipt-id:' + receipt.substring('receipt:'.length) + '\n\n\0')
                        }
                    }
                }
            }
        }
    })
})

afterAll(() => host.stop(true))

beforeEach(() => {
    sent = []
    connects = []
    answers = {}
})

function login(options?: ApplicationLoginOptions): ApplicationLogin {
    return new ApplicationLogin({ server: { host: '127.0.0.1', port: host.port, useSSL: false }, ...options })
}

describe('application login', () => {

    it('lists the methods the login offers, in the order the server gives them', async () => {
        const methods = [
            { configurationId: 'acme:orders', type: 'PASSWORD', name: 'Email and password', provider: null, signUp: true },
            { configurationId: '4f1c', type: 'OIDC', name: 'Google', provider: 'google', signUp: false }
        ]
        answers['/api/auth/app/login/methods'] = { status: 200, body: methods }

        const listed = await login().loginMethods()

        expect(listed).toEqual(methods as never)
        expect(listed[0]!.type).toBe(LoginMethodType.PASSWORD)
        expect(listed[1]!.type).toBe(LoginMethodType.OIDC)
        expect(sent).toEqual([{ method: 'GET', path: '/api/auth/app/login/methods', body: undefined }])
    })

    it('names the tenant on the methods query and in the password body', async () => {
        answers['/api/auth/app/login/methods'] = { status: 200, body: [] }
        answers['/api/auth/app/login'] = { status: 401, body: { error: 'Invalid credentials' } }
        const tenantLogin = login({ tenantId: 'north & south' })

        await tenantLogin.loginMethods()
        await expect(tenantLogin.login('ada@example.com', 'secret')).rejects.toThrow('Invalid credentials')

        expect(sent).toEqual([
            { method: 'GET', path: '/api/auth/app/login/methods?tenantId=north%20%26%20south', body: undefined },
            { method: 'POST', path: '/api/auth/app/login', body: { email: 'ada@example.com', password: 'secret', tenantId: 'north & south' } }
        ])
    })

    it('sends no tenant for the application\'s own login', async () => {
        answers['/api/auth/app/login'] = { status: 403, body: { error: 'The page is not a UI of the application' } }

        await expect(login().login('ada@example.com', 'secret')).rejects.toThrow('The page is not a UI of the application')

        expect(sent).toEqual([{ method: 'POST', path: '/api/auth/app/login', body: { email: 'ada@example.com', password: 'secret' } }])
    })

    it('rejects a refused login that carries no message as invalid credentials', async () => {
        answers['/api/auth/app/login'] = { status: 401 }

        await expect(login().login('ada@example.com', 'wrong')).rejects.toThrow('Invalid credentials')
    })

    it('rejects a refused login whose message is empty as invalid credentials', async () => {
        answers['/api/auth/app/login'] = { status: 401, body: { error: '' } }

        await expect(login().login('ada@example.com', 'wrong')).rejects.toThrow('Invalid credentials')
    })

    it('rejects a failure that is no refusal of the credentials as one', async () => {
        answers['/api/auth/app/login'] = { status: 502 }

        await expect(login().login('ada@example.com', 'secret')).rejects.toThrow('Could not sign in')
    })

    it('rejects a sign-in through a method the login does not offer with the server\'s message', async () => {
        answers['/api/auth/app/login/oidc/start/4f1c'] = { status: 400, body: { error: 'The login does not offer 4f1c' } }
        const method = { configurationId: '4f1c', type: LoginMethodType.OIDC, name: 'Google', provider: 'google', signUp: false }

        await expect(login({ tenantId: 'north' }).continueWith(method)).rejects.toThrow('The login does not offer 4f1c')

        expect(sent).toEqual([{ method: 'POST', path: '/api/auth/app/login/oidc/start/4f1c?tenantId=north', body: undefined }])
    })
})

describe('application login in a browser', () => {

    // core connects on the session cookie only where there is a document, which is how it knows a browser
    beforeAll(() => { Object.assign(globalThis, { document: {} }) })
    afterAll(() => { delete (globalThis as { document?: unknown }).document })
    afterEach(async () => {
        answers['/api/auth/logout'] = { status: 204 }
        await Kinotic.session.logout()
    })

    it('signs in, then opens the connection on the session, kept alive by activity', async () => {
        answers['/api/auth/app/login'] = { status: 204 }
        answers['/api/auth/me'] = { status: 204 }

        const connected = await login().login('ada@example.com', 'secret')

        expect(connected.participant.id).toBe('ada')
        expect(Kinotic.session.connectedInfo).toBe(connected)
        expect(sent.map(request => request.method + ' ' + request.path)).toEqual(['POST /api/auth/app/login', 'GET /api/auth/me'])
        expect(connects).toHaveLength(1)
        expect(connects[0]!['session-keep-alive']).toBe(SessionKeepAliveMode.ACTIVITY)
    })

    it('opens the connection with the keep-alive mode it was given', async () => {
        answers['/api/auth/me'] = { status: 204 }

        await login({ sessionKeepAlive: SessionKeepAliveMode.CONNECTION }).resume()

        expect(connects[0]!['session-keep-alive']).toBe(SessionKeepAliveMode.CONNECTION)
    })

    it('rejects resume() for a page that is not signed in, without opening a connection', async () => {
        answers['/api/auth/me'] = { status: 401 }

        await expect(login().resume()).rejects.toThrow('Authentication required')
        expect(connects).toHaveLength(0)
    })

    it('completes a sign-up and answers the connection it opened', async () => {
        answers['/api/auth/app/signup/complete'] = { status: 204 }
        answers['/api/auth/me'] = { status: 204 }

        const connected = await login().completeSignUp('abc', 'secret', 'Ada')

        expect(connected?.participant.id).toBe('ada')
    })
})

describe('application sign-up', () => {

    it('reports the link as emailed on a 202', async () => {
        answers['/api/auth/app/signup'] = { status: 202 }

        expect(await login().startSignUp('ada@example.com')).toEqual({ type: SignUpStartedType.EMAILED })
        expect(sent).toEqual([{ method: 'POST', path: '/api/auth/app/signup', body: { email: 'ada@example.com' } }])
    })

    it('hands back the link of a server that sends no email on a 200', async () => {
        const verificationUrl = 'https://orders.acme.kinotic.io/signup/verify?token=abc'
        answers['/api/auth/app/signup'] = { status: 200, body: { verificationUrl } }

        expect(await login().startSignUp('ada@example.com')).toEqual({ type: SignUpStartedType.LINK, verificationUrl })
    })

    it('rejects a 409 as an email that already has an account', async () => {
        answers['/api/auth/app/signup'] = { status: 409, body: { error: 'ada@example.com already has a user' } }

        await expect(login().startSignUp('ada@example.com')).rejects.toThrow('An account already exists for this email. Sign in instead.')
    })

    it('rejects a sign-up the login does not offer with the server\'s message', async () => {
        answers['/api/auth/app/signup'] = { status: 403, body: { error: 'The login does not offer sign-up with an email and a password' } }

        await expect(login().startSignUp('ada@example.com')).rejects.toThrow('The login does not offer sign-up with an email and a password')
    })

    it('sends the token, the password and the name, and rejects a spent link with the server\'s message', async () => {
        answers['/api/auth/app/signup/complete'] = { status: 400, body: { error: 'The link is no longer valid' } }

        await expect(login().completeSignUp('abc', 'secret', 'Ada')).rejects.toThrow('The link is no longer valid')

        expect(sent).toEqual([{ method: 'POST', path: '/api/auth/app/signup/complete', body: { token: 'abc', password: 'secret', displayName: 'Ada' } }])
    })

    it('answers null for a sign-up that completed when the connection cannot be opened', async () => {
        // the stand-in serves no connection, so the sign-up succeeds and opening the connection fails
        answers['/api/auth/app/signup/complete'] = { status: 204 }

        expect(await login().completeSignUp('abc', 'secret')).toBeNull()
        expect(sent[0]).toEqual({ method: 'POST', path: '/api/auth/app/signup/complete', body: { token: 'abc', password: 'secret' } })
    })
})

describe('application login of a UI the deployment built', () => {

    const variables = ['VITE_', 'NEXT_PUBLIC_', 'PUBLIC_']
        .flatMap(prefix => ['KINOTIC_HOST', 'KINOTIC_PORT', 'KINOTIC_USE_SSL'].map(name => prefix + name))

    beforeEach(() => variables.forEach(variable => delete process.env[variable]))
    afterAll(() => variables.forEach(variable => delete process.env[variable]))

    for (const prefix of ['VITE_', 'NEXT_PUBLIC_', 'PUBLIC_']) {
        it(`signs in at the host the build was handed as ${prefix}KINOTIC_HOST`, async () => {
            process.env[prefix + 'KINOTIC_HOST'] = '127.0.0.1'
            process.env[prefix + 'KINOTIC_PORT'] = String(host.port)
            process.env[prefix + 'KINOTIC_USE_SSL'] = 'false'
            answers['/api/auth/app/login/methods'] = { status: 200, body: [] }

            expect(await new ApplicationLogin().loginMethods()).toEqual([])
            expect(sent[0]).toMatchObject({ method: 'GET', path: '/api/auth/app/login/methods' })
        })
    }

    it('rejects each call when the port is not one', async () => {
        process.env.VITE_KINOTIC_HOST = 'api.example.com'
        for (const port of ['abc', '8443oops', '0', '65536', '-1', '80.5']) {
            process.env.VITE_KINOTIC_PORT = port
            await expect(new ApplicationLogin().loginMethods()).rejects.toThrow('KINOTIC_PORT is not a port: ' + port)
        }
    })

    it('rejects each call of a build that was handed no host', async () => {
        const login = new ApplicationLogin()

        await expect(login.loginMethods()).rejects.toThrow('The build was not handed the application\'s API host')
        await expect(login.login('ada@example.com', 'secret')).rejects.toThrow('The build was not handed the application\'s API host')
        await expect(login.resume()).rejects.toThrow('The build was not handed the application\'s API host')
        expect(sent).toHaveLength(0)
    })

    it('signs in at a server it is given whatever the build was handed', async () => {
        process.env.VITE_KINOTIC_HOST = 'api.example.com'
        answers['/api/auth/app/login/methods'] = { status: 200, body: [] }

        expect(await login().loginMethods()).toEqual([])
        expect(sent).toHaveLength(1)
    })
})
