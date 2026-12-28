import { describe, expect, it } from 'bun:test'
import type { IKinotic } from '@kinotic-ai/core'
import { Pageable } from '@kinotic-ai/core'
import * as appApi from '../src'

type Client = Record<string, (...args: unknown[]) => Promise<unknown>>
type ClientClass = new (kinotic: IKinotic) => Client

const USER = { type: 'USER', id: 'user-1' }
const PROVIDER = { id: 'provider-1', name: 'Acme', provider: 'okta' }

// Every function of org.kinotic.app.api.services.TenantAdministrationService with the arguments it takes
const FUNCTIONS: [name: string, args: unknown[]][] = [
    ['inviteUser', ['pat@acme.example', 'Pat']],
    ['resendInvitation', ['user-1']],
    ['setUserEnabled', ['user-1', false]],
    ['removeUser', ['user-1']],
    ['findRoles', []],
    ['findGrants', []],
    ['grant', [USER, 'tenant.admin']],
    ['revoke', ['grant-1']],
    ['findSignInProviders', []],
    ['findSignInProviderCallbackUrl', ['provider-1']],
    ['saveSignInProvider', [PROVIDER, 'secret']],
    ['deleteSignInProvider', ['provider-1']]
]

/** The client over a transport that records each request and answers it with the given value. */
function connectedClient(answer: unknown): { client: Client, addresses: string[], requests: [string, unknown[]][] } {
    const addresses: string[] = []
    const requests: [string, unknown[]][] = []
    const kinotic = {
        serviceProxy: (address: string) => {
            addresses.push(address)
            return {
                invoke: async (name: string, args: unknown[]) => {
                    requests.push([name, args])
                    return answer
                }
            }
        }
    } as unknown as IKinotic
    const TenantAdministrationService = (appApi as Record<string, unknown>)['TenantAdministrationService'] as ClientClass
    return { client: new TenantAdministrationService(kinotic), addresses, requests }
}

describe('TenantAdministrationService', () => {

    it('addresses the service an application\'s users reach', () => {
        expect(connectedClient(null).addresses).toEqual(['app-api~org.kinotic.app.api.services.TenantAdministrationService'])
    })

    for (const [name, args] of FUNCTIONS) {
        it(`${name} sends its arguments in order and returns the answer`, async () => {
            const answer = { from: name }
            const { client, requests } = connectedClient(answer)

            expect(await client[name]!(...args)).toEqual(answer)
            expect(requests).toEqual([[name, args]])
        })
    }

    it('findUsers pages through the tenant\'s users', async () => {
        const user = { id: 'user-1', email: 'pat@acme.example' }
        const { client, requests } = connectedClient({ content: [user], totalElements: 1 })
        const pageable = Pageable.create(0, 25)

        const page = await client['findUsers']!(pageable) as { content: unknown[] }

        expect(page.content).toEqual([user])
        expect(requests).toEqual([['findUsers', [pageable]]])
    })
})
