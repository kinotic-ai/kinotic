import { buildServerUrl, type ConnectedInfo, Kinotic, type ServerInfo } from '@kinotic-ai/core'
import type { LoginMethod } from '@/api/model/LoginMethod'
import type { SignUpStarted } from '@/api/model/SignUpStarted'
import { SignUpStartedType } from '@/api/model/SignUpStartedType'

/**
 * The login of an application, or of one of its tenants, as a page of one of the application's UIs uses
 * it in a browser: the app server's sign-in and sign-up routes at the application's API host. A sign-in
 * establishes the session cookie for that host, and the connection is opened on it through
 * {@code Kinotic.session}, which also signs the page out ({@code Kinotic.session.logout()}) and reports a
 * session that ended ({@code Kinotic.session.ended}).
 */
export class ApplicationLogin {

    /**
     * @param server the application's API host, see {@link serverFromEnv}
     * @param tenantId the tenant to sign in to from a page that is not one of the tenant's sites; a page
     *                 served at a tenant's site signs in to that tenant without it
     */
    constructor(private readonly server: ServerInfo,
                private readonly tenantId?: string) {
    }

    /**
     * The sign-in methods the login offers, in the order to show them: the password form for
     * {@link LoginMethodType.PASSWORD}, a "Continue with name" button for each {@link LoginMethodType.OIDC}.
     */
    public async loginMethods(): Promise<LoginMethod[]> {
        const response = await fetch(this.url('/api/auth/app/login/methods' + this.tenantQuery()), { credentials: 'include' })
        if (!response.ok) {
            throw new Error(await errorMessage(response, 'Could not load sign-in methods'))
        }
        return await response.json() as LoginMethod[]
    }

    /**
     * Signs in with a user's email and password, then opens the connection.
     * @return the {@link ConnectedInfo} of the connection
     * @throws Error with the server's message, or "Invalid credentials" when it gives none
     */
    public async login(email: string, password: string): Promise<ConnectedInfo> {
        const response = await this.post('/api/auth/app/login', { email, password, tenantId: this.tenantId })
        if (!response.ok) {
            throw new Error(await errorMessage(response, 'Invalid credentials'))
        }
        return this.resume()
    }

    /**
     * Starts a sign-in through an OIDC method; the browser leaves the page for the provider, and returns
     * to {@code /} of the site signed in, or to its {@code /login?error=<code>}.
     */
    public async continueWith(method: LoginMethod): Promise<void> {
        const response = await this.post('/api/auth/app/login/oidc/start/' + encodeURIComponent(method.configurationId)
                                         + this.tenantQuery())
        if (!response.ok) {
            throw new Error(await errorMessage(response, 'Could not start sign-in'))
        }
        const { redirect } = await response.json() as { redirect: string }
        window.location.assign(redirect)
    }

    /**
     * Opens the connection on the session cookie, for a returning tab and for a page the provider
     * returned to; rejects when the page is not signed in or the connection cannot be opened.
     * @return the {@link ConnectedInfo} of the connection
     */
    public resume(): Promise<ConnectedInfo> {
        return Kinotic.session.resume({
            server: this.server,
            // bounded so a session the gateway no longer honors fails instead of retrying the
            // upgrade for as long as the page is open, with no feedback on the login button
            maxConnectionAttempts: 3
        })
    }

    /**
     * Starts a sign-up with an email and a password, offered while the password method's
     * {@link LoginMethod.signUp} is true.
     * @return how the person gets the link that completes the sign-up
     * @throws Error when the server reports that the email already has a user, who signs in instead
     */
    public async startSignUp(email: string): Promise<SignUpStarted> {
        const response = await this.post('/api/auth/app/signup', { email })
        if (response.status === 409) {
            throw new Error('An account already exists for this email. Sign in instead.')
        }
        if (!response.ok) {
            throw new Error(await errorMessage(response, 'Could not start sign-up'))
        }
        let ret: SignUpStarted
        if (response.status === 200) {
            const { verificationUrl } = await response.json() as { verificationUrl: string }
            ret = { type: SignUpStartedType.LINK, verificationUrl }
        } else {
            ret = { type: SignUpStartedType.EMAILED }
        }
        return ret
    }

    /**
     * Completes the sign-up the link's token was issued for, which creates the user and signs the page in,
     * then opens the connection. When the connection cannot be opened the browser is sent to
     * {@code /login?created=1}, since the user exists and the link is spent.
     * @param token the {@code token} parameter of the link, on the UI's {@code /signup/verify} page
     * @param password the password the person chose
     * @param displayName the person's name, at most 200 characters
     * @throws Error with the server's message when the sign-up was not completed
     */
    public async completeSignUp(token: string, password: string, displayName?: string): Promise<void> {
        const response = await this.post('/api/auth/app/signup/complete', { token, password, displayName })
        if (!response.ok) {
            throw new Error(await errorMessage(response, 'Could not finish sign-up'))
        }
        try {
            await this.resume()
        } catch {
            window.location.assign('/login?created=1')
        }
    }

    private post(path: string, body?: object): Promise<Response> {
        return fetch(this.url(path), {
            method: 'POST',
            // stores the session cookie the API host sets, and carries the session a sign-in in progress rides
            credentials: 'include',
            headers: body ? { 'Content-Type': 'application/json' } : undefined,
            body: body ? JSON.stringify(body) : undefined
        })
    }

    private url(path: string): string {
        return buildServerUrl(this.server, 'http') + path
    }

    private tenantQuery(): string {
        return this.tenantId ? '?tenantId=' + encodeURIComponent(this.tenantId) : ''
    }
}

async function errorMessage(response: Response, fallback: string): Promise<string> {
    let ret = fallback
    try {
        const body = await response.json() as { error?: string }
        ret = body.error ?? fallback
    } catch {
        // an answer that is not JSON carries no message
    }
    return ret
}
