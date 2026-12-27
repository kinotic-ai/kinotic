import { execFile } from 'node:child_process'
import { createServer, type Server } from 'node:http'
import type { AddressInfo } from 'node:net'
import path from 'node:path'
import { promisify } from 'node:util'
import { WebSocketServer } from 'ws'
import { describe, expect, it } from 'vitest'
import { EventConstants, type ConnectOptions } from '../src'
import { EventBus } from '../src/api/event/EventBus'

const sleep = (ms: number) => new Promise(resolve => setTimeout(resolve, ms))

const REASONS: Record<number, string> = { 401: 'Unauthorized', 503: 'Service Unavailable' }

/**
 * A gateway stand-in on a real port for a header-auth client: the upgrade is answered with the rejection status
 * while one is set and accepted otherwise, onto a STOMP endpoint that answers CONNECT. Every upgrade request is
 * counted, and restart() drops every socket as a redeploy of the server does.
 */
async function headerAuthGateway(): Promise<{
    http: Server,
    options: ConnectOptions,
    upgrades: () => number,
    reject: (status: number | null) => void,
    restart: () => void
}> {
    let rejection: number | null = null
    let upgrades = 0
    const http = createServer((request, response) => response.writeHead(404).end())
    const wss = new WebSocketServer({ noServer: true })
    http.on('upgrade', (request, socket, head) => {
        upgrades++
        if (rejection !== null) {
            socket.write('HTTP/1.1 ' + rejection + ' ' + REASONS[rejection] + '\r\nConnection: close\r\nContent-Length: 0\r\n\r\n')
            socket.destroy()
        } else {
            wss.handleUpgrade(request, socket, head, accepted => wss.emit('connection', accepted, request))
        }
    })
    let replyToCounter = 0
    wss.on('connection', socket => {
        const replyToId = 'reply-' + (++replyToCounter)
        socket.on('message', data => {
            for (const raw of data.toString().split('\0')) {
                const [command, ...headerLines] = raw.replace(/^\n+/, '').split('\n\n')[0]!.split('\n')
                if (command === 'CONNECT' || command === 'STOMP') {
                    const info = JSON.stringify({ replyToId, participant: { id: 'machine-1' } })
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
        credentials: { name: 'machine', resolve: async () => ({ authHeaders: { clientId: 'machine-1', clientSecret: 'secret' } }) }
    }
    return {
        http,
        options,
        upgrades: () => upgrades,
        reject: (status: number | null) => { rejection = status },
        restart: () => {
            for (const client of wss.clients) {
                client.terminate()
            }
        }
    }
}

function closeServer(http: Server): void {
    http.closeAllConnections()
    http.close()
}

describe('upgrade rejection', () => {

    it('ends the connect on a 401 to the upgrade without another attempt', async () => {
        const gateway = await headerAuthGateway()
        try {
            gateway.reject(401)
            const bus = new EventBus()
            await expect(bus.connect(gateway.options)).rejects.toThrow('Connection rejected with status 401')
            expect(gateway.upgrades()).toBe(1)
            expect(bus.isConnectionActive()).toBe(false)
        } finally {
            closeServer(gateway.http)
        }
    }, 20_000)

    it('ends the connect on a 401 to the upgrade in a plain Node process running the built package', async () => {
        const gateway = await headerAuthGateway()
        try {
            gateway.reject(401)
            const script = `
                const { EventBus } = await import(${JSON.stringify(path.resolve('dist/index.js'))})
                try {
                    await new EventBus().connect({
                        server: ${JSON.stringify(gateway.options.server)},
                        maxConnectionAttempts: 2,
                        credentials: { name: 'machine', resolve: async () => ({ authHeaders: { clientId: 'machine-1', clientSecret: 'secret' } }) }
                    })
                } catch (e) {
                    console.log(e.message)
                }
                process.exit()`
            const { stdout } = await promisify(execFile)(process.execPath, ['--input-type=module', '-e', script], { timeout: 45_000 })
            expect(stdout.trim()).toBe('Connection rejected with status 401')
            expect(gateway.upgrades()).toBe(1)
        } finally {
            closeServer(gateway.http)
        }
    }, 50_000)

    it('opens no socket for a disconnect that lands while the credentials are resolved', async () => {
        const gateway = await headerAuthGateway()
        try {
            const bus = new EventBus()
            let resolutions = 0
            const connecting = bus.connect({
                ...gateway.options,
                credentials: {
                    name: 'machine',
                    resolve: async () => {
                        // the first resolution decides how to authenticate, the second is the attempt's
                        if (++resolutions === 2) {
                            void bus.disconnect()
                        }
                        return { authHeaders: { clientId: 'machine-1', clientSecret: 'secret' } }
                    }
                }
            })
            await expect(connecting).rejects.toThrow('Deactivated before the connection was established')
            // a socket closed while connecting reports its error on a later turn
            await sleep(100)
            expect(resolutions).toBe(2)
            expect(gateway.upgrades()).toBe(0)
        } finally {
            closeServer(gateway.http)
        }
    }, 20_000)

    it('resolves no credentials for a connection that has ended', async () => {
        const gateway = await headerAuthGateway()
        try {
            // each run disconnects one microtask later, from the first resolution to past the attempt's own
            for (let turns = 0; turns < 40; turns++) {
                const bus = new EventBus()
                let resolutions = 0
                let ended = false
                let resolvedAfterEnd = false
                const connecting = bus.connect({
                    ...gateway.options,
                    credentials: {
                        name: 'machine',
                        resolve: async () => {
                            resolvedAfterEnd ||= ended
                            if (++resolutions === 1) {
                                void (async () => {
                                    for (let turn = 0; turn < turns; turn++) {
                                        await null
                                    }
                                    ended = true
                                    await bus.disconnect()
                                })()
                            }
                            return { authHeaders: { clientId: 'machine-1', clientSecret: 'secret' } }
                        }
                    }
                })
                await expect(connecting).rejects.toThrow('Deactivated before the connection was established')
                expect(resolvedAfterEnd, `disconnected after ${turns} microtasks`).toBe(false)
            }
        } finally {
            closeServer(gateway.http)
        }
    }, 20_000)

    it('survives a disconnect that lands before the client takes the socket', async () => {
        const gateway = await headerAuthGateway()
        try {
            // each run disconnects one microtask later, from the credentials' resolution to past the socket's handover
            for (let turns = 0; turns < 12; turns++) {
                const bus = new EventBus()
                let resolutions = 0
                const connecting = bus.connect({
                    ...gateway.options,
                    credentials: {
                        name: 'machine',
                        resolve: async () => {
                            if (++resolutions === 2) {
                                void (async () => {
                                    for (let turn = 0; turn < turns; turn++) {
                                        await null
                                    }
                                    await bus.disconnect()
                                })()
                            }
                            return { authHeaders: { clientId: 'machine-1', clientSecret: 'secret' } }
                        }
                    }
                })
                await expect(connecting).rejects.toThrow('Deactivated before the connection was established')
                expect(bus.isConnectionActive()).toBe(false)
            }
            await sleep(100)
        } finally {
            closeServer(gateway.http)
        }
    }, 20_000)

    it('retries a 503 to the upgrade within the attempt budget', async () => {
        const gateway = await headerAuthGateway()
        try {
            gateway.reject(503)
            const bus = new EventBus()
            await expect(bus.connect({ ...gateway.options, maxConnectionAttempts: 2 }))
                .rejects.toThrow('Max number of reconnection attempts reached')
            expect(gateway.upgrades()).toBe(2)
        } finally {
            closeServer(gateway.http)
        }
    }, 20_000)

    it('ends an established connection on a 401 to its reconnect', async () => {
        const gateway = await headerAuthGateway()
        try {
            const bus = new EventBus()
            const ends: (Error | null)[] = []
            bus.connectionEnded.subscribe(reason => ends.push(reason))
            await bus.connect(gateway.options)
            expect(bus.isConnected()).toBe(true)

            gateway.reject(401)
            gateway.restart()
            const deadline = Date.now() + 15_000
            while (ends.length < 2 && Date.now() < deadline) {
                await sleep(50)
            }
            expect(ends[0]).toBeNull()
            expect(ends[1]?.message).toBe('Connection rejected with status 401')
            expect(bus.isConnectionActive()).toBe(false)
            expect(gateway.upgrades()).toBe(2)
        } finally {
            closeServer(gateway.http)
        }
    }, 30_000)
})
