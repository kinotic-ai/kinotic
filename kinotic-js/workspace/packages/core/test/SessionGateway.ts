import { createServer, type Server } from 'node:http'
import type { AddressInfo } from 'node:net'
import { WebSocketServer } from 'ws'
import { EventConstants, type ConnectOptions } from '../src'

/**
 * A gateway stand-in on a real port for a cookie-auth client: /api/auth/me answers 204 while signed in and 401
 * otherwise, POST /api/auth/logout signs out, and /api/v1 is a STOMP endpoint that answers CONNECT.
 */
export interface SessionGateway {
    /** Connects to the gateway with the session cookie, which carries no upgrade headers. */
    options: ConnectOptions
    /** Every exchange with a client in the order it arrived: an HTTP request as {@code METHOD path}, a STOMP CONNECT as {@code CONNECT}. */
    exchanges: string[]
    signIn(): void
    /** Drops every socket and the session, as a redeploy of the server does. */
    restart(): void
    /** Ends the session and its connections with an ERROR frame, as the gateway does when a session expires. */
    endLogin(): void
    /** Ends the connections with an ERROR frame while the session lives. */
    refuseConnections(): void
    /** Leaves every /api/auth/me request unanswered until the returned function is called. */
    holdSessionChecks(): () => void
    /** Stops the gateway: drops every socket, upgraded ones included, and frees the port. */
    close(): void
}

export async function sessionGateway(): Promise<SessionGateway> {
    let signedIn = true
    // set while session checks are held: the answers waiting to be sent
    let heldChecks: (() => void)[] | null = null
    const exchanges: string[] = []
    const http = createServer((request, response) => {
        exchanges.push(request.method + ' ' + request.url)
        if (request.url === '/api/auth/logout' && request.method === 'POST') {
            signedIn = false
            response.writeHead(204).end()
        } else if (request.url === '/api/auth/me') {
            const answer = (): void => { response.writeHead(signedIn ? 204 : 401).end() }
            if (heldChecks) {
                heldChecks.push(answer)
            } else {
                answer()
            }
        } else {
            response.writeHead(401).end()
        }
    })
    const wss = new WebSocketServer({ server: http, path: '/api/v1' })
    let replyToCounter = 0
    wss.on('connection', socket => {
        const replyToId = 'reply-' + (++replyToCounter)
        socket.on('message', data => {
            for (const raw of data.toString().split('\0')) {
                const [command, ...headerLines] = raw.replace(/^\n+/, '').split('\n\n')[0]!.split('\n')
                if (command === 'CONNECT' || command === 'STOMP') {
                    exchanges.push('CONNECT')
                    const info = JSON.stringify({ replyToId, participant: { id: 'test' } })
                    socket.send('CONNECTED\nversion:1.2\nheart-beat:0,0\n' + EventConstants.CONNECTED_INFO_HEADER + ':' + info + '\n\n\0')
                } else if (command === 'DISCONNECT') {
                    const receipt = headerLines.find(line => line.startsWith('receipt:'))
                    if (receipt) {
                        socket.send('RECEIPT\nreceipt-id:' + receipt.substring('receipt:'.length) + '\n\n\0')
                    }
                }
            }
        })
    })
    await new Promise<void>(resolve => http.listen(0, '127.0.0.1', resolve))
    const port = (http.address() as AddressInfo).port
    const options: ConnectOptions = {
        server: { host: '127.0.0.1', port, useSSL: false },
        credentials: { name: 'session cookie', resolve: async () => ({}) }
    }
    const refuseConnections = (message: string): void => {
        for (const client of wss.clients) {
            client.send('ERROR\nmessage:' + message + '\n\n\0')
            client.close()
        }
    }
    return {
        options,
        exchanges,
        signIn: () => { signedIn = true },
        restart: () => {
            signedIn = false
            for (const client of wss.clients) {
                client.terminate()
            }
        },
        endLogin: () => {
            signedIn = false
            refuseConnections('The session has ended')
        },
        refuseConnections: () => refuseConnections('The node is shutting down'),
        holdSessionChecks: () => {
            const held: (() => void)[] = []
            heldChecks = held
            return () => {
                heldChecks = null
                held.forEach(answer => answer())
            }
        },
        close: () => {
            // closeAllConnections() leaves a socket upgraded to a WebSocket open
            for (const client of wss.clients) {
                client.terminate()
            }
            closeServer(http)
        }
    }
}

export function closeServer(http: Server): void {
    http.closeAllConnections()
    http.close()
}
