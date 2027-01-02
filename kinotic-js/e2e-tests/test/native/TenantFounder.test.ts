import {BasicCredentialsResolver, Kinotic, KinoticSingleton, Pageable} from '@kinotic-ai/core'
import {type ITenantAdministrationService, TenantAdministrationService} from '@kinotic-ai/app-api'
import {type EntityDefinition, type Grant, type Resource, SubjectType, TenantManagement} from '@kinotic-ai/management-api'
import {EntitiesRepository, EntityRepository, type IEntityRepository} from '@kinotic-ai/persistence'
import * as allure from 'allure-js-commons'
import {afterAll, beforeAll, describe, expect, it} from 'vitest'
import type {Person} from '../domain/Person.js'
import {
    E2E_ORGANIZATION_ID,
    type HostResponse,
    apiHost,
    appServer,
    buildConnectOptions,
    createPersonEntityDefinitionIfNotExist,
    createTestPerson,
    generateRandomString,
    initKinoticClient,
    managementServer,
    requestAt,
    restBase,
    shutdownKinoticClient,
    until,
    untilAdmitted,
    untilRefused
} from '../TestHelpers.js'

const RUN = generateRandomString(6).toLowerCase()
const APP_ID = `e2e-founders-${RUN}`
const PASSWORD = 'e2e-founder-password-1'
// the page a person signs up from, a UI served on the developer's own machine
const UI_ORIGIN = 'http://localhost:5173'
const NOT_AUTHORIZED = /Not authorized/

/** A user of the application, connected as itself. */
interface AppUser {
    id: string
    email: string
    kinotic: KinoticSingleton
    /** The administration of the user's own tenant, as the user may use it. */
    tenant: ITenantAdministrationService
    people: IEntityRepository<Person>
}

/**
 * An application whose tenants are its customers, from a customer's first visit on: the person who signs up names
 * their company and administers the tenant it becomes, holding none of its data until the application's
 * organization grants a role; a second person naming the company is refused; each company's users, grants and rows
 * stay out of the other's reach; and a teammate the founder invites joins the founder's tenant as no administrator,
 * until the founder makes them one, and is locked out once the founder disables them. Everyone signs up, accepts and
 * connects through the servers' own routes.
 */
describe('Tenant founder', () => {

    let person: EntityDefinition
    let acme: AppUser
    let globex: AppUser
    const connections: KinoticSingleton[] = []

    beforeAll(async () => {
        await allure.suite('e2e-tests/native')
        await allure.subSuite('TenantFounder')
        await initKinoticClient()
        await Kinotic.applications.createApplicationIfNotExist(APP_ID, 'e2e application whose tenants are its customers',
                                                               TenantManagement.TENANT_ADMINISTRATORS)
        await Kinotic.ownedPasswordConfigurations.save({id: null, organizationId: null, applicationId: APP_ID, tenantId: null,
                                                        enabled: true, createUserOnSignIn: true, created: null, updated: null})
        person = await createPersonEntityDefinitionIfNotExist(E2E_ORGANIZATION_ID, APP_ID, 'founders')
        acme = await found('acme', 'Acme Inc')
        globex = await found('globex', 'Globex')
    }, 300000)

    afterAll(async () => {
        for (const connection of connections) {
            await connection.disconnect()
        }
        await Kinotic.applications.deleteById(APP_ID)
        await shutdownKinoticClient()
    }, 120000)

    function emailOf(name: string): string {
        return `${name}-${RUN}@example.test`
    }

    function post(path: string, body: object): Promise<HostResponse> {
        return requestAt(appServer(), apiHost(APP_ID), 'POST', path, {'Content-Type': 'application/json', Origin: UI_ORIGIN}, JSON.stringify(body))
    }

    /** Signs a person up for a company from the link the server hands back where it sends no email. */
    async function signUp(email: string, companyName: string): Promise<HostResponse> {
        const started = await post('/api/auth/app/signup', {email})
        expect(started.status, started.body).toBe(200)
        const token = new URL(JSON.parse(started.body).verificationUrl).searchParams.get('token')
        return post('/api/auth/app/signup/complete', {token, password: PASSWORD, displayName: email, companyName})
    }

    async function connect(email: string): Promise<AppUser> {
        const kinotic = new KinoticSingleton()
        await kinotic.connect({...buildConnectOptions(new BasicCredentialsResolver(email, PASSWORD, E2E_ORGANIZATION_ID, APP_ID), appServer()),
                               maxConnectionAttempts: 1})
        connections.push(kinotic)
        const users = await Kinotic.members.findApplicationUsers(APP_ID, Pageable.create(0, 100))
        return {
            id: users.content!.find(user => user.email === email)!.id!,
            email,
            kinotic,
            tenant: new TenantAdministrationService(kinotic),
            people: new EntityRepository<Person>(E2E_ORGANIZATION_ID, APP_ID, person.name, new EntitiesRepository(kinotic))
        }
    }

    async function found(name: string, companyName: string): Promise<AppUser> {
        const signedUp = await signUp(emailOf(name), companyName)
        expect(signedUp.status, signedUp.body).toBe(204)
        expect(signedUp.cookies.some(cookie => cookie.startsWith('__Host-kinotic-app-session='))).toBe(true)
        return connect(emailOf(name))
    }

    async function usersOf(administrator: AppUser): Promise<string[]> {
        const page = await administrator.tenant.findUsers(Pageable.create(0, 100))
        return (page.content ?? []).map(user => user.email!).sort()
    }

    it('makes each person who signs up a company the administrator of its tenant, and of nothing else', async () => {
        for (const [founder, tenantId] of [[acme, 'acme-inc'], [globex, 'globex']] as [AppUser, string][]) {
            expect(await untilAdmitted(() => usersOf(founder))).toEqual([founder.email])
            const grants = await founder.tenant.findGrants()
            expect(grants.map(grant => [grant.roleId, grant.subject, grant.resource]))
                .toEqual([['tenant.admin', {type: SubjectType.USER, id: founder.id}, {type: 'tenant', id: tenantId}]])
            await expect(founder.people.findAll(Pageable.create(0, 10))).rejects.toThrow(NOT_AUTHORIZED)
            await expect(founder.people.save(createTestPerson())).rejects.toThrow(NOT_AUTHORIZED)
        }
        // the application itself grants its users nothing
        const application: Resource = {type: 'application', id: APP_ID}
        expect(await Kinotic.applicationAccess.findGrants(APP_ID, application)).toEqual([])
    }, 60000)

    it('refuses a second person naming a company that has signed up, and makes them no user', async () => {
        const second = await signUp(emailOf('second'), 'acme inc')
        expect(second.status).toBe(409)
        expect(JSON.parse(second.body).error).toMatch(/already signed up; ask its administrator for an invitation/)
        expect(await usersOf(acme)).toEqual([acme.email])
        await expect(connect(emailOf('second'))).rejects.toThrow()
    }, 60000)

    it('keeps one company out of another\'s users and grants', async () => {
        await expect(globex.tenant.setUserEnabled(acme.id, false)).rejects.toThrow()
        await expect(globex.tenant.removeUser(acme.id)).rejects.toThrow()
        await expect(globex.tenant.grant({type: SubjectType.USER, id: acme.id}, 'tenant.admin')).rejects.toThrow()
        const acmesGrant: Grant = (await acme.tenant.findGrants())[0]
        await expect(globex.tenant.revoke(acmesGrant.id)).rejects.toThrow()

        expect(await usersOf(acme)).toEqual([acme.email])
        expect(await acme.tenant.findGrants()).toEqual([acmesGrant])
    }, 60000)

    it('keeps one company out of another\'s rows once every user may edit their own', async () => {
        const defaultGroup = (await Kinotic.applicationAccess.findGroups(APP_ID, Pageable.create(0, 10))).content!.find(group => group.defaultGroup)!
        await until(async () => (await Kinotic.applicationAccess.findRoles(APP_ID)).some(role => role.id === 'entity_definition.admin'))
        await Kinotic.applicationAccess.grant(APP_ID, {type: SubjectType.GROUP, id: defaultGroup.id!}, 'entity_definition.admin',
                                              {type: 'application', id: APP_ID})

        const acmes = await untilAdmitted(() => acme.people.save(createTestPerson()))
        await acme.people.syncIndex()
        expect((await acme.people.findAll(Pageable.create(0, 10))).content?.map(row => row.id)).toEqual([acmes.id])

        expect((await untilAdmitted(() => globex.people.findAll(Pageable.create(0, 10)))).content).toEqual([])
        expect(await globex.people.count()).toBe(0)
        expect(await globex.people.findById(acmes.id!)).toBeNull()
        await globex.people.deleteById(acmes.id!)
        // a save under the other company's id writes a row of the caller's own
        await globex.people.save({...createTestPerson(), id: acmes.id, firstName: 'Globex'})
        expect((await acme.people.findById(acmes.id!))?.firstName).toBe(acmes.firstName)
    }, 60000)

    it('brings in a teammate the founder invites, who administers the tenant only once the founder says so', async () => {
        const email = emailOf('teammate')
        const invited = await acme.tenant.inviteUser(email, 'Team Mate')
        expect(invited.pending).toBe(true)
        expect(invited.tenantId).toBe('acme-inc')
        // no password is theirs before they accept
        await expect(connect(email)).rejects.toThrow()

        const link = await Kinotic.members.findInvitationLink(email, APP_ID)
        const accepted = await fetch(`${restBase(managementServer())}/api/auth/invite/accept`, {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({token: new URL(link!).searchParams.get('token'), password: PASSWORD})
        })
        expect(accepted.status, await accepted.text()).toBe(200)

        const teammate = await connect(email)
        expect(await usersOf(acme)).toEqual([acme.email, email].sort())
        expect(await usersOf(globex)).toEqual([globex.email])
        await expect(teammate.tenant.findUsers(Pageable.create(0, 10))).rejects.toThrow(NOT_AUTHORIZED)
        await expect(teammate.tenant.inviteUser(emailOf('uninvited'), null)).rejects.toThrow(NOT_AUTHORIZED)

        const administers = await acme.tenant.grant({type: SubjectType.USER, id: teammate.id}, 'tenant.admin')
        expect(await untilAdmitted(() => usersOf(teammate))).toEqual([acme.email, email].sort())
        await acme.tenant.revoke(administers.id)
        await untilRefused(() => usersOf(teammate), NOT_AUTHORIZED)

        await acme.tenant.setUserEnabled(teammate.id, false)
        await expect(connect(email)).rejects.toThrow()
        await acme.tenant.setUserEnabled(teammate.id, true)
        await connect(email)
    }, 90000)
})
