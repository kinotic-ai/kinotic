import { buildServerUrl, type ConnectedInfo, Kinotic, type ServerInfo } from '@kinotic-ai/core'
import type { ApplicationLoginOptions } from '@/api/ApplicationLoginOptions'
import { serverFromBuild } from '@/internal/api/BuildVariables'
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
     * @param options the server, the tenant to sign in to and what keeps the session alive; each has a
     *                default, so a UI the deployment builds passes none
     */
    constructor(private readonly options: ApplicationLoginOptions = {}) {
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
     * @throws Error with the server's message; when it gives none, "Invalid credentials" for a refused
     *         login and "Could not sign in" for any other failure
     */
    public async login(email: string, password: string): Promise<ConnectedInfo> {
        const response = await this.post('/api/auth/app/login', { email, password, tenantId: this.options.tenantId })
        if (!response.ok) {
            throw new Error(await errorMessage(response, response.status === 401 ? 'Invalid credentials' : 'Could not sign in'))
        }
        return this.resume()
    }

    /**
     * Starts a sign-in through an OIDC method; the browser leaves the page for the provider, and returns
     * to {@code /} of the site signed in, or to its {@code /login?error=<code>}.
     * @param method the method the person chose
     * @param companyName the company a person signing up founds a tenant for, where the application's tenants
     *                    are its customers'; a sign-in that finds the person's user ignores it
     */
    public async continueWith(method: LoginMethod, companyName?: string): Promise<void> {
        const query = new URLSearchParams()
        if (this.options.tenantId) {
            query.set('tenantId', this.options.tenantId)
        }
        if (companyName) {
            query.set('companyName', companyName)
        }
        const response = await this.post('/api/auth/app/login/oidc/start/' + encodeURIComponent(method.configurationId)
                                         + (query.size > 0 ? '?' + query.toString() : ''))
        if (!response.ok) {
            throw new Error(await errorMessage(response, 'Could not start sign-in'))
        }
        const { redirect } = await response.json() as { redirect: string }
        window.location.assign(redirect)
    }

    /**
     * Opens the connection on the session cookie, for a returning tab and for a page the provider
     * returned to; rejects when the page is not signed in or the connection cannot be opened in three
     * attempts. The connection is reconnected when it drops, and ends for good after three failed
     * attempts to, which {@code Kinotic.session.ended} reports.
     * @return the {@link ConnectedInfo} of the connection
     */
    public async resume(): Promise<ConnectedInfo> {
        return Kinotic.session.resume({
            server: this.server(),
            sessionKeepAlive: this.options.sessionKeepAlive,
            // bounded so a gateway that cannot be reached fails the sign-in instead of leaving the
            // login button waiting for as long as the page is open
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
     * then opens the connection.
     * @param token the {@code token} parameter of the link, on the UI's {@code /signup/verify} page
     * @param password the password the person chose
     * @param displayName the person's name, at most 200 characters
     * @param companyName the company the person signs up for, which founds a tenant of its own; required where
     *                    the application's tenants are its customers'
     * @return the {@link ConnectedInfo} of the connection, or null when the user was created but the
     *         connection could not be opened: the link is spent, so the page sends the person to its
     *         login page to sign in with the new password
     * @throws Error with the server's message when the sign-up was not completed
     */
    public async completeSignUp(token: string, password: string, displayName?: string, companyName?: string): Promise<ConnectedInfo | null> {
        const response = await this.post('/api/auth/app/signup/complete', { token, password, displayName, companyName })
        if (!response.ok) {
            throw new Error(await errorMessage(response, 'Could not finish sign-up'))
        }
        let ret: ConnectedInfo | null = null
        try {
            ret = await this.resume()
        } catch {
            // the sign-up itself succeeded, which a rejection would hide from the page
        }
        return ret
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
        return buildServerUrl(this.server(), 'http') + path
    }

    private server(): ServerInfo {
        // read at each call, so a UI whose pages are rendered while it builds needs no address then
        return this.options.server ?? serverFromBuild()
    }

    private tenantQuery(): string {
        return this.options.tenantId ? '?tenantId=' + encodeURIComponent(this.options.tenantId) : ''
    }
}

async function errorMessage(response: Response, fallback: string): Promise<string> {
    let ret = fallback
    try {
        const body = await response.json() as { error?: string }
        ret = body.error || fallback
    } catch {
        // an answer that is not JSON carries no message
    }
    return ret
}
