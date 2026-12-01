import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'bun:test'
import type { Server } from 'bun'
import { ApplicationLogin, LoginMethodType, serverFromEnv, SignUpStartedType } from '../src'

/** What the page sent the API host: the method, the path with its query, and the JSON body. */
interface Sent {
    method: string
    path: string
    body: unknown
}

/**
 * An API host stand-in on a real port. It records each request and answers it with the status and JSON
 * body set for its path, {@code 404} for any other path.
 */
let host: Server
let sent: Sent[]
let answers: Record<string, { status: number, body?: unknown }>

beforeAll(() => {
    host = Bun.serve({
        port: 0,
        hostname: '127.0.0.1',
        async fetch(request) {
            const url = new URL(request.url)
            const text = await request.text()
            sent.push({ method: request.method, path: url.pathname + url.search, body: text ? JSON.parse(text) : undefined })
            const answer = answers[url.pathname] ?? { status: 404 }
            return answer.body === undefined ? new Response(null, { status: answer.status })
                                             : Response.json(answer.body, { status: answer.status })
        }
    })
})

afterAll(() => host.stop(true))

beforeEach(() => {
    sent = []
    answers = {}
})

function login(tenantId?: string): ApplicationLogin {
    return new ApplicationLogin({ host: '127.0.0.1', port: host.port, useSSL: false }, tenantId)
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
        const tenantLogin = login('north & south')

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

        await expect(login('north').continueWith(method)).rejects.toThrow('The login does not offer 4f1c')

        expect(sent).toEqual([{ method: 'POST', path: '/api/auth/app/login/oidc/start/4f1c?tenantId=north', body: undefined }])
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

describe('serverFromEnv', () => {

    it('reads the host, the port and TLS from the build variables', () => {
        expect(serverFromEnv({ VITE_KINOTIC_HOST: 'acme--orders.apps-api.kinotic.io', VITE_KINOTIC_PORT: '8443', VITE_KINOTIC_USE_SSL: 'true' }))
            .toEqual({ host: 'acme--orders.apps-api.kinotic.io', port: 8443, useSSL: true })
    })

    it('defaults the port to the scheme\'s', () => {
        expect(serverFromEnv({ VITE_KINOTIC_HOST: 'api.example.com', VITE_KINOTIC_USE_SSL: 'true' })).toEqual({ host: 'api.example.com', port: 443, useSSL: true })
        expect(serverFromEnv({ VITE_KINOTIC_HOST: 'api.example.com' })).toEqual({ host: 'api.example.com', port: 80, useSSL: false })
    })

    it('refuses a port that is not one', () => {
        for (const port of ['abc', '8443oops', '0', '65536', '-1', '80.5']) {
            expect(() => serverFromEnv({ VITE_KINOTIC_HOST: 'api.example.com', VITE_KINOTIC_PORT: port })).toThrow('VITE_KINOTIC_PORT is not a port: ' + port)
        }
    })

    it('refuses a build that was handed no host', () => {
        expect(() => serverFromEnv({})).toThrow('VITE_KINOTIC_HOST is not set')
    })
})
