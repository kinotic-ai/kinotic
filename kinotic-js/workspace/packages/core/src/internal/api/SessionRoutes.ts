import {buildServerUrl, type ServerInfo} from '@/api/ConnectOptions'

// The gateway's session routes, the same on every server
const SESSION_CHECK_PATH = '/api/auth/me'
const LOGOUT_PATH = '/api/auth/logout'

/**
 * Asks the gateway whether the page's session cookie holds a login.
 * @param server the gateway to ask
 * @param signal aborts the request
 * @return false when the gateway answers that it holds none, true for any other answer
 */
export async function holdsLogin(server: ServerInfo, signal: AbortSignal): Promise<boolean> {
    const response = await fetch(buildServerUrl(server, 'http') + SESSION_CHECK_PATH, {credentials: 'include', signal})
    return response.status !== 401
}

/**
 * Ends the login the page's session cookie holds at the gateway.
 * @param server the gateway holding the login
 * @param signal aborts the request
 */
export async function endLogin(server: ServerInfo, signal: AbortSignal): Promise<void> {
    await fetch(buildServerUrl(server, 'http') + LOGOUT_PATH, {method: 'POST', credentials: 'include', signal})
}
